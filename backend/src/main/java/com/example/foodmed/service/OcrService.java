package com.example.foodmed.service;

import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OcrService {
    private static final Logger log = LoggerFactory.getLogger(OcrService.class);
    private static final long MAX_BYTES = 5 * 1024 * 1024;
    private static final long MAX_PIXELS = 16_000_000;
    private static final int MAX_SIDE = 8000;
    private static final Pattern WORD = Pattern.compile("\\p{L}{3,}");
    private static final String UNREADABLE = "Unable to extract readable text. Upload a clearer, cropped image or enter the ingredients manually.";

    private final String executable;
    private final Semaphore slots = new Semaphore(2);

    public OcrService(@Value("${foodmed.ocr.tesseract-path}") String executable) {
        this.executable = executable;
    }

    public String extract(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a non-empty food-label image.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "The image must be 5 MB or smaller.");
        }
        String extension = imageExtension(file.getOriginalFilename());

        if (!slots.tryAcquire()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "The scanner is busy. Try again in a moment.");
        }
        try {
            BufferedImage image = readImage(file, extension);
            return recognize(preprocess(image));
        } finally {
            slots.release();
        }
    }

    private String imageExtension(String filename) {
        String name = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) {
            return "jpeg";
        }
        if (name.endsWith(".png")) {
            return "png";
        }
        throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Upload a JPG, JPEG, or PNG image.");
    }

    private BufferedImage readImage(MultipartFile file, String expectedFormat) {
        try (var input = new MemoryCacheImageInputStream(file.getInputStream())) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The uploaded image is corrupted or cannot be decoded.");
            }
            var reader = readers.next();
            try {
                if (!reader.getFormatName().equalsIgnoreCase(expectedFormat)) {
                    throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "The file content does not match its image extension.");
                }
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width > MAX_SIDE || height > MAX_SIDE || (long) width * height > MAX_PIXELS) {
                    throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "The image dimensions are too large. Crop to the ingredient label and try again.");
                }

                var decodingWarning = new AtomicBoolean();
                reader.addIIOReadWarningListener((source, warning) -> decodingWarning.set(true));
                BufferedImage image = reader.read(0);
                if (decodingWarning.get()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The uploaded image could not be decoded completely.");
                }
                return image;
            } finally {
                reader.dispose();
            }
        } catch (IOException | IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The uploaded image is corrupted or cannot be decoded.");
        }
    }

    private BufferedImage preprocess(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        boolean upscale = width < 1000 && height <= MAX_SIDE / 2 && (long) width * height * 4 <= MAX_PIXELS;
        int scale = upscale ? 2 : 1;
        var gray = new BufferedImage(width * scale, height * scale, BufferedImage.TYPE_BYTE_GRAY);
        var graphics = gray.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, gray.getWidth(), gray.getHeight());
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.drawImage(source, 0, 0, gray.getWidth(), gray.getHeight(), null);
        } finally {
            graphics.dispose();
        }
        return gray;
    }

    private String recognize(BufferedImage image) {
        Path directory = null;
        Path input = null;
        Path output = null;
        try {
            directory = Files.createTempDirectory("foodmed-ocr-");
            input = directory.resolve("label.png");
            output = directory.resolve("text.txt");
            if (!ImageIO.write(image, "png", input.toFile())) {
                throw new IOException("PNG image writer unavailable");
            }
            runTesseract(input, output);

            if (Files.size(output) > 65_536) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Too much text was extracted. Crop to the ingredient list and try again.");
            }
            String text = Files.readString(output, StandardCharsets.UTF_8).strip();
            if (!WORD.matcher(text).find()) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, UNREADABLE);
            }
            return text;
        } catch (IOException exception) {
            log.error("Could not prepare or read an OCR scan.", exception);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not process the image. Try again or enter the ingredients manually.");
        } finally {
            deleteTemporaryFile(output);
            deleteTemporaryFile(input);
            deleteTemporaryFile(directory);
        }
    }

    private void runTesseract(Path input, Path output) {
        Process process;
        try {
            var command = new ProcessBuilder(executable, input.toString(), "stdout", "-l", "eng", "--psm", "6");
            command.environment().put("OMP_THREAD_LIMIT", "1");
            process = command.redirectOutput(output.toFile())
                    .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        } catch (IOException exception) {
            log.warn("Could not launch Tesseract.", exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "The OCR engine is unavailable. Check the server's Tesseract setup or enter the ingredients manually.");
        }

        try {
            if (!process.waitFor(15, TimeUnit.SECONDS)) {
                throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "The scan took too long. Crop the image and try again.");
            }
            if (process.exitValue() != 0) {
                log.warn("Tesseract exited with status {}.", process.exitValue());
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "OCR could not run. Check the server's Tesseract and English language setup or enter the ingredients manually.");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "The scan was interrupted. Try again.");
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly().onExit().join();
            }
        }
    }

    private void deleteTemporaryFile(Path file) {
        if (file != null) {
            try {
                Files.deleteIfExists(file);
            } catch (IOException exception) {
                log.warn("Could not remove a temporary OCR file.", exception);
            }
        }
    }
}
