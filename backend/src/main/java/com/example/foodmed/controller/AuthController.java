package com.example.foodmed.controller;

import com.example.foodmed.dto.AuthDtos.*;
import com.example.foodmed.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Account register(@Valid @RequestBody Registration request) {
        return auth.register(request);
    }

    @PostMapping("/login")
    public Session login(@Valid @RequestBody Login request) {
        return auth.login(request);
    }
}
