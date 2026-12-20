package com.example.foodmed.dto;

public record OcrResult(Status status, String extractedText, String message) {
    public enum Status { OCR_SUCCESS, OCR_FAILED }

    public static OcrResult success(String text) {
        return new OcrResult(Status.OCR_SUCCESS, text, "Text extracted. Review it against the original label before analyzing.");
    }

    public static OcrResult failure(String message) {
        return new OcrResult(Status.OCR_FAILED, "", message);
    }
}
