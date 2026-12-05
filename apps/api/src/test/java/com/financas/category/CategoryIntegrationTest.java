package com.financas.category;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financas.account.AccountRepository;
import com.financas.user.AuthResponse;
import com.financas.user.RegisterRequest;
import com.financas.user.UserRepository;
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
class CategoryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @BeforeEach
    void cleanDatabase() {
        categoryRepository.deleteAll();
        accountRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void crudUniquenessAndArchiveFlowWorksForAuthenticatedUser() throws Exception {
        AuthResponse userA = registerUser("Usuario A", "cata@example.com");

        // Lists default categories filtered by type
        mockMvc.perform(get("/api/v1/categories")
                        .param("type", "EXPENSE")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7));

        mockMvc.perform(get("/api/v1/categories")
                        .param("type", "INCOME")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));

        // Create custom EXPENSE category
        MvcResult createResult = mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateCategoryRequest("Pets", CategoryType.EXPENSE)
                        )))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Pets"))
                .andExpect(jsonPath("$.type").value("EXPENSE"))
                .andExpect(jsonPath("$.archived").value(false))
                .andReturn();

        CategoryResponse created = objectMapper.readValue(
                createResult.getResponse().getContentAsString(),
                CategoryResponse.class
        );

        // Duplicate name for same (userId, type) case-insensitive returns 409
        mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateCategoryRequest("  pets ", CategoryType.EXPENSE)
                        )))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CONFLICT"));

        // Same name for different type (INCOME) is allowed
        mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateCategoryRequest("Pets", CategoryType.INCOME)
                        )))
                .andExpect(status().isCreated());

        // Rename to another case on itself succeeds
        mockMvc.perform(patch("/api/v1/categories/{id}", created.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateCategoryRequest("PETS"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("PETS"));

        // Rename colliding with existing category of same type fails with 409
        mockMvc.perform(patch("/api/v1/categories/{id}", created.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateCategoryRequest("lazer"))))
                .andExpect(status().isConflict());

        // Archive hides from default active list and appears when includeArchived=true
        mockMvc.perform(post("/api/v1/categories/{id}/archive", created.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.archived").value(true))
                .andExpect(jsonPath("$.archivedAt").isNotEmpty());

        mockMvc.perform(get("/api/v1/categories")
                        .param("type", "EXPENSE")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7));

        mockMvc.perform(get("/api/v1/categories")
                        .param("type", "EXPENSE")
                        .param("includeArchived", "true")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8));

        // Delete category without history
        mockMvc.perform(delete("/api/v1/categories/{id}", created.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isNoContent());

        assertThat(categoryRepository.findById(created.id())).isEmpty();
    }

    @Test
    void enforcesStrictUserIsolationAcrossCategories() throws Exception {
        AuthResponse userA = registerUser("Usuario A", "cat-a@example.com");
        AuthResponse userB = registerUser("Usuario B", "cat-b@example.com");

        MvcResult createdByA = mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateCategoryRequest("Assinaturas", CategoryType.EXPENSE)
                        )))
                .andExpect(status().isCreated())
                .andReturn();
        CategoryResponse categoryA = objectMapper.readValue(
                createdByA.getResponse().getContentAsString(),
                CategoryResponse.class
        );

        // User B can create a category with the same name for themselves
        mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateCategoryRequest("Assinaturas", CategoryType.EXPENSE)
                        )))
                .andExpect(status().isCreated());

        // User B cannot rename, archive, or delete User A's category
        mockMvc.perform(patch("/api/v1/categories/{id}", categoryA.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateCategoryRequest("Hack"))))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/categories/{id}/archive", categoryA.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB)))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/categories/{id}", categoryA.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB)))
                .andExpect(status().isNotFound());
    }

    private AuthResponse registerUser(String name, String email) throws Exception {
        String payload = objectMapper.writeValueAsString(new RegisterRequest(name, email, "SenhaForte123"));
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), AuthResponse.class);
    }

    private String bearer(AuthResponse auth) {
        return "Bearer " + auth.accessToken();
    }
}
