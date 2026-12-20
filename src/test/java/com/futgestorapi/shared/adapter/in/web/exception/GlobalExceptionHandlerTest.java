package com.futgestorapi.shared.adapter.in.web.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.exception.ConflictException;
import com.futgestorapi.shared.domain.exception.ForbiddenException;
import com.futgestorapi.shared.domain.exception.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new ThrowingController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void notFoundBecomes404WithCode() throws Exception {
        mvc.perform(get("/t/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("THING_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").value("Coisa não encontrada."));
    }

    @Test
    void conflictBecomes409() throws Exception {
        mvc.perform(get("/t/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("THING_CONFLICT"));
    }

    @Test
    void businessRuleBecomes422() throws Exception {
        mvc.perform(get("/t/rule"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("THING_RULE"));
    }

    @Test
    void accessDeniedBecomes403() throws Exception {
        mvc.perform(get("/t/denied"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @Test
    void unexpectedErrorBecomes500WithoutLeakingInternals() throws Exception {
        mvc.perform(get("/t/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.detail").value("Erro interno. Tente novamente mais tarde."));
    }

    @Test
    void standardMvcErrorsStillComeAsProblemDetails() throws Exception {
        mvc.perform(post("/t/not-found"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }

    @Test
    void forbiddenDomainExceptionBecomes403WithCode() throws Exception {
        mvc.perform(get("/t/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("THING_FORBIDDEN"));
    }

    @RestController
    static class ThrowingController {

        @GetMapping("/t/not-found")
        void notFound() {
            throw new NotFoundException("THING_NOT_FOUND", "Coisa não encontrada.") {
            };
        }

        @GetMapping("/t/conflict")
        void conflict() {
            throw new ConflictException("THING_CONFLICT", "Já existe.") {
            };
        }

        @GetMapping("/t/rule")
        void rule() {
            throw new BusinessRuleException("THING_RULE", "Regra violada.") {
            };
        }

        @GetMapping("/t/denied")
        void denied() {
            throw new AccessDeniedException("segredo interno");
        }

        @GetMapping("/t/boom")
        void boom() {
            throw new IllegalStateException("detalhe interno que não pode vazar");
        }

        @GetMapping("/t/forbidden")
        void forbidden() {
            throw new ForbiddenException("THING_FORBIDDEN", "Sem permissão.") {
            };
        }
    }
}
