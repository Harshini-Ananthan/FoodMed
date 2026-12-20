package com.example.foodmed.service;

import com.example.foodmed.config.SecurityConfig;
import com.example.foodmed.dto.AuthDtos.*;
import com.example.foodmed.entity.User;
import com.example.foodmed.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final JwtEncoder tokens;
    private final String missingUserHash;

    public AuthService(UserRepository users, PasswordEncoder passwords, JwtEncoder tokens) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
        this.missingUserHash = passwords.encode("unused-placeholder");
    }

    public Account register(Registration request) {
        validatePasswordBytes(request.password());
        String email = request.email().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account already uses this email.");
        }
        var user = new User(request.name().strip(), email, passwords.encode(request.password()));
        try {
            return account(users.saveAndFlush(user));
        } catch (DataIntegrityViolationException exception) {
            if (users.existsByEmail(email)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "An account already uses this email.");
            }
            throw exception;
        }
    }

    public Session login(Login request) {
        validatePasswordBytes(request.password());
        var user = users.findByEmail(request.email().toLowerCase(Locale.ROOT)).orElse(null);
        String hash = user == null ? missingUserHash : user.getPassword();
        if (!passwords.matches(request.password(), hash) || user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect.");
        }
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder().issuer(SecurityConfig.ISSUER)
                .subject(user.getId().toString()).issuedAt(now)
                .expiresAt(now.plus(1, ChronoUnit.HOURS)).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return new Session(tokens.encode(JwtEncoderParameters.from(header, claims)).getTokenValue(), account(user));
    }

    private void validatePasswordBytes(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must fit within 72 UTF-8 bytes.");
        }
    }

    private Account account(User user) {
        return new Account(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
