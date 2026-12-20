package com.futgestorapi.group.adapter.in.web.controller;

import com.futgestorapi.group.application.port.in.GetGroupBrandingUseCase;
import com.futgestorapi.group.domain.exception.GroupNotFoundException;
import com.futgestorapi.group.domain.model.FootballGroup;
import com.futgestorapi.group.domain.model.GroupBranding;
import com.futgestorapi.shared.adapter.in.web.exception.GlobalExceptionHandler;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GroupPublicControllerTest {

    private static final FootballGroup TQFC = new FootballGroup(
            new GroupId(UUID.randomUUID()), "tqfc", "TQFC", true, 2005,
            new GroupBranding(null, "#1B3FA0", "#D5202A", "#B8BEC6"));

    private static MockMvc mockMvc(GetGroupBrandingUseCase useCase) {
        return MockMvcBuilders.standaloneSetup(new GroupPublicController(useCase))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void returnsBrandingInTheShapeTheFrontendExpects() throws Exception {
        MockMvc mvc = mockMvc(slug -> TQFC);

        mvc.perform(get("/api/v1/public/groups/tqfc/branding"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("tqfc"))
                .andExpect(jsonPath("$.name").value("TQFC"))
                .andExpect(jsonPath("$.foundedYear").value(2005))
                .andExpect(jsonPath("$.colors.primary").value("#1B3FA0"))
                .andExpect(jsonPath("$.colors.secondary").value("#D5202A"))
                .andExpect(jsonPath("$.colors.accent").value("#B8BEC6"));
    }

    @Test
    void brandingIsCachedPubliclyForFiveMinutes() throws Exception {
        MockMvc mvc = mockMvc(slug -> TQFC);

        String cacheControl = mvc.perform(get("/api/v1/public/groups/tqfc/branding"))
                .andReturn().getResponse().getHeader("Cache-Control");

        assertThat(cacheControl).contains("max-age=300").contains("public");
    }

    @Test
    void answers404WithStableCodeWhenGroupIsMissing() throws Exception {
        MockMvc mvc = mockMvc(slug -> {
            throw new GroupNotFoundException();
        });

        mvc.perform(get("/api/v1/public/groups/nao-existe/branding"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Recurso não encontrado"))
                .andExpect(jsonPath("$.detail").value("Grupo não encontrado."))
                .andExpect(jsonPath("$.code").value("GROUP_NOT_FOUND"));
    }
}
