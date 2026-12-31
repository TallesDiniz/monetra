package com.financas.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financas.category.CategoryRepository;
import com.financas.user.AuthResponse;
import com.financas.user.RegisterRequest;
import com.financas.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccountIntegrationTest {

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

    @BeforeEach
    void cleanDatabase() {
        categoryRepository.deleteAll();
        accountRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void crudAndArchiveFlowWorksForAuthenticatedUser() throws Exception {
        AuthResponse userA = registerUser("Usuario A", "usera@example.com");

        // Lists default account created on registration
        mockMvc.perform(get("/api/v1/accounts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Carteira"))
                .andExpect(jsonPath("$[0].initialBalanceCents").value(0))
                .andExpect(jsonPath("$[0].currentBalanceCents").value(0))
                .andExpect(jsonPath("$[0].archived").value(false));

        // Create account with initial balance in cents
        String createPayload = objectMapper.writeValueAsString(
                new CreateAccountRequest("Banco Inter", 150050L)
        );
        MvcResult createResult = mockMvc.perform(post("/api/v1/accounts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Banco Inter"))
                .andExpect(jsonPath("$.initialBalanceCents").value(150050))
                .andExpect(jsonPath("$.currentBalanceCents").value(150050))
                .andExpect(jsonPath("$.archived").value(false))
                .andReturn();

        AccountResponse created = objectMapper.readValue(
                createResult.getResponse().getContentAsString(),
                AccountResponse.class
        );

        // Rename account
        String renamePayload = objectMapper.writeValueAsString(new UpdateAccountRequest("Conta Inter PJ"));
        mockMvc.perform(patch("/api/v1/accounts/{id}", created.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(renamePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Conta Inter PJ"));

        // Archive account
        mockMvc.perform(post("/api/v1/accounts/{id}/archive", created.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.archived").value(true))
                .andExpect(jsonPath("$.archivedAt").isNotEmpty());

        // Active listing hides archived account; includeArchived=true shows it
        mockMvc.perform(get("/api/v1/accounts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/v1/accounts")
                        .param("includeArchived", "true")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // Unarchive restores the account to active list
        mockMvc.perform(post("/api/v1/accounts/{id}/unarchive", created.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.archived").value(false));

        mockMvc.perform(get("/api/v1/accounts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // Delete account with no movements
        mockMvc.perform(delete("/api/v1/accounts/{id}", created.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isNoContent());

        assertThat(accountRepository.findById(created.id())).isEmpty();
    }

    @Test
    void enforcesStrictUserIsolationAcrossAccounts() throws Exception {
        AuthResponse userA = registerUser("Usuario A", "a@example.com");
        AuthResponse userB = registerUser("Usuario B", "b@example.com");

        MvcResult createdByA = mockMvc.perform(post("/api/v1/accounts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateAccountRequest("Conta Privada A", 50000L))))
                .andExpect(status().isCreated())
                .andReturn();
        AccountResponse accountA = objectMapper.readValue(
                createdByA.getResponse().getContentAsString(),
                AccountResponse.class
        );

        // User B only sees their own default account
        mockMvc.perform(get("/api/v1/accounts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Carteira"));

        // User B cannot view, rename, archive or delete User A's account
        mockMvc.perform(get("/api/v1/accounts/{id}", accountA.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB)))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/v1/accounts/{id}", accountA.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateAccountRequest("Hack"))))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/accounts/{id}/archive", accountA.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB)))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/accounts/{id}", accountA.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB)))
                .andExpect(status().isNotFound());

        // Unauthenticated request returns 401
        mockMvc.perform(get("/api/v1/accounts"))
                .andExpect(status().isUnauthorized());
    }

    private AuthResponse registerUser(String name, String email) throws Exception {
        String payload = objectMapper.writeValueAsString(new RegisterRequest(name, email, "SenhaForte123"));
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), AuthResponse.class);
    }

    private String bearer(AuthResponse auth) {
        return "Bearer " + auth.accessToken();
    }
}
