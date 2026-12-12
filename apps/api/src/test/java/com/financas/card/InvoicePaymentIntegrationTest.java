package com.financas.card;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financas.account.AccountRepository;
import com.financas.account.AccountResponse;
import com.financas.account.CreateAccountRequest;
import com.financas.category.CategoryRepository;
import com.financas.category.CategoryResponse;
import com.financas.transaction.TransactionRepository;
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
class InvoicePaymentIntegrationTest {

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
    void registersPartialAndFullPaymentsWithExactProportionalAllocationAndAccountDebit() throws Exception {
        AuthResponse userA = registerUser("User A", "pay-a@example.com");
        AuthResponse userB = registerUser("User B", "pay-b@example.com");

        // Create account with R$ 500,00 (50000 cents)
        AccountResponse account = createAccount(userA, "Banco Principal", 50000L);
        AccountResponse archivedAccount = createAccount(userA, "Conta Antiga", 10000L);
        mockMvc.perform(post("/api/v1/accounts/{id}/archive", archivedAccount.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk());

        // Pick 3 expense categories ordered by ID ascending to match README Example 3 (A < B < C)
        List<CategoryResponse> categories = fetchExpenseCategories(userA).stream()
                .sorted(Comparator.comparing(CategoryResponse::id))
                .toList();
        CategoryResponse catA = categories.get(0);
        CategoryResponse catB = categories.get(1);
        CategoryResponse catC = categories.get(2);

        CreditCardResponse card = createCard(userA, "Nubank", 500000L, 10, 17);

        // Create 3 purchases on 2027-04-05 (before closing day 10 -> invoice 2027-04)
        // Total = 10000 cents: A=5000, B=3000, C=2000
        CardPurchaseResponse purchaseA = createPurchase(userA, card.id(), catA.id(), "Compra A", 5000L, 1, LocalDate.of(2027, 4, 5));
        createPurchase(userA, card.id(), catB.id(), "Compra B", 3000L, 1, LocalDate.of(2027, 4, 5));
        createPurchase(userA, card.id(), catC.id(), "Compra C", 2000L, 1, LocalDate.of(2027, 4, 5));

        // RN02: Card purchases must NOT alter account balance
        assertThat(fetchAccount(userA, account.id()).currentBalanceCents()).isEqualTo(50000L);

        // Fetch invoice 2027-04
        InvoiceDetailResponse invoiceBefore = fetchInvoice(userA, card.id(), "2027-04");
        assertThat(invoiceBefore.totalAmountCents()).isEqualTo(10000L);
        assertThat(invoiceBefore.paidAmountCents()).isEqualTo(0L);
        assertThat(invoiceBefore.remainingAmountCents()).isEqualTo(10000L);
        assertThat(invoiceBefore.status()).isEqualTo(InvoiceStatus.OPEN);
        Long invoiceId = invoiceBefore.invoiceId();

        // Cannot pay using archived account
        mockMvc.perform(post("/api/v1/invoices/{invoiceId}/payments", invoiceId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateInvoicePaymentRequest(
                                archivedAccount.id(), 1000L, LocalDate.of(2027, 5, 5)
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Payment 1 (README Example 3): R$ 33,33 (3333 cents) on 2027-05-05
        MvcResult pay1Res = mockMvc.perform(post("/api/v1/invoices/{invoiceId}/payments", invoiceId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateInvoicePaymentRequest(
                                account.id(), 3333L, LocalDate.of(2027, 5, 5)
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amountCents").value(3333))
                .andExpect(jsonPath("$.invoiceTotalAmountCents").value(10000))
                .andExpect(jsonPath("$.invoicePaidAmountCents").value(3333))
                .andExpect(jsonPath("$.invoiceRemainingAmountCents").value(6667))
                .andExpect(jsonPath("$.invoiceStatus").value("PARTIAL"))
                .andExpect(jsonPath("$.allocations.length()").value(3))
                .andExpect(jsonPath("$.allocations[0].categoryId").value(catA.id()))
                .andExpect(jsonPath("$.allocations[0].amountCents").value(1666))
                .andExpect(jsonPath("$.allocations[1].categoryId").value(catB.id()))
                .andExpect(jsonPath("$.allocations[1].amountCents").value(1000))
                .andExpect(jsonPath("$.allocations[2].categoryId").value(catC.id()))
                .andExpect(jsonPath("$.allocations[2].amountCents").value(667))
                .andReturn();
        assertThat(pay1Res.getResponse().getStatus()).isEqualTo(201);

        // RN02: Account balance debited by 3333 -> 46667
        assertThat(fetchAccount(userA, account.id()).currentBalanceCents()).isEqualTo(46667L);

        // RN06/RN07: Invoice status is PARTIAL and still listed in open invoices
        InvoiceDetailResponse invoicePartial = fetchInvoice(userA, card.id(), "2027-04");
        assertThat(invoicePartial.status()).isEqualTo(InvoiceStatus.PARTIAL);
        assertThat(invoicePartial.paidAmountCents()).isEqualTo(3333L);
        assertThat(invoicePartial.remainingAmountCents()).isEqualTo(6667L);

        mockMvc.perform(get("/api/v1/invoices/open")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("PARTIAL"))
                .andExpect(jsonPath("$[0].remainingAmountCents").value(6667));

        // RN09: Editing or deleting a purchase on a partially paid invoice is blocked
        mockMvc.perform(delete("/api/v1/credit-cards/{cardId}/purchases/{purchaseId}", card.id(), purchaseA.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isUnprocessableEntity());

        // RN07: Overpayment (6668 > 6667) is rejected
        mockMvc.perform(post("/api/v1/invoices/{invoiceId}/payments", invoiceId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateInvoicePaymentRequest(
                                account.id(), 6668L, LocalDate.of(2027, 5, 12)
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Payment 2 (README Example 3): R$ 66,67 (6667 cents) on 2027-05-12
        mockMvc.perform(post("/api/v1/invoices/{invoiceId}/payments", invoiceId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateInvoicePaymentRequest(
                                account.id(), 6667L, LocalDate.of(2027, 5, 12)
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amountCents").value(6667))
                .andExpect(jsonPath("$.invoicePaidAmountCents").value(10000))
                .andExpect(jsonPath("$.invoiceRemainingAmountCents").value(0))
                .andExpect(jsonPath("$.invoiceStatus").value("PAID"))
                .andExpect(jsonPath("$.allocations.length()").value(3))
                .andExpect(jsonPath("$.allocations[0].categoryId").value(catA.id()))
                .andExpect(jsonPath("$.allocations[0].amountCents").value(3334))
                .andExpect(jsonPath("$.allocations[1].categoryId").value(catB.id()))
                .andExpect(jsonPath("$.allocations[1].amountCents").value(2000))
                .andExpect(jsonPath("$.allocations[2].categoryId").value(catC.id()))
                .andExpect(jsonPath("$.allocations[2].amountCents").value(1333));

        // RN02: Account balance debited by full 10000 -> 40000
        assertThat(fetchAccount(userA, account.id()).currentBalanceCents()).isEqualTo(40000L);

        // RN06: Invoice is PAID and no longer listed in open invoices
        InvoiceDetailResponse invoicePaid = fetchInvoice(userA, card.id(), "2027-04");
        assertThat(invoicePaid.status()).isEqualTo(InvoiceStatus.PAID);
        assertThat(invoicePaid.remainingAmountCents()).isEqualTo(0L);

        mockMvc.perform(get("/api/v1/invoices/open")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // Further payment on a PAID invoice is rejected
        mockMvc.perform(post("/api/v1/invoices/{invoiceId}/payments", invoiceId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateInvoicePaymentRequest(
                                account.id(), 1L, LocalDate.of(2027, 5, 13)
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // List payments returns both payments in chronological order
        mockMvc.perform(get("/api/v1/invoices/{invoiceId}/payments", invoiceId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].amountCents").value(3333))
                .andExpect(jsonPath("$[1].amountCents").value(6667));

        // RN10: Account with invoice payments cannot be physically deleted
        mockMvc.perform(delete("/api/v1/accounts/{id}", account.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isUnprocessableEntity());

        // RNF05: Multi-user isolation
        mockMvc.perform(get("/api/v1/invoices/{invoiceId}/payments", invoiceId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB)))
                .andExpect(status().isNotFound());

        AccountResponse userBAccount = createAccount(userB, "Conta B", 50000L);
        mockMvc.perform(post("/api/v1/invoices/{invoiceId}/payments", invoiceId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateInvoicePaymentRequest(
                                userBAccount.id(), 100L, LocalDate.of(2027, 5, 13)
                        ))))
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

    private AccountResponse createAccount(AuthResponse user, String name, long initialBalanceCents) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/accounts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateAccountRequest(name, initialBalanceCents))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readValue(res.getResponse().getContentAsString(), AccountResponse.class);
    }

    private AccountResponse fetchAccount(AuthResponse user, Long accountId) throws Exception {
        MvcResult res = mockMvc.perform(get("/api/v1/accounts/{id}", accountId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(res.getResponse().getContentAsString(), AccountResponse.class);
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

    private CardPurchaseResponse createPurchase(
            AuthResponse user,
            Long cardId,
            Long categoryId,
            String description,
            long totalCents,
            int installments,
            LocalDate date) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/credit-cards/{cardId}/purchases", cardId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateCardPurchaseRequest(
                                categoryId, description, totalCents, installments, date
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readValue(res.getResponse().getContentAsString(), CardPurchaseResponse.class);
    }

    private InvoiceDetailResponse fetchInvoice(AuthResponse user, Long cardId, String yearMonth) throws Exception {
        MvcResult res = mockMvc.perform(get("/api/v1/credit-cards/{cardId}/invoices/{yearMonth}", cardId, yearMonth)
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(res.getResponse().getContentAsString(), InvoiceDetailResponse.class);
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
