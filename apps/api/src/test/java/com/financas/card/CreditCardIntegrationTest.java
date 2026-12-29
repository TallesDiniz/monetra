package com.financas.card;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financas.account.AccountRepository;
import com.financas.account.AccountResponse;
import com.financas.category.CategoryRepository;
import com.financas.category.CategoryResponse;
import com.financas.transaction.TransactionRepository;
import com.financas.user.AuthResponse;
import com.financas.user.RegisterRequest;
import com.financas.user.UserRepository;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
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
class CreditCardIntegrationTest {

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
    void crudUnlimitedCardsValidationAndArchiveWork() throws Exception {
        AuthResponse user = registerCardUser("Talles", "card-owner@example.com");

        // Create two cards (unlimited)
        MvcResult firstRes = mockMvc.perform(post("/api/v1/credit-cards")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateCreditCardRequest("Nubank", 500000L, 10, 17, "nubank")
                        )))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Nubank"))
                .andExpect(jsonPath("$.bankCode").value("NUBANK"))
                .andExpect(jsonPath("$.limitCents").value(500000))
                .andExpect(jsonPath("$.usedLimitCents").value(0))
                .andExpect(jsonPath("$.remainingLimitCents").value(500000))
                .andExpect(jsonPath("$.closingDay").value(10))
                .andExpect(jsonPath("$.dueDay").value(17))
                .andExpect(jsonPath("$.archived").value(false))
                .andReturn();
        CreditCardResponse card1 = objectMapper.readValue(
                firstRes.getResponse().getContentAsString(),
                CreditCardResponse.class
        );

        mockMvc.perform(post("/api/v1/credit-cards")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateCreditCardRequest("Inter", 300000L, 31, 7)
                        )))
                .andExpect(status().isCreated());

        // Validation rejects invalid closingDay/dueDay or non-positive limit
        mockMvc.perform(post("/api/v1/credit-cards")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateCreditCardRequest("Inválido", 0L, 32, 0)
                        )))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));

        // Update card
        mockMvc.perform(put("/api/v1/credit-cards/{id}", card1.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateCreditCardRequest("Nubank Ultravioleta", 1000000L, 12, 20, "ITAU")
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Nubank Ultravioleta"))
                .andExpect(jsonPath("$.bankCode").value("ITAU"))
                .andExpect(jsonPath("$.limitCents").value(1000000))
                .andExpect(jsonPath("$.closingDay").value(12))
                .andExpect(jsonPath("$.dueDay").value(20));

        // Archive card -> active list has 1, includeArchived=true has 2
        mockMvc.perform(post("/api/v1/credit-cards/{id}/archive", card1.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.archived").value(true))
                .andExpect(jsonPath("$.archivedAt").isNotEmpty());

        mockMvc.perform(get("/api/v1/credit-cards")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/v1/credit-cards")
                        .param("includeArchived", "true")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // Delete card without history
        mockMvc.perform(delete("/api/v1/credit-cards/{id}", card1.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isNoContent());

        assertThat(cardRepository.findById(card1.id())).isEmpty();
    }

    @Test
    void enforcesStrictUserIsolationAcrossCreditCards() throws Exception {
        AuthResponse userA = registerCardUser("User A", "card-a@example.com");
        AuthResponse userB = registerCardUser("User B", "card-b@example.com");

        MvcResult resA = mockMvc.perform(post("/api/v1/credit-cards")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateCreditCardRequest("Cartão A", 200000L, 5, 15)
                        )))
                .andExpect(status().isCreated())
                .andReturn();
        CreditCardResponse cardA = objectMapper.readValue(
                resA.getResponse().getContentAsString(),
                CreditCardResponse.class
        );

        mockMvc.perform(get("/api/v1/credit-cards")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/v1/credit-cards/{id}", cardA.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB)))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/v1/credit-cards/{id}", cardA.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateCreditCardRequest("Hack", 100L, 1, 1)
                        )))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/credit-cards/{id}/archive", cardA.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB)))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/credit-cards/{id}", cardA.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB)))
                .andExpect(status().isNotFound());
    }

    @Test
    void reflectsUsedAndRemainingLimitAfterPurchasesAndInvoicePayments() throws Exception {
        AuthResponse user = registerCardUser("Talles", "card-limit@example.com");
        AccountResponse wallet = fetchAccounts(user).get(0);
        CategoryResponse expenseCat = fetchExpenseCategories(user).get(0);

        MvcResult cardRes = mockMvc.perform(post("/api/v1/credit-cards")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateCreditCardRequest("Nubank", 100000L, 10, 17)
                        )))
                .andExpect(status().isCreated())
                .andReturn();
        CreditCardResponse card = objectMapper.readValue(
                cardRes.getResponse().getContentAsString(),
                CreditCardResponse.class
        );

        // Purchase of R$ 400,00 in 2x -> used=40000, remaining=60000
        MvcResult purchaseRes = mockMvc.perform(post("/api/v1/credit-cards/{cardId}/purchases", card.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateCardPurchaseRequest(
                                expenseCat.id(),
                                "Compras",
                                40000L,
                                2,
                                LocalDate.of(2027, 3, 5)
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        CardPurchaseResponse purchase = objectMapper.readValue(
                purchaseRes.getResponse().getContentAsString(),
                CardPurchaseResponse.class
        );

        mockMvc.perform(get("/api/v1/credit-cards")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].usedLimitCents").value(40000))
                .andExpect(jsonPath("$[0].remainingLimitCents").value(60000));

        // Pay first invoice (R$ 200,00) -> used=20000, remaining=80000
        Long firstInvoiceId = purchase.installments().get(0).invoiceId();
        mockMvc.perform(post("/api/v1/invoices/{invoiceId}/payments", firstInvoiceId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateInvoicePaymentRequest(
                                wallet.id(),
                                20000L,
                                LocalDate.of(2027, 3, 17)
                        ))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/credit-cards/{id}", card.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usedLimitCents").value(20000))
                .andExpect(jsonPath("$.remainingLimitCents").value(80000));
    }

    private List<AccountResponse> fetchAccounts(AuthResponse user) throws Exception {
        MvcResult res = mockMvc.perform(get("/api/v1/accounts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isOk())
                .andReturn();
        return Arrays.asList(objectMapper.readValue(
                res.getResponse().getContentAsString(),
                AccountResponse[].class
        ));
    }

    private List<CategoryResponse> fetchExpenseCategories(AuthResponse user) throws Exception {
        MvcResult res = mockMvc.perform(get("/api/v1/categories")
                        .param("type", "EXPENSE")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isOk())
                .andReturn();
        return Arrays.asList(objectMapper.readValue(
                res.getResponse().getContentAsString(),
                CategoryResponse[].class
        ));
    }

    private AuthResponse registerCardUser(String name, String email) throws Exception {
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
