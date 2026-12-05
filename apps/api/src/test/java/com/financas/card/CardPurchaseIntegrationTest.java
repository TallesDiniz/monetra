package com.financas.card;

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
class CardPurchaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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
    void readmeExample2InstallmentsRn02NoBalanceChangeRn10AndRn11Warning() throws Exception {
        AuthResponse user = registerUser("Talles", "purchase@example.com");
        AccountResponse wallet = fetchAccounts(user).get(0);
        CategoryResponse expenseCat = fetchCategories(user, "EXPENSE").get(0);
        CategoryResponse incomeCat = fetchCategories(user, "INCOME").get(0);

        // Card with limit R$ 500,00 (50000 cents), closing day 10, due day 17
        CreditCardResponse card = createCard(user, "Nubank", 50000L, 10, 17);

        // Reject INCOME category on credit card purchase
        mockMvc.perform(post("/api/v1/credit-cards/{cardId}/purchases", card.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateCardPurchaseRequest(
                                incomeCat.id(), "Inválida", 1000L, 1, LocalDate.of(2027, 3, 10)
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // README Example 2: R$ 100,00 (10000 cents) in 3x on closing day 2027-03-10 -> 2027-04, 2027-05, 2027-06
        MvcResult createRes = mockMvc.perform(post("/api/v1/credit-cards/{cardId}/purchases", card.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateCardPurchaseRequest(
                                expenseCat.id(),
                                "Compra 3x",
                                10000L,
                                3,
                                LocalDate.of(2027, 3, 10)
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.limitExceededWarning").value(false))
                .andExpect(jsonPath("$.installments.length()").value(3))
                .andExpect(jsonPath("$.installments[0].installmentNumber").value(1))
                .andExpect(jsonPath("$.installments[0].invoiceYearMonth").value("2027-04"))
                .andExpect(jsonPath("$.installments[0].amountCents").value(3334))
                .andExpect(jsonPath("$.installments[1].invoiceYearMonth").value("2027-05"))
                .andExpect(jsonPath("$.installments[1].amountCents").value(3333))
                .andExpect(jsonPath("$.installments[2].invoiceYearMonth").value("2027-06"))
                .andExpect(jsonPath("$.installments[2].amountCents").value(3333))
                .andReturn();
        CardPurchaseResponse purchase1 = objectMapper.readValue(
                createRes.getResponse().getContentAsString(),
                CardPurchaseResponse.class
        );

        // RN02: account balance MUST remain 0
        mockMvc.perform(get("/api/v1/accounts/{id}", wallet.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentBalanceCents").value(0));

        // RN10: physical deletion of card and category with purchase history must be blocked (422)
        mockMvc.perform(delete("/api/v1/credit-cards/{id}", card.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(delete("/api/v1/categories/{id}", expenseCat.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isUnprocessableEntity());

        // RN11: purchase exceeding R$ 500,00 limit succeeds with 201 and emits warning (no block!)
        mockMvc.perform(post("/api/v1/credit-cards/{cardId}/purchases", card.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateCardPurchaseRequest(
                                expenseCat.id(),
                                "Notebook",
                                60000L,
                                2,
                                LocalDate.of(2027, 3, 9)
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.limitExceededWarning").value(true))
                .andExpect(jsonPath("$.warningMessage").isNotEmpty())
                .andExpect(jsonPath("$.installments[0].invoiceYearMonth").value("2027-03"))
                .andExpect(jsonPath("$.installments[1].invoiceYearMonth").value("2027-04"));

        // Edit & delete purchase1 when invoices have no payments
        mockMvc.perform(put("/api/v1/credit-cards/{cardId}/purchases/{purchaseId}", card.id(), purchase1.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateCardPurchaseRequest(
                                expenseCat.id(),
                                "Compra 2x ajustada",
                                8000L,
                                2,
                                LocalDate.of(2027, 3, 9)
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.installments.length()").value(2))
                .andExpect(jsonPath("$.installments[0].invoiceYearMonth").value("2027-03"))
                .andExpect(jsonPath("$.installments[0].amountCents").value(4000));

        mockMvc.perform(delete("/api/v1/credit-cards/{cardId}/purchases/{purchaseId}", card.id(), purchase1.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isNoContent());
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

    private CreditCardResponse createCard(
            AuthResponse user, String name, long limitCents, int closingDay, int dueDay) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/credit-cards")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateCreditCardRequest(name, limitCents, closingDay, dueDay)
                        )))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readValue(res.getResponse().getContentAsString(), CreditCardResponse.class);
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

    private List<CategoryResponse> fetchCategories(AuthResponse user, String type) throws Exception {
        MvcResult res = mockMvc.perform(get("/api/v1/categories")
                        .param("type", type)
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isOk())
                .andReturn();
        return Arrays.asList(objectMapper.readValue(
                res.getResponse().getContentAsString(),
                CategoryResponse[].class
        ));
    }

    private String bearer(AuthResponse auth) {
        return "Bearer " + auth.accessToken();
    }
}
