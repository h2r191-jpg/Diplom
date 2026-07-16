package ru.example.cloudstorage.service;

import jakarta.transaction.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import ru.example.cloudstorage.dto.LoginRequest;
import ru.example.cloudstorage.dto.LoginResponse;
import ru.example.cloudstorage.exception.UnauthorizedException;
import ru.example.cloudstorage.model.UserEntity;
import ru.example.cloudstorage.repository.UserRepository;
import ru.example.cloudstorage.util.JwtUtil;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        UserEntity user = userRepository.findByLogin(request.login())
                .filter(UserEntity::isEnabled)
                .orElseThrow(() -> new UnauthorizedException("Invalid credentials"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid credentials");
        }

        return new LoginResponse(jwtUtil.generateToken(user));
    }

    public void logout(String token) {
    }
}