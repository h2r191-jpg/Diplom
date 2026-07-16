package ru.example.cloudstorage.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import ru.example.cloudstorage.dto.LoginRequest;
import ru.example.cloudstorage.dto.LoginResponse;
import ru.example.cloudstorage.exception.UnauthorizedException;
import ru.example.cloudstorage.model.UserEntity;
import ru.example.cloudstorage.repository.UserRepository;
import ru.example.cloudstorage.util.JwtUtil;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Тесты сервиса авторизации")
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private AuthService authService;

    private UserEntity testUser;
    private LoginRequest loginRequest;

    @BeforeEach
    void setUp() {
        testUser = UserEntity.builder()
                .id(1L)
                .login("user")
                .passwordHash("encodedPassword")
                .enabled(true)
                .build();
        loginRequest = new LoginRequest("user", "password");
    }

    @Test
    @DisplayName("Успешный логин возвращает токен")
    void loginSuccess_shouldReturnToken() {
        when(userRepository.findByLogin("user")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("password", "encodedPassword"))
                .thenReturn(true);

        String fakeToken = "fake-jwt-string";
        when(jwtUtil.generateToken(testUser)).thenReturn(fakeToken);

        LoginResponse response = authService.login(loginRequest);

        assertThat(response.authToken()).isEqualTo(fakeToken);
        verify(userRepository).findByLogin("user");
        verify(passwordEncoder).matches("password", "encodedPassword");
        verify(jwtUtil).generateToken(testUser);
    }

    @Test
    @DisplayName("Логин с неверным паролем выбрасывает UnauthorizedException")
    void loginWithWrongPassword_shouldThrowUnauthorized() {
        when(userRepository.findByLogin("user")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("wrong", "encodedPassword"))
                .thenReturn(false);

        LoginRequest wrongRequest = new LoginRequest("user", "wrong");
        assertThatThrownBy(() -> authService.login(wrongRequest))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid credentials");

        verify(userRepository).findByLogin("user");
        verify(passwordEncoder).matches("wrong", "encodedPassword");
        verify(jwtUtil, never()).generateToken(any());
    }

    @Test
    @DisplayName("Логин с несуществующим пользователем выбрасывает UnauthorizedException")
    void loginWithNonExistentUser_shouldThrowUnauthorized() {
        when(userRepository.findByLogin("unknown")).thenReturn(Optional.empty());

        LoginRequest request = new LoginRequest("unknown", "password");
        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid credentials");

        verify(userRepository).findByLogin("unknown");
        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(jwtUtil, never()).generateToken(any());
    }
}