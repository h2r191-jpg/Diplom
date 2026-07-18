package ru.example.cloudstorage.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import jakarta.transaction.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import ru.example.cloudstorage.dto.LoginRequest;
import ru.example.cloudstorage.exception.UnauthorizedException;
import ru.example.cloudstorage.model.UserEntity;
import ru.example.cloudstorage.repository.UserRepository;
import ru.example.cloudstorage.util.JwtUtil;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @Transactional
    public UserEntity authenticate(LoginRequest request) {
        log.debug("Authenticating user: {}", request.login());
        UserEntity user = userRepository.findByLogin(request.login())
                .filter(UserEntity::isEnabled)
                .orElseThrow(() -> new UnauthorizedException("Invalid credentials"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            log.debug("Password mismatch for user: {}", request.login());
            throw new UnauthorizedException("Invalid credentials");
        }

        log.debug("User authenticated successfully: {}", request.login());
        return user;
    }

    public String generateToken(UserEntity user) {
        log.debug("Generating JWT token for user: {}", user.getLogin());
        return jwtUtil.generateToken(user);
    }

    public void logout(String token) {
        log.debug("Logout called, token invalidation not implemented");
    }
}