package com.financas.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financas.account.AccountRepository;
import com.financas.card.CardPurchaseRepository;
import com.financas.card.CreditCardRepository;
import com.financas.card.InstallmentRepository;
import com.financas.card.InvoicePaymentAllocationRepository;
import com.financas.card.InvoicePaymentRepository;
import com.financas.card.InvoiceRepository;
import com.financas.category.CategoryRepository;
import com.financas.transaction.TransactionRepository;
import org.junit.jupiter.api.AfterEach;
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
class UserProfileIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InvoicePaymentAllocationRepository allocationRepository;

    @Autowired
    private InvoicePaymentRepository paymentRepository;

    @Autowired
    private InstallmentRepository installmentRepository;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private CardPurchaseRepository purchaseRepository;

    @Autowired
    private CreditCardRepository cardRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    @AfterEach
    void resetTables() {
        allocationRepository.deleteAll();
        paymentRepository.deleteAll();
        installmentRepository.deleteAll();
        invoiceRepository.deleteAll();
        purchaseRepository.deleteAll();
        transactionRepository.deleteAll();
        cardRepository.deleteAll();
        categoryRepository.deleteAll();
        accountRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void queriesAndUpdatesProfileWhileEnforcingEmailUniqueness() throws Exception {
        AuthResponse userA = registerUser("Alice Silva", "alice@example.com");
        registerUser("Bruno Costa", "bruno@example.com");

        // Unauthenticated returns 401
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized());

        // GET /api/v1/users/me returns authenticated user
        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userA.user().id()))
                .andExpect(jsonPath("$.name").value("Alice Silva"))
                .andExpect(jsonPath("$.email").value("alice@example.com"));

        // PATCH /api/v1/users/me updates name and email (normalizing email to lowercase)
        mockMvc.perform(patch("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateProfileRequest("  Alice M. Silva  ", "ALICE.NOVA@EXAMPLE.COM")
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice M. Silva"))
                .andExpect(jsonPath("$.email").value("alice.nova@example.com"));

        // Keeping own email with different casing succeeds
        mockMvc.perform(patch("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateProfileRequest("Alice", "Alice.Nova@Example.com")
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice"))
                .andExpect(jsonPath("$.email").value("alice.nova@example.com"));

        // Using another user's email returns 409 Conflict
        mockMvc.perform(patch("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateProfileRequest("Alice", "BRUNO@EXAMPLE.COM")
                        )))
                .andExpect(status().isConflict());

        // Invalid payload returns 400
        mockMvc.perform(patch("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateProfileRequest("   ", "email-invalido")
                        )))
                .andExpect(status().isBadRequest());
    }

    private AuthResponse registerUser(String name, String email) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest(name, email, "SenhaForte123")
                        )))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readValue(res.getResponse().getContentAsString(), AuthResponse.class);
    }

    private String bearer(AuthResponse auth) {
        return "Bearer " + auth.accessToken();
    }
}
