package com.example.foodmed.controller;

import com.example.foodmed.dto.AllergyDto;
import com.example.foodmed.service.AllergyService;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AllergyController {
    private final AllergyService allergies;

    public AllergyController(AllergyService allergies) {
        this.allergies = allergies;
    }

    @GetMapping("/allergies")
    public List<AllergyDto> catalog() {
        return allergies.catalog();
    }

    @GetMapping("/user/allergies")
    public List<AllergyDto> selected(@AuthenticationPrincipal Jwt token) {
        return allergies.selected(Long.valueOf(token.getSubject()));
    }

    @PostMapping("/user/allergies/{allergyId}")
    @ResponseStatus(HttpStatus.CREATED)
    public AllergyDto add(@AuthenticationPrincipal Jwt token, @PathVariable @Positive Long allergyId) {
        return allergies.add(Long.valueOf(token.getSubject()), allergyId);
    }

    @DeleteMapping("/user/allergies/{allergyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal Jwt token, @PathVariable @Positive Long allergyId) {
        allergies.remove(Long.valueOf(token.getSubject()), allergyId);
    }
}
