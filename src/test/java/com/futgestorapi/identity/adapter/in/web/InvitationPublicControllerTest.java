package com.futgestorapi.identity.adapter.in.web.controller;

import com.futgestorapi.identity.application.port.in.AcceptInvitationUseCase;
import com.futgestorapi.identity.domain.exception.InvitationNotFoundException;
import com.futgestorapi.shared.adapter.in.web.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class InvitationPublicControllerTest {

    private final AcceptInvitationUseCase useCase = mock(AcceptInvitationUseCase.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new InvitationPublicController(useCase))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    private static final String URL = "/api/v1/public/invitations/accept";

    @Test
    void validRequestReturns204AndCallsTheUseCase() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"tok-123\",\"password\":\"senha-segura-123\"}"))
                .andExpect(status().isNoContent());

        verify(useCase).execute(any());
    }

    @Test
    void blankFieldsReturn400WithValidationCodeAndNeverEchoTheValues() throws Exception {
        String body = mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[0].field").exists())
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain("senha-segura");
        verifyNoInteractions(useCase);
    }

    @Test
    void unknownInvitationBecomes404ThroughTheGlobalHandler() throws Exception {
        when(useCase.execute(any())).thenThrow(new InvitationNotFoundException());

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"nao-existe\",\"password\":\"senha-segura-123\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").exists());
    }

    @Test
    void requestToStringHidesTokenAndPassword() {
        var request = new com.futgestorapi.identity.adapter.in.web.dto.request.AcceptInvitationRequest(
                "tok-123", "senha-segura-123");

        assertThat(request.toString()).doesNotContain("tok-123").doesNotContain("senha-segura-123");
    }
}
