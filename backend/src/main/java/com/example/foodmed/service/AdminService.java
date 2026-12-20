package com.example.foodmed.service;

import com.example.foodmed.dto.AdminDtos.*;
import com.example.foodmed.dto.PageResult;
import com.example.foodmed.entity.AllergenTerm;
import com.example.foodmed.repository.AllergenTermRepository;
import com.example.foodmed.repository.AllergyRepository;
import com.example.foodmed.repository.ScanRecordRepository;
import com.example.foodmed.repository.UserRepository;
import java.util.regex.Pattern;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminService {
    private static final Pattern TERM = Pattern.compile("[\\p{L}\\p{M}\\p{N}]+(?:[ '-][\\p{L}\\p{M}\\p{N}]+)*");

    private final UserRepository users;
    private final ScanRecordRepository scans;
    private final AllergenTermRepository terms;
    private final AllergyRepository allergies;

    public AdminService(UserRepository users, ScanRecordRepository scans, AllergenTermRepository terms,
                        AllergyRepository allergies) {
        this.users = users;
        this.scans = scans;
        this.terms = terms;
        this.allergies = allergies;
    }

    public Overview overview() {
        return new Overview(users.count(), scans.count());
    }

    public PageResult<RegisteredUser> users(int page, int size) {
        var pagination = PageResult.request(page, size, Sort.by(Sort.Direction.DESC, "id"));
        return PageResult.from(users.findRegisteredUsers(pagination).map(user ->
                new RegisteredUser(user.getId(), user.getName(), user.getRole())));
    }

    @Transactional(readOnly = true)
    public PageResult<Term> terms(int page, int size) {
        var pagination = PageResult.request(page, size, Sort.by("normalizedTerm", "id"));
        return PageResult.from(terms.findAll(pagination).map(this::view));
    }

    @Transactional
    public Term saveTerm(Long id, TermInput input) {
        String display = IngredientAnalysisService.normalizeSpaces(input.term());
        String normalized = IngredientAnalysisService.normalizeTerm(display);
        if (display.length() > 100 || normalized.length() > 100 || !TERM.matcher(normalized).matches()
                || normalized.codePoints().noneMatch(Character::isLetter)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a single ingredient term using letters, numbers, spaces, hyphens, or apostrophes.");
        }
        var allergy = allergies.findById(input.allergyId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Allergen was not found."));
        var term = id == null ? new AllergenTerm(display, normalized, allergy)
                : terms.findById(id).orElseThrow(this::missingTerm);
        if (id != null) {
            term.update(display, normalized, allergy);
        }
        try {
            return view(terms.saveAndFlush(term));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This ingredient term already exists.");
        }
    }

    @Transactional
    public void deleteTerm(long id) {
        if (terms.deleteTerm(id) == 0) {
            throw missingTerm();
        }
    }

    private Term view(AllergenTerm term) {
        return new Term(term.getId(), term.getTerm(), term.getAllergy().getId(), term.getAllergy().getName());
    }

    private ResponseStatusException missingTerm() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Ingredient term was not found.");
    }
}
