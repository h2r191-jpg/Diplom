package ru.example.cloudstorage.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("Интеграционные тесты авторизации")
class ApiIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    @Autowired
    private ru.example.cloudstorage.repository.UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();

        ru.example.cloudstorage.model.UserEntity user = new ru.example.cloudstorage.model.UserEntity();
        user.setLogin("integrationuser");
        user.setPasswordHash(passwordEncoder.encode("password123"));
        userRepository.save(user);

        this.mockMvc = MockMvcBuilders
                .webAppContextSetup(webApplicationContext)
                .apply(org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    @DisplayName("Успешный логин возвращает auth-token")
    void login_withValidCredentials_returnsToken() throws Exception {
        var payload = Map.of("login", "integrationuser", "password", "password123");

        mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andDo(print())
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Логин с неверным паролем возвращает 401")
    void login_withWrongPassword_returns401() throws Exception {
        var payload = Map.of("login", "integrationuser", "password", "wrongpassword");

        mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    @DisplayName("Полный цикл: логин -> запрос с токеном -> логаут -> запрос без токена")
    void fullAuthCycle_loginThenLogout() throws Exception {
        var loginPayload = Map.of("login", "integrationuser", "password", "password123");

        // 1. Логин — получаем токен
        MvcResult loginResult = mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginPayload)))
                .andExpect(status().isOk())
                .andReturn();

        String responseBody = loginResult.getResponse().getContentAsString();
        String token = JsonPath.read(responseBody, "$['auth-token']");
        assertThat(token).isNotBlank();

        // 2. Запрос с токеном — ожидаем 200 (список пустой, но авторизован)
        mockMvc.perform(get("/list")
                        .header("auth-token", token))
                .andExpect(status().isOk());

        // 3. Логаут
        mockMvc.perform(post("/logout")
                        .header("auth-token", token))
                .andExpect(status().isOk());

        // 4. Повторный запрос с тем же токеном — должен быть 401
        mockMvc.perform(get("/list")
                        .header("auth-token", token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Запрос без токена возвращает 401")
    void request_withoutToken_returns401() throws Exception {

        mockMvc.perform(get("/list"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @AfterEach
    void tearDown() {
        userRepository.deleteAll();

        ru.example.cloudstorage.model.UserEntity testUser = new ru.example.cloudstorage.model.UserEntity();
        testUser.setLogin("testuser");
        testUser.setPasswordHash(passwordEncoder.encode("password"));
        userRepository.save(testUser);
    }
}
