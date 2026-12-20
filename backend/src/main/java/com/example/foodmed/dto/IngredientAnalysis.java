package com.example.foodmed.dto;

import java.util.List;

public record IngredientAnalysis(Status status, String ingredients, List<Match> matches, String warning, Long scanId) {
    public IngredientAnalysis(Status status, String ingredients, List<Match> matches, String warning) {
        this(status, ingredients, matches, warning, null);
    }
    public enum Status {
        POTENTIAL_MATCH, NO_MATCH_DETECTED, UNABLE_TO_DETERMINE
    }

    public record Match(String allergy, List<String> matchedTerms) {}
}
