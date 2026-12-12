package com.financas.analytics;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financas.account.AccountRepository;
import com.financas.account.AccountResponse;
import com.financas.account.CreateAccountRequest;
import com.financas.card.CardPurchaseRepository;
import com.financas.card.CreateCardPurchaseRequest;
import com.financas.card.CreateCreditCardRequest;
import com.financas.card.CreateInvoicePaymentRequest;
import com.financas.card.CreditCardRepository;
import com.financas.card.CreditCardResponse;
import com.financas.card.InstallmentRepository;
import com.financas.card.InvoiceDetailResponse;
import com.financas.card.InvoicePaymentAllocationRepository;
import com.financas.card.InvoicePaymentRepository;
import com.financas.card.InvoiceRepository;
import com.financas.category.CategoryRepository;
import com.financas.category.CategoryResponse;
import com.financas.transaction.CreateTransactionRequest;
import com.financas.transaction.TransactionRepository;
import com.financas.transaction.TransactionType;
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
class AnalyticsSummaryIntegrationTest {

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
    void returnsMonthlyAndYearlyHomeSummaryRespectingRn02Rn03AndIsolation() throws Exception {
        AuthResponse userA = registerUser("User A", "sum-a@example.com");
        AuthResponse userB = registerUser("User B", "sum-b@example.com");

        // User A creates an account with R$ 1.000,00 (100000 cents)
        AccountResponse bank = createAccount(userA, "Banco", 100000L);
        CategoryResponse salaryCat = fetchCategories(userA, "INCOME").get(0);
        CategoryResponse foodCat = fetchCategories(userA, "EXPENSE").get(0);

        // Jan 2027: Income R$ 500,00 (50000), Account Expense R$ 100,00 (10000)
        createTransaction(userA, TransactionType.INCOME, bank.id(), salaryCat.id(), "Salário Jan", 50000L, LocalDate.of(2027, 1, 5));
        createTransaction(userA, TransactionType.EXPENSE, bank.id(), foodCat.id(), "Mercado Jan", 10000L, LocalDate.of(2027, 1, 10));

        // Card purchase in Jan 2027: R$ 200,00 (20000) -> invoice 2027-01
        CreditCardResponse card = createCard(userA, "Nubank", 500000L, 15, 22);
        createCardPurchase(userA, card.id(), foodCat.id(), "Restaurante", 20000L, 1, LocalDate.of(2027, 1, 5));
        InvoiceDetailResponse janInvoice = fetchInvoice(userA, card.id(), "2027-01");

        // Pay R$ 80,00 (8000) of the Jan invoice on Feb 10, 2027 (partial payment)
        mockMvc.perform(post("/api/v1/invoices/{invoiceId}/payments", janInvoice.invoiceId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateInvoicePaymentRequest(
                                bank.id(), 8000L, LocalDate.of(2027, 2, 10)
                        ))))
                .andExpect(status().isCreated());

        // Expected consolidated balance: 100000 + 50000 - 10000 - 8000 = 132000 (RN02)
        // Jan 2027 summary:
        // - income = 50000
        // - expense = 10000 (card purchase NOT counted in Jan - RN03!)
        // - expenseRatioPercent = 20
        // - openInvoices = 1 (remaining 12000)
        mockMvc.perform(get("/api/v1/analytics/summary")
                        .param("period", "MONTH")
                        .param("year", "2027")
                        .param("month", "1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.period").value("MONTH"))
                .andExpect(jsonPath("$.year").value(2027))
                .andExpect(jsonPath("$.month").value(1))
                .andExpect(jsonPath("$.totalBalanceCents").value(132000))
                .andExpect(jsonPath("$.periodIncomeCents").value(50000))
                .andExpect(jsonPath("$.periodExpenseCents").value(10000))
                .andExpect(jsonPath("$.expenseRatioPercent").value(20))
                .andExpect(jsonPath("$.totalOpenInvoicesCents").value(12000))
                .andExpect(jsonPath("$.openInvoices.length()").value(1))
                .andExpect(jsonPath("$.openInvoices[0].remainingAmountCents").value(12000))
                .andExpect(jsonPath("$.recentTransactions.length()").value(2));

