package com.ledgerbank.web;

import com.ledgerbank.domain.UserAccount;
import com.ledgerbank.repository.UserAccountRepository;
import com.ledgerbank.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final UserAccountRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;

    public AuthController(UserAccountRepository users, PasswordEncoder encoder, JwtService jwtService) {
        this.users = users;
        this.encoder = encoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestParam String username, @RequestParam String password) {
        UserAccount user = users.findByEmail(username)
                .orElseThrow(() -> new ApiException("AUTH_FAILED", "Incorrect email or password", HttpStatus.UNAUTHORIZED));
        if (!encoder.matches(password, user.getPasswordHash()) || !user.isActive()) {
            throw new ApiException("AUTH_FAILED", "Incorrect email or password", HttpStatus.UNAUTHORIZED);
        }
        String token = jwtService.createToken(user.getId(), user.getEmail(), user.getRole());
        return Map.of(
                "access_token", token,
                "token_type", "bearer",
                "user", Map.of("email", user.getEmail(), "full_name", user.getFullName(), "role", user.getRole().name())
        );
    }

    @GetMapping("/me")
    public Map<String, Object> me(org.springframework.security.core.Authentication auth) {
        UserAccount user = users.findByEmail(auth.getName())
                .orElseThrow(() -> new ApiException("NOT_FOUND", "User not found", HttpStatus.NOT_FOUND));
        return Map.of("email", user.getEmail(), "full_name", user.getFullName(), "role", user.getRole().name());
    }
}
