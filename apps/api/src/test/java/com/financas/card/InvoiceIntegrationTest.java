package com.financas.card;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financas.account.AccountRepository;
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
class InvoiceIntegrationTest {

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
    void returnsInvoiceDetailEmptyMonthAndOpenInvoicesSummary() throws Exception {
        AuthResponse userA = registerUser("User A", "inv-a@example.com");
        AuthResponse userB = registerUser("User B", "inv-b@example.com");
        CategoryResponse foodCat = fetchExpenseCategories(userA).get(0);
        CreditCardResponse card = createCard(userA, "Nubank", 500000L, 10, 17);

        // Purchase R$ 100,00 in 2x on 2027-03-10 -> invoices 2027-04 (5000) and 2027-05 (5000)
        mockMvc.perform(post("/api/v1/credit-cards/{cardId}/purchases", card.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateCardPurchaseRequest(
                                foodCat.id(), "Jantar", 10000L, 2, LocalDate.of(2027, 3, 10)
                        ))))
                .andExpect(status().isCreated());

        // Invoice 2027-04 has 1 item of 5000 cents, status OPEN
        mockMvc.perform(get("/api/v1/credit-cards/{cardId}/invoices/2027-04", card.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.invoiceId").isNumber())
                .andExpect(jsonPath("$.creditCardName").value("Nubank"))
                .andExpect(jsonPath("$.yearMonth").value("2027-04"))
                .andExpect(jsonPath("$.totalAmountCents").value(5000))
                .andExpect(jsonPath("$.paidAmountCents").value(0))
                .andExpect(jsonPath("$.remainingAmountCents").value(5000))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].description").value("Jantar"))
                .andExpect(jsonPath("$.items[0].installmentNumber").value(1))
                .andExpect(jsonPath("$.items[0].installmentCount").value(2));

        // Empty month returns 200 with 0 totals and empty items
        mockMvc.perform(get("/api/v1/credit-cards/{cardId}/invoices/2027-09", card.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmountCents").value(0))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.items").isEmpty());

        // Invalid yearMonth returns 422
        mockMvc.perform(get("/api/v1/credit-cards/{cardId}/invoices/2027-13", card.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isUnprocessableEntity());

        // Open invoices endpoint returns both 2027-04 and 2027-05 for userA, 0 for userB
        mockMvc.perform(get("/api/v1/invoices/open")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].yearMonth").value("2027-04"))
                .andExpect(jsonPath("$[1].yearMonth").value("2027-05"));

        mockMvc.perform(get("/api/v1/invoices/open")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // User B cannot query User A's card invoice
        mockMvc.perform(get("/api/v1/credit-cards/{cardId}/invoices/2027-04", card.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB)))
                .andExpect(status().isNotFound());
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

    private String bearer(AuthResponse auth) {
        return "Bearer " + auth.accessToken();
    }
}