        // Feb 2027 summary:
        // - income = 0
        // - expense = 8000 (paid invoice counted in Feb - RN03!)
        // - expenseRatioPercent = 100
        mockMvc.perform(get("/api/v1/analytics/summary")
                        .param("period", "MONTH")
                        .param("year", "2027")
                        .param("month", "2")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBalanceCents").value(132000))
                .andExpect(jsonPath("$.periodIncomeCents").value(0))
                .andExpect(jsonPath("$.periodExpenseCents").value(8000))
                .andExpect(jsonPath("$.expenseRatioPercent").value(100))
                .andExpect(jsonPath("$.recentTransactions.length()").value(0));

        // Year 2027 summary:
        // - income = 50000
        // - expense = 10000 + 8000 = 18000
        // - expenseRatioPercent = 36
        mockMvc.perform(get("/api/v1/analytics/summary")
                        .param("period", "YEAR")
                        .param("year", "2027")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.period").value("YEAR"))
                .andExpect(jsonPath("$.year").value(2027))
                .andExpect(jsonPath("$.month").isEmpty())
                .andExpect(jsonPath("$.totalBalanceCents").value(132000))
                .andExpect(jsonPath("$.periodIncomeCents").value(50000))
                .andExpect(jsonPath("$.periodExpenseCents").value(18000))
                .andExpect(jsonPath("$.expenseRatioPercent").value(36))
                .andExpect(jsonPath("$.totalOpenInvoicesCents").value(12000))
                .andExpect(jsonPath("$.recentTransactions.length()").value(2));

        // Validation: MONTH without month param returns 422
        mockMvc.perform(get("/api/v1/analytics/summary")
                        .param("period", "MONTH")
                        .param("year", "2027")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isUnprocessableEntity());

        // Isolation: User B sees zeros
        mockMvc.perform(get("/api/v1/analytics/summary")
                        .param("period", "YEAR")
                        .param("year", "2027")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBalanceCents").value(0))
                .andExpect(jsonPath("$.periodIncomeCents").value(0))
                .andExpect(jsonPath("$.periodExpenseCents").value(0))
                .andExpect(jsonPath("$.totalOpenInvoicesCents").value(0))
                .andExpect(jsonPath("$.openInvoices.length()").value(0))
                .andExpect(jsonPath("$.recentTransactions.length()").value(0));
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

    private AccountResponse createAccount(AuthResponse user, String name, long initialBalanceCents) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/accounts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateAccountRequest(name, initialBalanceCents))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readValue(res.getResponse().getContentAsString(), AccountResponse.class);
    }

    private void createTransaction(
            AuthResponse user,
            TransactionType type,
            Long accountId,
            Long categoryId,
            String description,
            long amountCents,
            LocalDate date) throws Exception {
        mockMvc.perform(post("/api/v1/transactions")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateTransactionRequest(
                                type, accountId, categoryId, description, amountCents, date
                        ))))
                .andExpect(status().isCreated());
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

    private void createCardPurchase(
            AuthResponse user,
            Long cardId,
            Long categoryId,
            String description,
            long totalCents,
            int installments,
            LocalDate date) throws Exception {
        mockMvc.perform(post("/api/v1/credit-cards/{cardId}/purchases", cardId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateCardPurchaseRequest(
                                categoryId, description, totalCents, installments, date
                        ))))
                .andExpect(status().isCreated());
    }

    private InvoiceDetailResponse fetchInvoice(AuthResponse user, Long cardId, String yearMonth) throws Exception {
        MvcResult res = mockMvc.perform(get("/api/v1/credit-cards/{cardId}/invoices/{yearMonth}", cardId, yearMonth)
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(res.getResponse().getContentAsString(), InvoiceDetailResponse.class);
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
