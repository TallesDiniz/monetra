package com.financas.goal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financas.account.AccountRepository;
import com.financas.account.AccountResponse;
import com.financas.account.CreateAccountRequest;
import com.financas.category.CategoryRepository;
import com.financas.transaction.TransactionRepository;
import com.financas.user.AuthResponse;
import com.financas.user.RegisterRequest;
import com.financas.user.UserRepository;
import java.time.LocalDate;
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
class GoalIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private GoalItemRepository goalItemRepository;

    @Autowired
    private GoalRepository goalRepository;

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
        goalItemRepository.deleteAll();
        goalRepository.deleteAll();
        transactionRepository.deleteAll();
        categoryRepository.deleteAll();
        accountRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void financialGoalsManualAndLinkedAccountAndShoppingListWorkWithUserIsolation() throws Exception {
        AuthResponse userA = registerUser("Talles", "goal-a@example.com");
        AuthResponse userB = registerUser("Outro", "goal-b@example.com");

        // Create a reserve account with R$ 3.000,00 (300000 cents)
        MvcResult accRes = mockMvc.perform(post("/api/v1/accounts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateAccountRequest("Reserva", 300000L))))
                .andExpect(status().isCreated())
                .andReturn();
        AccountResponse reserveAccount = objectMapper.readValue(
                accRes.getResponse().getContentAsString(),
                AccountResponse.class
        );

        // 1. Financial goal linked to reserve account: target R$ 10.000,00 -> 30% automatic progress
        mockMvc.perform(post("/api/v1/goals")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateGoalRequest(
                                "Reserva de emergência",
                                "6 meses de despesas",
                                GoalType.FINANCIAL,
                                GoalPriority.ESSENTIAL,
                                1000000L,
                                0L,
                                reserveAccount.id(),
                                LocalDate.of(2027, 12, 31)
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currentAmountCents").value(300000))
                .andExpect(jsonPath("$.remainingAmountCents").value(700000))
                .andExpect(jsonPath("$.progressPercent").value(30))
                .andExpect(jsonPath("$.linkedAccountName").value("Reserva"));

        // 2. Manual financial goal + contribution
        MvcResult manualRes = mockMvc.perform(post("/api/v1/goals")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateGoalRequest(
                                "Viagem",
                                null,
                                GoalType.FINANCIAL,
                                GoalPriority.OPTIONAL,
                                200000L,
                                50000L,
                                null,
                                null
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.progressPercent").value(25))
                .andReturn();
        GoalResponse manualGoal = objectMapper.readValue(
                manualRes.getResponse().getContentAsString(),
                GoalResponse.class
        );

        mockMvc.perform(post("/api/v1/goals/{goalId}/contribute", manualGoal.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ContributeGoalRequest(150000L))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentAmountCents").value(200000))
                .andExpect(jsonPath("$.remainingAmountCents").value(0))
                .andExpect(jsonPath("$.progressPercent").value(100))
                .andExpect(jsonPath("$.completed").value(true));

        // 3. Shopping goal with items
        MvcResult shopRes = mockMvc.perform(post("/api/v1/goals")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateGoalRequest(
                                "Setup de trabalho",
                                "Periféricos",
                                GoalType.SHOPPING,
                                GoalPriority.ESSENTIAL,
                                0L,
                                0L,
                                null,
                                null
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        GoalResponse shopGoal = objectMapper.readValue(
                shopRes.getResponse().getContentAsString(),
                GoalResponse.class
        );

        mockMvc.perform(post("/api/v1/goals/{goalId}/items", shopGoal.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateGoalItemRequest("Mouse", 25000L))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.targetAmountCents").value(25000))
                .andExpect(jsonPath("$.items.length()").value(1));

        MvcResult withTwoItems = mockMvc.perform(post("/api/v1/goals/{goalId}/items", shopGoal.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateGoalItemRequest("Teclado", 75000L))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.targetAmountCents").value(100000))
                .andExpect(jsonPath("$.remainingAmountCents").value(100000))
                .andReturn();
        GoalResponse updatedShop = objectMapper.readValue(
                withTwoItems.getResponse().getContentAsString(),
                GoalResponse.class
        );

        Long mouseItemId = updatedShop.items().get(0).id();
        mockMvc.perform(put("/api/v1/goals/{goalId}/items/{itemId}", shopGoal.id(), mouseItemId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateGoalItemRequest(null, null, true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentAmountCents").value(25000))
                .andExpect(jsonPath("$.remainingAmountCents").value(75000))
                .andExpect(jsonPath("$.progressPercent").value(25))
                .andExpect(jsonPath("$.completed").value(false));

        // 4. Isolation: User B sees 0 goals and cannot edit User A's goal
        mockMvc.perform(get("/api/v1/goals")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(delete("/api/v1/goals/{goalId}", shopGoal.id())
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

    private String bearer(AuthResponse auth) {
        return "Bearer " + auth.accessToken();
    }
}
