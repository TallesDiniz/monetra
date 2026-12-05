package com.financas.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financas.account.Account;
import com.financas.account.AccountRepository;
import com.financas.category.Category;
import com.financas.category.CategoryRepository;
import com.financas.category.CategoryType;
import com.financas.config.TimeZoneConfig;
import jakarta.servlet.http.Cookie;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanDatabase() {
        categoryRepository.deleteAll();
        accountRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void registerCreatesUserWithBcryptDefaultAccountAndDefaultCategories() throws Exception {
        String payload = objectMapper.writeValueAsString(new RegisterRequest(
                "Talles Diniz",
                "Talles@Example.com",
                "SenhaForte123"
        ));

        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("financas_token=")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresInSeconds").value(3600))
                .andExpect(jsonPath("$.user.name").value("Talles Diniz"))
                .andExpect(jsonPath("$.user.email").value("talles@example.com"))
                .andReturn();

        AuthResponse authResponse = objectMapper.readValue(
                result.getResponse().getContentAsString(),
                AuthResponse.class
        );

        User savedUser = userRepository.findByEmailIgnoreCase("talles@example.com").orElseThrow();
        assertThat(savedUser.getId()).isEqualTo(authResponse.user().id());
        assertThat(savedUser.getTokenVersion()).isEqualTo(1);
        assertThat(savedUser.getPasswordHash()).isNotEqualTo("SenhaForte123");
        assertThat(passwordEncoder.matches("SenhaForte123", savedUser.getPasswordHash())).isTrue();

        List<Account> accounts = accountRepository.findAllByUserIdOrderByCreatedAtAsc(savedUser.getId());
        assertThat(accounts).hasSize(1);
        assertThat(accounts.get(0).getName()).isEqualTo("Carteira");
        assertThat(accounts.get(0).getInitialBalanceCents()).isZero();

        List<Category> categories = categoryRepository.findAllByUserIdOrderByTypeAscNameAsc(savedUser.getId());
        assertThat(categories).hasSize(10);

        List<String> expenseNames = categories.stream()
                .filter(c -> c.getType() == CategoryType.EXPENSE)
                .map(Category::getName)
                .toList();
        assertThat(expenseNames).containsExactlyInAnyOrder(
                "Alimentação", "Transporte", "Moradia", "Saúde", "Lazer", "Educação", "Outros"
        );

        List<String> incomeNames = categories.stream()
                .filter(c -> c.getType() == CategoryType.INCOME)
                .map(Category::getName)
                .toList();
        assertThat(incomeNames).containsExactlyInAnyOrder("Salário", "Renda Extra", "Outros");
    }

    @Test
    void registerRejectsDuplicateEmailCaseInsensitively() throws Exception {
        String firstPayload = objectMapper.writeValueAsString(new RegisterRequest(
                "Ana Silva",
                "ana@example.com",
                "SenhaForte123"
        ));
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(firstPayload))
                .andExpect(status().isCreated());

        String duplicatePayload = objectMapper.writeValueAsString(new RegisterRequest(
                "Ana Outra",
                "ANA@EXAMPLE.COM",
                "OutraSenha123"
        ));
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicatePayload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CONFLICT"))
                .andExpect(jsonPath("$.message").value("Já existe uma conta cadastrada com este e-mail."));
    }

    @Test
    void registerValidatesRequestFields() throws Exception {
        String invalidPayload = objectMapper.writeValueAsString(new RegisterRequest(
                "",
                "email-invalido",
                "123"
        ));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.length()").value(3));
    }

    @Test
    void loginAuthenticatesWithValidCredentialsAndRejectsInvalidOnes() throws Exception {
        String registerPayload = objectMapper.writeValueAsString(new RegisterRequest(
                "Carlos Souza",
                "carlos@example.com",
                "MinhaSenha123"
        ));
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated());

        String validLogin = objectMapper.writeValueAsString(new LoginRequest(
                "CARLOS@example.com",
                "MinhaSenha123"
        ));
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validLogin))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("financas_token=")))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("carlos@example.com"));

        String wrongPassword = objectMapper.writeValueAsString(new LoginRequest(
                "carlos@example.com",
                "SenhaErrada999"
        ));
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(wrongPassword))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").value("E-mail ou senha inválidos."));

        String unknownEmail = objectMapper.writeValueAsString(new LoginRequest(
                "naoexiste@example.com",
                "MinhaSenha123"
        ));
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(unknownEmail))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").value("E-mail ou senha inválidos."));
    }

    @Test
    void jwtFilterAuthenticatesBearerAndCookieAndRejectsOutdatedTokenVersion() throws Exception {
        String registerPayload = objectMapper.writeValueAsString(new RegisterRequest(
                "Fernanda Lima",
                "fernanda@example.com",
                "SenhaSegura123"
        ));
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated())
                .andReturn();

        AuthResponse authResponse = objectMapper.readValue(
                result.getResponse().getContentAsString(),
                AuthResponse.class
        );
        String token = authResponse.accessToken();

        // Authenticated via Bearer header passes security filter and hits 404 handler
        mockMvc.perform(get("/api/v1/unknown-route")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("RESOURCE_NOT_FOUND"));

        // Authenticated via HttpOnly cookie passes security filter and hits 404 handler
        mockMvc.perform(get("/api/v1/unknown-route")
                        .cookie(new Cookie("financas_token", token)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("RESOURCE_NOT_FOUND"));

        // Incrementing tokenVersion invalidates previously issued tokens
        User user = userRepository.findById(authResponse.user().id()).orElseThrow();
        user.incrementTokenVersion(OffsetDateTime.now(TimeZoneConfig.APP_ZONE_ID));
        userRepository.save(user);

        mockMvc.perform(get("/api/v1/unknown-route")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));
    }

    @Test
    void changePasswordUpdatesHashIncrementsTokenVersionAndInvalidatesPreviousTokens() throws Exception {
        String registerPayload = objectMapper.writeValueAsString(new RegisterRequest(
                "Lucas Mendes",
                "lucas@example.com",
                "SenhaAntiga123"
        ));
        MvcResult registerResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated())
                .andReturn();
        AuthResponse firstSession = objectMapper.readValue(
                registerResult.getResponse().getContentAsString(),
                AuthResponse.class
        );

        String loginPayload = objectMapper.writeValueAsString(new LoginRequest(
                "lucas@example.com",
                "SenhaAntiga123"
        ));
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload))
                .andExpect(status().isOk())
                .andReturn();
        AuthResponse secondSession = objectMapper.readValue(
                loginResult.getResponse().getContentAsString(),
                AuthResponse.class
        );

        String changePayload = objectMapper.writeValueAsString(new ChangePasswordRequest(
                "SenhaAntiga123",
                "SenhaNova456"
        ));
        MvcResult changeResult = mockMvc.perform(post("/api/v1/auth/change-password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + firstSession.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(changePayload))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("financas_token=")))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();
        AuthResponse refreshedSession = objectMapper.readValue(
                changeResult.getResponse().getContentAsString(),
                AuthResponse.class
        );

        User updatedUser = userRepository.findById(firstSession.user().id()).orElseThrow();
        assertThat(updatedUser.getTokenVersion()).isEqualTo(2);
        assertThat(passwordEncoder.matches("SenhaNova456", updatedUser.getPasswordHash())).isTrue();

        // Both tokens issued before the password change must now return 401
        mockMvc.perform(get("/api/v1/unknown-route")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + firstSession.accessToken()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/v1/unknown-route")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secondSession.accessToken()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));

        // New token issued after change-password is valid (passes security filter -> 404)
        mockMvc.perform(get("/api/v1/unknown-route")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + refreshedSession.accessToken()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("RESOURCE_NOT_FOUND"));

        // Old password no longer works on login; new password works
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload))
                .andExpect(status().isUnauthorized());

        String newLoginPayload = objectMapper.writeValueAsString(new LoginRequest(
                "lucas@example.com",
                "SenhaNova456"
        ));
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newLoginPayload))
                .andExpect(status().isOk());
    }

    @Test
    void changePasswordRejectsUnauthenticatedWrongCurrentSamePasswordAndInvalidInput() throws Exception {
        String registerPayload = objectMapper.writeValueAsString(new RegisterRequest(
                "Beatriz Costa",
                "beatriz@example.com",
                "SenhaAtual123"
        ));
        MvcResult registerResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated())
                .andReturn();
        AuthResponse session = objectMapper.readValue(
                registerResult.getResponse().getContentAsString(),
                AuthResponse.class
        );

        String validChangePayload = objectMapper.writeValueAsString(new ChangePasswordRequest(
                "SenhaAtual123",
                "NovaSenha456"
        ));
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validChangePayload))
                .andExpect(status().isUnauthorized());

        String wrongCurrentPayload = objectMapper.writeValueAsString(new ChangePasswordRequest(
                "SenhaErrada999",
                "NovaSenha456"
        ));
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + session.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(wrongCurrentPayload))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("BUSINESS_RULE_VIOLATION"))
                .andExpect(jsonPath("$.message").value("A senha atual informada está incorreta."));

        String samePasswordPayload = objectMapper.writeValueAsString(new ChangePasswordRequest(
                "SenhaAtual123",
                "SenhaAtual123"
        ));
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + session.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(samePasswordPayload))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("BUSINESS_RULE_VIOLATION"))
                .andExpect(jsonPath("$.message").value("A nova senha deve ser diferente da senha atual."));

        String shortNewPasswordPayload = objectMapper.writeValueAsString(new ChangePasswordRequest(
                "SenhaAtual123",
                "123"
        ));
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + session.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(shortNewPasswordPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));

        User unchangedUser = userRepository.findById(session.user().id()).orElseThrow();
        assertThat(unchangedUser.getTokenVersion()).isEqualTo(1);
    }
}
