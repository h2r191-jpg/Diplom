package ru.example.cloudstorage.controller;

import ru.example.cloudstorage.dto.LoginRequest;
import ru.example.cloudstorage.dto.LoginResponse;
import ru.example.cloudstorage.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader(value = "auth-token", required = false) String token) {

        if (token == null || token.isBlank()) {

            return ResponseEntity.ok().build();
        }

        return ResponseEntity.ok().build();
    }
}
