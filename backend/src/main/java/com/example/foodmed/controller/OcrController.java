package com.example.foodmed.controller;

import com.example.foodmed.dto.OcrResult;
import com.example.foodmed.service.OcrService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class OcrController {
    private final OcrService ocr;

    public OcrController(OcrService ocr) {
        this.ocr = ocr;
    }

    @PostMapping(path = "/api/ingredients/scan", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public OcrResult scan(@RequestParam(value = "file", required = false) MultipartFile file) {
        return OcrResult.success(ocr.extract(file));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<OcrResult> scanError(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode()).body(OcrResult.failure(exception.getReason()));
    }
}
