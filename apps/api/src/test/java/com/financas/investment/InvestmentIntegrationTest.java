package com.financas.investment;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financas.account.AccountRepository;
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
class InvestmentIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InvestmentMovementRepository movementRepository;

    @Autowired
    private InvestmentRepository investmentRepository;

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
        movementRepository.deleteAll();
        investmentRepository.deleteAll();
        transactionRepository.deleteAll();
        categoryRepository.deleteAll();
        accountRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void portfolioSummaryMovementsAllocationAndUserIsolationWork() throws Exception {
        AuthResponse userA = registerUser("Talles", "inv-user-a@example.com");
        AuthResponse userB = registerUser("Outro", "inv-user-b@example.com");

        // 1. Create Fixed Income asset: invested 100000 (R$ 1.000,00), current 110000 (R$ 1.100,00) -> +10%
        MvcResult fixedRes = mockMvc.perform(post("/api/v1/investments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateInvestmentRequest(
                                "CDB Nubank",
                                null,
                                InvestmentClass.FIXED_INCOME,
                                "Nubank",
                                100000L,
                                110000L,
                                100,
                                "Liquidez diária"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.profitLossCents").value(10000))
                .andExpect(jsonPath("$.profitLossPercent").value(10))
                .andReturn();
        InvestmentResponse fixed = objectMapper.readValue(
                fixedRes.getResponse().getContentAsString(),
                InvestmentResponse.class
        );

        // 2. Create FII asset: invested 100000, current 90000 -> -10%
        mockMvc.perform(post("/api/v1/investments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateInvestmentRequest(
                                "Maxi Renda",
                                "mxrf11",
                                InvestmentClass.REAL_ESTATE,
                                "XP",
                                100000L,
                                90000L,
                                null,
                                null
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticker").value("MXRF11"))
                .andExpect(jsonPath("$.profitLossCents").value(-10000))
                .andExpect(jsonPath("$.profitLossPercent").value(-10));

        // 3. Portfolio summary: invested=200000, current=200000, allocation FIXED_INCOME=55%, REAL_ESTATE=45%
        mockMvc.perform(get("/api/v1/investments/summary")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalInvestedCents").value(200000))
                .andExpect(jsonPath("$.totalCurrentValueCents").value(200000))
                .andExpect(jsonPath("$.totalProfitLossCents").value(0))
                .andExpect(jsonPath("$.allocation.length()").value(2))
                .andExpect(jsonPath("$.allocation[0].assetClass").value("FIXED_INCOME"))
                .andExpect(jsonPath("$.allocation[0].percentage").value(55))
                .andExpect(jsonPath("$.allocation[1].assetClass").value("REAL_ESTATE"))
                .andExpect(jsonPath("$.allocation[1].percentage").value(45));

        // 4. Register contribution of 50000 on fixed income -> invested=150000, current=160000, profit=6.67%
        mockMvc.perform(post("/api/v1/investments/{id}/movements", fixed.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateInvestmentMovementRequest(
                                InvestmentMovementType.CONTRIBUTION,
                                50000L,
                                LocalDate.of(2026, 12, 31),
                                "Aporte mensal"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.investedAmountCents").value(150000))
                .andExpect(jsonPath("$.currentValueCents").value(160000))
                .andExpect(jsonPath("$.profitLossPercent").value(6.67))
                .andExpect(jsonPath("$.movementCount").value(1));

        // 4b. Editing investment after a movement preserves investedAmountCents (B2)
        mockMvc.perform(put("/api/v1/investments/{id}", fixed.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateInvestmentRequest(
                                "CDB Nubank 100%",
                                null,
                                InvestmentClass.FIXED_INCOME,
                                "Nubank",
                                100000L, // stale value must be ignored once movementCount > 0
                                162000L,
                                100,
                                "Atualizado"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("CDB Nubank 100%"))
                .andExpect(jsonPath("$.investedAmountCents").value(150000))
                .andExpect(jsonPath("$.currentValueCents").value(162000));

        // 5. Reject redemption exceeding current value
        mockMvc.perform(post("/api/v1/investments/{id}/movements", fixed.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateInvestmentMovementRequest(
                                InvestmentMovementType.REDEMPTION,
                                200000L,
                                LocalDate.of(2026, 12, 31),
                                null
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // 6. User B isolation
        mockMvc.perform(get("/api/v1/investments/summary")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCurrentValueCents").value(0))
                .andExpect(jsonPath("$.investments.length()").value(0));

        mockMvc.perform(delete("/api/v1/investments/{id}", fixed.id())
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
