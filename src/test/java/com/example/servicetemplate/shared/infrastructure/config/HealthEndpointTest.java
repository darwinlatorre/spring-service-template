package com.example.servicetemplate.shared.infrastructure.config;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class HealthEndpointTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void reportsHealthWithoutASessionOrDetails() throws Exception {
        mvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist())
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    void exposesLivenessAndReadinessProbes() throws Exception {
        mvc.perform(get("/health/liveness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/health/readiness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void servesHealthOutsideAnActuatorPathAndKeepsOtherPathsPrivate() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isFound());
        mvc.perform(get("/actuator")).andExpect(status().isFound());
        mvc.perform(get("/env")).andExpect(status().isFound());
    }
}
