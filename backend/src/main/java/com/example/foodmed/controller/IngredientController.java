package com.example.foodmed.controller;

import com.example.foodmed.dto.IngredientAnalysis;
import com.example.foodmed.entity.ScanRecord.Source;
import com.example.foodmed.service.IngredientAnalysisService;
import com.example.foodmed.service.ScanHistoryService;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/ingredients")
public class IngredientController {
    private static final Logger log = LoggerFactory.getLogger(IngredientController.class);
    private final IngredientAnalysisService analysis;
    private final ScanHistoryService history;

    public IngredientController(IngredientAnalysisService analysis, ScanHistoryService history) {
        this.analysis = analysis;
        this.history = history;
    }

    @PostMapping("/analyze")
    public IngredientAnalysis analyze(@AuthenticationPrincipal Jwt token, @RequestBody(required = false) JsonNode request) {
        JsonNode ingredients = request == null ? null : request.get("ingredients");
        String text = ingredients != null && ingredients.isTextual() ? ingredients.textValue() : null;
        Source source = source(request == null ? null : request.get("source"));
        long userId = Long.parseLong(token.getSubject());
        return history.saveCompleted(userId, analysis.analyze(userId, text), source);
    }

    private Source source(JsonNode value) {
        if (value == null) {
            return Source.MANUAL;
        }
        if (value.isTextual()) {
            return switch (value.textValue()) {
                case "MANUAL" -> Source.MANUAL;
                case "OCR" -> Source.OCR;
                default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Source must be MANUAL or OCR.");
            };
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Source must be MANUAL or OCR.");
    }

    @ExceptionHandler(DataAccessException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public Map<String, String> databaseUnavailable(DataAccessException exception) {
        log.error("Ingredient analysis could not load the allergen dictionary.", exception);
        return Map.of("message", "Ingredient analysis is temporarily unavailable. Try again.");
    }
}
