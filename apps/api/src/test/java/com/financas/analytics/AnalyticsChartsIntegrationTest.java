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
import java.util.Comparator;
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
class AnalyticsChartsIntegrationTest {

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
    void aggregatesBalanceAndCategoriesConsistentlyWithAccountTransactionsAndInvoiceAllocations() throws Exception {
        AuthResponse userA = registerUser("User A", "charts-a@example.com");
        AuthResponse userB = registerUser("User B", "charts-b@example.com");

        AccountResponse bank = createAccount(userA, "Banco", 50000L);
        List<CategoryResponse> expenseCats = fetchCategories(userA, "EXPENSE").stream()
                .sorted(Comparator.comparing(CategoryResponse::id))
                .toList();
        CategoryResponse catA = expenseCats.get(0);
        CategoryResponse catB = expenseCats.get(1);
        CategoryResponse catC = expenseCats.get(2);
        CategoryResponse salaryCat = fetchCategories(userA, "INCOME").get(0);

        CreditCardResponse card = createCard(userA, "Nubank", 500000L, 10, 17);

        // Card purchases in April 2027 (README Example 3: A=5000, B=3000, C=2000 -> total 10000)
        createCardPurchase(userA, card.id(), catA.id(), "Compra A", 5000L, 1, LocalDate.of(2027, 4, 5));
        createCardPurchase(userA, card.id(), catB.id(), "Compra B", 3000L, 1, LocalDate.of(2027, 4, 5));
        createCardPurchase(userA, card.id(), catC.id(), "Compra C", 2000L, 1, LocalDate.of(2027, 4, 5));
        InvoiceDetailResponse aprInvoice = fetchInvoice(userA, card.id(), "2027-04");

        // Account transactions in May 2027: Income 20000 (May 2), Expense catA 1000 (May 3)
        createTransaction(userA, TransactionType.INCOME, bank.id(), salaryCat.id(), "Salário", 20000L, LocalDate.of(2027, 5, 2));
        createTransaction(userA, TransactionType.EXPENSE, bank.id(), catA.id(), "Lanche", 1000L, LocalDate.of(2027, 5, 3));

        // Payment 1 (3333) in May 2027 -> allocations: A=1666, B=1000, C=667
        payInvoice(userA, aprInvoice.invoiceId(), bank.id(), 3333L, LocalDate.of(2027, 5, 5));

        // Payment 2 (6667) in June 2027 -> allocations: A=3334, B=2000, C=1333
        payInvoice(userA, aprInvoice.invoiceId(), bank.id(), 6667L, LocalDate.of(2027, 6, 12));

        // 1. April 2027: 0 expenses (RN03 — card purchases do not count in purchase month)
        mockMvc.perform(get("/api/v1/analytics/by-category")
                        .param("period", "MONTH")
                        .param("year", "2027")
                        .param("month", "4")
                        .param("type", "EXPENSE")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmountCents").value(0))
                .andExpect(jsonPath("$.categories.length()").value(0));

        // 2. May 2027 balance: 5 weekly buckets, Sem 1 has income=20000 and expense=4333 (1000 + 3333)
        mockMvc.perform(get("/api/v1/analytics/balance")
                        .param("period", "MONTH")
                        .param("year", "2027")
                        .param("month", "5")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncomeCents").value(20000))
                .andExpect(jsonPath("$.totalExpenseCents").value(4333))
                .andExpect(jsonPath("$.netBalanceCents").value(15667))
                .andExpect(jsonPath("$.buckets.length()").value(5))
                .andExpect(jsonPath("$.buckets[0].label").value("Sem 1"))
                .andExpect(jsonPath("$.buckets[0].incomeCents").value(20000))
                .andExpect(jsonPath("$.buckets[0].expenseCents").value(4333));

        // 3. May 2027 by-category (EXPENSE): A = 1000 + 1666 = 2666, B = 1000, C = 667 (total 4333)
        mockMvc.perform(get("/api/v1/analytics/by-category")
                        .param("period", "MONTH")
                        .param("year", "2027")
                        .param("month", "5")
                        .param("type", "EXPENSE")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmountCents").value(4333))
                .andExpect(jsonPath("$.categories.length()").value(3))
                .andExpect(jsonPath("$.categories[0].categoryId").value(catA.id()))
                .andExpect(jsonPath("$.categories[0].amountCents").value(2666))
                .andExpect(jsonPath("$.categories[1].categoryId").value(catB.id()))
                .andExpect(jsonPath("$.categories[1].amountCents").value(1000))
                .andExpect(jsonPath("$.categories[2].categoryId").value(catC.id()))
                .andExpect(jsonPath("$.categories[2].amountCents").value(667));

        // 4. May 2027 by-category (INCOME): Salary = 20000 (100%)
        mockMvc.perform(get("/api/v1/analytics/by-category")
                        .param("period", "MONTH")
                        .param("year", "2027")
                        .param("month", "5")
                        .param("type", "INCOME")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmountCents").value(20000))
                .andExpect(jsonPath("$.categories.length()").value(1))
                .andExpect(jsonPath("$.categories[0].categoryId").value(salaryCat.id()))
                .andExpect(jsonPath("$.categories[0].percentage").value(100));

        // 5. Year 2027 balance: 12 monthly buckets, totalIncome=20000, totalExpense=11000
        mockMvc.perform(get("/api/v1/analytics/balance")
                        .param("period", "YEAR")
                        .param("year", "2027")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncomeCents").value(20000))
                .andExpect(jsonPath("$.totalExpenseCents").value(11000))
                .andExpect(jsonPath("$.netBalanceCents").value(9000))
                .andExpect(jsonPath("$.buckets.length()").value(12))
                .andExpect(jsonPath("$.buckets[4].label").value("Mai"))
                .andExpect(jsonPath("$.buckets[4].incomeCents").value(20000))
                .andExpect(jsonPath("$.buckets[4].expenseCents").value(4333))
                .andExpect(jsonPath("$.buckets[5].label").value("Jun"))
                .andExpect(jsonPath("$.buckets[5].expenseCents").value(6667));

        // 6. Year 2027 by-category (EXPENSE): A = 1000 + 5000 = 6000, B = 3000, C = 2000 (exact cent close!)
        mockMvc.perform(get("/api/v1/analytics/by-category")
                        .param("period", "YEAR")
                        .param("year", "2027")
                        .param("type", "EXPENSE")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmountCents").value(11000))
                .andExpect(jsonPath("$.categories[0].categoryId").value(catA.id()))
                .andExpect(jsonPath("$.categories[0].amountCents").value(6000))
                .andExpect(jsonPath("$.categories[1].categoryId").value(catB.id()))
                .andExpect(jsonPath("$.categories[1].amountCents").value(3000))
                .andExpect(jsonPath("$.categories[2].categoryId").value(catC.id()))
                .andExpect(jsonPath("$.categories[2].amountCents").value(2000));

        // 7. Isolation (RNF05): User B sees zeros
        mockMvc.perform(get("/api/v1/analytics/by-category")
                        .param("period", "YEAR")
                        .param("year", "2027")
                        .param("type", "EXPENSE")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmountCents").value(0))
                .andExpect(jsonPath("$.categories.length()").value(0));

        // 8. Month-over-month comparison: June 2027 (6667) vs May 2027 (4333) -> delta = +2334 (+53%)
        mockMvc.perform(get("/api/v1/analytics/by-category")
                        .param("period", "MONTH")
                        .param("year", "2027")
                        .param("month", "6")
                        .param("type", "EXPENSE")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmountCents").value(6667))
                .andExpect(jsonPath("$.previousTotalAmountCents").value(4333))
                .andExpect(jsonPath("$.deltaAmountCents").value(2334))
                .andExpect(jsonPath("$.deltaPercentage").value(53))
                .andExpect(jsonPath("$.categoryChanges.length()").value(3))
                .andExpect(jsonPath("$.categoryChanges[0].categoryId").value(catB.id()))
                .andExpect(jsonPath("$.categoryChanges[0].deltaAmountCents").value(1000));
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

    private void payInvoice(
            AuthResponse user, Long invoiceId, Long accountId, long amountCents, LocalDate date) throws Exception {
        mockMvc.perform(post("/api/v1/invoices/{invoiceId}/payments", invoiceId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateInvoicePaymentRequest(
                                accountId, amountCents, date
                        ))))
                .andExpect(status().isCreated());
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
