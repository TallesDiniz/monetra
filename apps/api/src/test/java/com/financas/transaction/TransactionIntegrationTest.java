package com.financas.transaction;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financas.account.AccountRepository;
import com.financas.account.AccountResponse;
import com.financas.category.CategoryRepository;
import com.financas.category.CategoryResponse;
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
class TransactionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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
        transactionRepository.deleteAll();
        categoryRepository.deleteAll();
        accountRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void crudBalanceCalculationAndRn10ProtectionWorkInCents() throws Exception {
        AuthResponse user = registerFinancasUser("Talles", "tx-owner@example.com");
        AccountResponse wallet = fetchAccounts(user).get(0);
        CategoryResponse salaryCat = fetchCategories(user, "INCOME").stream()
                .filter(c -> c.name().equals("Salário"))
                .findFirst()
                .orElseThrow();
        CategoryResponse foodCat = fetchCategories(user, "EXPENSE").stream()
                .filter(c -> c.name().equals("Alimentação"))
                .findFirst()
                .orElseThrow();

        // Create INCOME of R$ 5.000,00 (500000 cents)
        MvcResult incRes = mockMvc.perform(post("/api/v1/transactions")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateTransactionRequest(
                                TransactionType.INCOME,
                                wallet.id(),
                                salaryCat.id(),
                                "Salário mensal",
                                500000L,
                                LocalDate.of(2027, 3, 5)
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amountCents").value(500000))
                .andExpect(jsonPath("$.accountName").value("Carteira"))
                .andExpect(jsonPath("$.categoryName").value("Salário"))
                .andReturn();
        TransactionResponse incomeTx = objectMapper.readValue(
                incRes.getResponse().getContentAsString(),
                TransactionResponse.class
        );

        // Create EXPENSE of R$ 125,90 (12590 cents)
        MvcResult expRes = mockMvc.perform(post("/api/v1/transactions")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateTransactionRequest(
                                TransactionType.EXPENSE,
                                wallet.id(),
                                foodCat.id(),
                                "Supermercado",
                                12590L,
                                LocalDate.of(2027, 3, 12)
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        TransactionResponse expenseTx = objectMapper.readValue(
                expRes.getResponse().getContentAsString(),
                TransactionResponse.class
        );

        // Account balance must be 500000 - 12590 = 487410 cents
        mockMvc.perform(get("/api/v1/accounts/{id}", wallet.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentBalanceCents").value(487410));

        // RN10: physical deletion of account or category with history must fail with 422
        mockMvc.perform(delete("/api/v1/accounts/{id}", wallet.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(delete("/api/v1/categories/{id}", foodCat.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isUnprocessableEntity());

        // Update expense to 20000 cents -> balance becomes 480000 cents
        mockMvc.perform(put("/api/v1/transactions/{id}", expenseTx.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateTransactionRequest(
                                TransactionType.EXPENSE,
                                wallet.id(),
                                foodCat.id(),
                                "Supermercado completo",
                                20000L,
                                LocalDate.of(2027, 3, 13)
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amountCents").value(20000))
                .andExpect(jsonPath("$.description").value("Supermercado completo"));

        mockMvc.perform(get("/api/v1/accounts/{id}", wallet.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentBalanceCents").value(480000));

        // Delete expense -> balance returns to 500000 cents
        mockMvc.perform(delete("/api/v1/transactions/{id}", expenseTx.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/accounts/{id}", wallet.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentBalanceCents").value(500000));

        // Verify income still retrievable
        mockMvc.perform(get("/api/v1/transactions/{id}", incomeTx.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(incomeTx.id()));
    }

    @Test
    void validatesCategoryTypeCompatibilityFiltersAndUserIsolation() throws Exception {
        AuthResponse userA = registerFinancasUser("Ana", "tx-a@example.com");
        AuthResponse userB = registerFinancasUser("Bruno", "tx-b@example.com");

        AccountResponse walletA = fetchAccounts(userA).get(0);
        CategoryResponse incomeCatA = fetchCategories(userA, "INCOME").get(0);
        CategoryResponse expenseCatA = fetchCategories(userA, "EXPENSE").get(0);

        // Incompatible: EXPENSE transaction with INCOME category -> 422
        mockMvc.perform(post("/api/v1/transactions")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateTransactionRequest(
                                TransactionType.EXPENSE,
                                walletA.id(),
                                incomeCatA.id(),
                                "Incompativel",
                                1000L,
                                LocalDate.of(2027, 4, 1)
                        ))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message")
                        .value("A categoria selecionada não é compatível com o tipo da transação."));

        // Seed 2 transactions in different months for filtering
        mockMvc.perform(post("/api/v1/transactions")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateTransactionRequest(
                                TransactionType.INCOME,
                                walletA.id(),
                                incomeCatA.id(),
                                "Freela Março",
                                80000L,
                                LocalDate.of(2027, 3, 20)
                        ))))
                .andExpect(status().isCreated());

        MvcResult aprResult = mockMvc.perform(post("/api/v1/transactions")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateTransactionRequest(
                                TransactionType.EXPENSE,
                                walletA.id(),
                                expenseCatA.id(),
                                "Transporte Abril",
                                4500L,
                                LocalDate.of(2027, 4, 2)
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        TransactionResponse aprTx = objectMapper.readValue(
                aprResult.getResponse().getContentAsString(),
                TransactionResponse.class
        );

        // Filter by year + month
        mockMvc.perform(get("/api/v1/transactions")
                        .param("year", "2027")
                        .param("month", "4")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].description").value("Transporte Abril"));

        // Filter by year only
        mockMvc.perform(get("/api/v1/transactions")
                        .param("year", "2027")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // Filter by type + categoryId + accountId
        mockMvc.perform(get("/api/v1/transactions")
                        .param("type", "INCOME")
                        .param("accountId", walletA.id().toString())
                        .param("categoryId", incomeCatA.id().toString())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].description").value("Freela Março"));

        // User B sees 0 transactions and cannot read/delete User A's transaction
        mockMvc.perform(get("/api/v1/transactions")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/v1/transactions/{id}", aprTx.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB)))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/transactions/{id}", aprTx.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB)))
                .andExpect(status().isNotFound());
    }

    private AuthResponse registerFinancasUser(String name, String email) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest(name, email, "SenhaForte123")
                        )))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readValue(res.getResponse().getContentAsString(), AuthResponse.class);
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
