package ru.example.cloudstorage.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.example.cloudstorage.dto.LoginRequest;
import ru.example.cloudstorage.dto.LoginResponse;
import ru.example.cloudstorage.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        log.info("Login attempt for user: {}", request.login());
        ru.example.cloudstorage.model.UserEntity user = authService.authenticate(request);
        String token = authService.generateToken(user);
        log.info("Login successful for user: {}", request.login());
        return ResponseEntity.ok(new LoginResponse(token));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader(value = "auth-token", required = false) String token) {
        log.debug("Logout request received, token present: {}", token != null && !token.isBlank());
        if (token == null || token.isBlank()) {
            return ResponseEntity.ok().build();
        }
        authService.logout(token);
        log.debug("Logout completed");
        return ResponseEntity.ok().build();
    }
}