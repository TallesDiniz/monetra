package com.financas.exception;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.financas.config.TimeZoneConfig;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.Clock;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(
                Instant.parse("2027-03-10T17:30:00Z"),
                TimeZoneConfig.APP_ZONE_ID
        );
        this.mockMvc = MockMvcBuilders
                .standaloneSetup(new TestErrorController())
                .setControllerAdvice(new GlobalExceptionHandler(fixedClock))
                .build();
    }

    @Test
    void handlesBusinessExceptionWith422() throws Exception {
        mockMvc.perform(get("/test/business"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.error").value("BUSINESS_RULE_VIOLATION"))
                .andExpect(jsonPath("$.message")
                        .value("Não é possível editar uma parcela de fatura que já possui pagamento."))
                .andExpect(jsonPath("$.fieldErrors").isEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void handlesResourceNotFoundWith404() throws Exception {
        mockMvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Conta não encontrada."))
                .andExpect(jsonPath("$.fieldErrors").isEmpty());
    }

    @Test
    void handlesConflictWith409() throws Exception {
        mockMvc.perform(get("/test/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("CONFLICT"))
                .andExpect(jsonPath("$.message").value("Já existe uma categoria com este nome."));
    }

    @Test
    void handlesValidationErrorsWith400AndFieldErrors() throws Exception {
        mockMvc.perform(post("/test/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("Dados inválidos. Verifique os campos informados."))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("name"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("O nome é obrigatório."));
    }

    @Test
    void handlesMalformedJsonWith400() throws Exception {
        mockMvc.perform(post("/test/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.message").value("Corpo da requisição inválido ou malformado."));
    }

    @Test
    void handlesUnexpectedExceptionWith500WithoutLeakingDetails() throws Exception {
        mockMvc.perform(get("/test/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("INTERNAL_SERVER_ERROR"))
                .andExpect(jsonPath("$.message")
                        .value("Ocorreu um erro interno inesperado. Tente novamente mais tarde."))
                .andExpect(jsonPath("$.fieldErrors").isEmpty());
    }

    record SamplePayload(
            @NotBlank(message = "O nome é obrigatório.")
            String name
    ) {
    }

    @RestController
    @RequestMapping("/test")
    static class TestErrorController {

        @GetMapping("/business")
        void business() {
            throw new BusinessException("Não é possível editar uma parcela de fatura que já possui pagamento.");
        }

        @GetMapping("/not-found")
        void notFound() {
            throw new ResourceNotFoundException("Conta não encontrada.");
        }

        @GetMapping("/conflict")
        void conflict() {
            throw new ConflictException("Já existe uma categoria com este nome.");
        }

        @PostMapping("/validate")
        void validate(@Valid @RequestBody SamplePayload payload) {
            // Validated by Spring MVC
        }

        @GetMapping("/unexpected")
        void unexpected() {
            throw new RuntimeException("sensitive internal details");
        }
    }
}
