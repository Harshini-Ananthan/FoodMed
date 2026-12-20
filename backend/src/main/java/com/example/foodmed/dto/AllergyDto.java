package com.example.foodmed.dto;

import com.example.foodmed.entity.Allergy;

public record AllergyDto(Long id, String name, String description) {
    public static AllergyDto from(Allergy allergy) {
        return new AllergyDto(allergy.getId(), allergy.getName(), allergy.getDescription());
    }
}
