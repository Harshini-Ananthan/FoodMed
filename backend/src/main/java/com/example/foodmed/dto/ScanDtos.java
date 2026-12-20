package com.example.foodmed.dto;

import com.example.foodmed.dto.IngredientAnalysis.Match;
import com.example.foodmed.dto.IngredientAnalysis.Status;
import com.example.foodmed.entity.ScanRecord.Source;
import java.time.Instant;
import java.util.List;

public final class ScanDtos {
    private ScanDtos() {}

    public record Summary(Long id, String preview, Status status, Source source, Instant scannedAt) {}
    public record Detail(Long id, String ingredients, Status status, Source source, List<Match> matches,
                         String warning, Instant scannedAt) {}
}
