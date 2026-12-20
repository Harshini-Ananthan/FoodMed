package com.example.foodmed.controller;

import com.example.foodmed.dto.PageResult;
import com.example.foodmed.dto.ScanDtos.Detail;
import com.example.foodmed.dto.ScanDtos.Summary;
import com.example.foodmed.service.ScanHistoryService;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user/scans")
public class ScanHistoryController {
    private final ScanHistoryService history;

    public ScanHistoryController(ScanHistoryService history) {
        this.history = history;
    }

    @GetMapping
    public PageResult<Summary> list(@AuthenticationPrincipal Jwt token, @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "10") int size) {
        return history.list(Long.parseLong(token.getSubject()), page, size);
    }

    @GetMapping("/{id}")
    public Detail get(@AuthenticationPrincipal Jwt token, @PathVariable @Positive long id) {
        return history.get(Long.parseLong(token.getSubject()), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt token, @PathVariable @Positive long id) {
        history.delete(Long.parseLong(token.getSubject()), id);
    }
}
