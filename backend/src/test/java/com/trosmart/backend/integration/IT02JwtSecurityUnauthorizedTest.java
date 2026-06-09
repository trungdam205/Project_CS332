package com.trosmart.backend.integration;

import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class IT02JwtSecurityUnauthorizedTest extends BaseIntegrationTest {

    @Test
    public void testIT02_JwtSecurityFilterUnauthorizedAccess() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized());
    }
}
