package com.futgestorapi.integration;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestPropertySource(properties = "futgestor.scheduler.secret=" + InternalBillingEndpointIntegrationTest.TEST_SECRET)
class InternalBillingEndpointIntegrationTest extends EndpointTestSupport {

    static final String TEST_SECRET = "segredo-somente-de-teste";
    private static final String URL = "/api/v1/internal/billing/generate-month";

    @Test
    void withoutSecretIsForbidden() throws Exception {
        mvc.perform(post(URL).param("month", "2031-03")).andExpect(status().isForbidden());
    }

    @Test
    void wrongSecretIsForbidden() throws Exception {
        mvc.perform(post(URL).param("month", "2031-03").header("X-Scheduler-Secret", "errado"))
                .andExpect(status().isForbidden());
    }

    @Test
    void correctSecretRunsWithoutSessionOrCsrfAndIsIdempotent() throws Exception {
        newTenant();

        mvc.perform(post(URL).param("month", "2031-03").header("X-Scheduler-Secret", TEST_SECRET))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.month").value("2031-03"))
                .andExpect(jsonPath("$.groups").isNumber());

        mvc.perform(post(URL).param("month", "2031-03").header("X-Scheduler-Secret", TEST_SECRET))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chargesCreated").value(0));
    }

    @Test
    void malformedMonthIsAClientError() throws Exception {
        mvc.perform(post(URL).param("month", "lixo").header("X-Scheduler-Secret", TEST_SECRET))
                .andExpect(status().isBadRequest());
    }
}
