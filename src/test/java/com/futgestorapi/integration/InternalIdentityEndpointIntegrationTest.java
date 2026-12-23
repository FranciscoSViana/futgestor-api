package com.futgestorapi.integration;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestPropertySource(properties = "futgestor.scheduler.secret=" + InternalIdentityEndpointIntegrationTest.TEST_SECRET)
class InternalIdentityEndpointIntegrationTest extends EndpointTestSupport {

    static final String TEST_SECRET = "segredo-somente-de-teste";
    private static final String URL = "/api/v1/internal/identity/purge-reset-tokens";

    @Test
    void withoutSecretIsForbidden() throws Exception {
        mvc.perform(post(URL)).andExpect(status().isForbidden());
    }

    @Test
    void wrongSecretIsForbidden() throws Exception {
        mvc.perform(post(URL).header("X-Scheduler-Secret", "errado")).andExpect(status().isForbidden());
    }

    @Test
    void correctSecretRunsWithoutSessionOrCsrf() throws Exception {
        mvc.perform(post(URL).header("X-Scheduler-Secret", TEST_SECRET))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deleted").isNumber());
    }
}
