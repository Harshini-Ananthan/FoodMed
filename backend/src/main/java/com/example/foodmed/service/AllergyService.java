package com.example.foodmed.service;

import com.example.foodmed.dto.AllergyDto;
import com.example.foodmed.entity.UserAllergy;
import com.example.foodmed.repository.*;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AllergyService {
    private final AllergyRepository allergies;
    private final UserRepository users;
    private final UserAllergyRepository selections;

    public AllergyService(AllergyRepository allergies, UserRepository users, UserAllergyRepository selections) {
        this.allergies = allergies;
        this.users = users;
        this.selections = selections;
    }

    public List<AllergyDto> catalog() {
        return allergies.findAll(Sort.by("name")).stream().map(AllergyDto::from).toList();
    }

    public List<AllergyDto> selected(Long userId) {
        return selections.findAllergies(userId).stream().map(AllergyDto::from).toList();
    }

    public AllergyDto add(Long userId, Long allergyId) {
        var allergy = allergies.findById(allergyId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Allergen was not found."));
        var user = users.findById(userId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Your account is unavailable."));
        try {
            selections.saveAndFlush(new UserAllergy(user, allergy));
        } catch (DataIntegrityViolationException exception) {
            if (selections.existsByUserIdAndAllergyId(userId, allergyId)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This allergen is already in your profile.");
            }
            throw exception;
        }
        return AllergyDto.from(allergy);
    }

    @org.springframework.transaction.annotation.Transactional
    public void remove(Long userId, Long allergyId) {
        if (selections.removeAllergy(userId, allergyId) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "This allergen is not in your profile.");
        }
    }
}
