package com.enterprise.insurance.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.enterprise.insurance.domain.ClaimStatus;
import com.enterprise.insurance.domain.Decision;
import com.enterprise.insurance.dto.ClaimRequest;
import com.enterprise.insurance.dto.ClaimResponse;
import com.enterprise.insurance.exception.GlobalExceptionHandler;
import com.enterprise.insurance.security.SecurityConfig;
import com.enterprise.insurance.service.ClaimService;
import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ClaimController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@Disabled
class ClaimControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ClaimService claimService;

    private String validBody() {
        return """
                {"policyNumber":"POL-ABCD1234","claimAmount":2500.00,"incidentDate":"%s","description":"Hail damage"}
                """.formatted(LocalDate.now().minusDays(2));
    }

    private ClaimResponse sampleResponse(ClaimStatus status) {
        return new ClaimResponse("CLM-ABCD1234", "********1234", new BigDecimal("2500.00"),
                LocalDate.now().minusDays(2), status, 12);
    }

    @Test
    @WithMockUser(roles = "ADJUSTER")
    void submit_returns201_forValidPayload() throws Exception {
        when(claimService.submit(any(ClaimRequest.class))).thenReturn(sampleResponse(ClaimStatus.SUBMITTED));

        mockMvc.perform(post("/api/v1/claims").contentType(MediaType.APPLICATION_JSON).content(validBody()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.claimNumber").value("CLM-ABCD1234"))
                .andExpect(jsonPath("$.policyNumber").value("********1234"));
    }

    @Test
    @WithMockUser(roles = "ADJUSTER")
    void submit_returns400_forInvalidPayload_withoutEchoingRejectedValues() throws Exception {
        String badBody = """
                {"policyNumber":"BAD-NUMBER","claimAmount":-5,"incidentDate":"%s","description":""}
                """.formatted(LocalDate.now().minusDays(1));

        mockMvc.perform(post("/api/v1/claims").contentType(MediaType.APPLICATION_JSON).content(badBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Error"))
                .andExpect(jsonPath("$.errors.claimAmount").exists())
                .andExpect(jsonPath("$.errors.policyNumber").exists())
                .andExpect(jsonPath("$.errors.description").exists())
                .andExpect(content().string(not(containsString("BAD-NUMBER"))));
    }

    @Test
    @WithMockUser(roles = "ADJUSTER")
    void submit_returns400_forFutureIncidentDate() throws Exception {
        String body = """
                {"policyNumber":"POL-ABCD1234","claimAmount":100,"incidentDate":"%s","description":"x"}
                """.formatted(LocalDate.now().plusDays(5));

        mockMvc.perform(post("/api/v1/claims").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.incidentDate").exists());
    }

    @Test
    @WithMockUser(roles = "ADJUSTER")
    void adjudicate_returns403_forNonAdmin() throws Exception {
        mockMvc.perform(patch("/api/v1/claims/CLM-ABCD1234/adjudicate")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Forbidden"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adjudicate_returns200_forAdmin() throws Exception {
        when(claimService.adjudicate(eq("CLM-ABCD1234"), eq(Decision.APPROVE)))
                .thenReturn(sampleResponse(ClaimStatus.APPROVED));

        mockMvc.perform(patch("/api/v1/claims/CLM-ABCD1234/adjudicate")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void submit_returns401_whenUnauthenticated() throws Exception {
        mockMvc.perform(post("/api/v1/claims").contentType(MediaType.APPLICATION_JSON).content(validBody()))
                .andExpect(status().isUnauthorized());
    }
}
