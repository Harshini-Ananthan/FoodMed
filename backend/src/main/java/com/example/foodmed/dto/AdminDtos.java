package com.example.foodmed.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class AdminDtos {
    private AdminDtos() {}

    public record Overview(long totalUsers, long totalScans) {}
    public record RegisteredUser(Long id, String name, String role) {}
    public record Term(Long id, String term, Long allergyId, String allergy) {}
    public record TermInput(@NotBlank @Size(max = 100) String term, @NotNull @Positive Long allergyId) {}
}
