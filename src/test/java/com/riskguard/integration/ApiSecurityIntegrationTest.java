package com.riskguard.integration;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end through the real filter chain (JWT filter + @PreAuthorize) on an
 * in-memory H2 database. The bootstrap admin comes from application-test.yaml.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiSecurityIntegrationTest {

    @Autowired private MockMvc mvc;

    private String login(String username, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private String registerViewer() throws Exception {
        String name = "user" + UUID.randomUUID().toString().substring(0, 8);
        String body = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + name + "\",\"password\":\"Password123\",\"email\":\"" + name + "@x.com\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("VIEWER"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    @Test
    void protectedEndpoint_withoutToken_returns401() throws Exception {
        mvc.perform(get("/api/risk-entities")).andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpoint_withGarbageToken_returns401() throws Exception {
        mvc.perform(get("/api/risk-entities").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void login_withWrongPassword_returns401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registeringWithARoleField_stillCreatesViewer() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"wannabeadmin\",\"password\":\"Password123\","
                                + "\"email\":\"w@x.com\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("VIEWER"));
    }

    @Test
    void viewer_canRead_butCannotSubmitOrManageRules() throws Exception {
        String viewer = registerViewer();

        mvc.perform(get("/api/risk-entities").header("Authorization", "Bearer " + viewer))
                .andExpect(status().isOk());
        mvc.perform(post("/api/risk-entities").header("Authorization", "Bearer " + viewer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"entityType\":\"TRANSACTION\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/scoring-rules").header("Authorization", "Bearer " + viewer))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_fullFlow_submitScoreAuditAndDelete() throws Exception {
        String admin = login("admin", "AdminPass123");

        mvc.perform(post("/api/scoring-rules").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ruleName\":\"Big amount\",\"ruleType\":\"THRESHOLD_CHECK\","
                                + "\"thresholdValue\":1000,\"weight\":1,\"active\":true}"))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/scoring-rules").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ruleName\":\"x\",\"ruleType\":\"DOES_NOT_EXIST\",\"weight\":1,\"active\":true}"))
                .andExpect(status().isBadRequest());

        String created = mvc.perform(post("/api/risk-entities").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"entityType\":\"TRANSACTION\",\"amount\":5000,\"currency\":\"INR\","
                                + "\"sourceAccount\":\"ACC-1\",\"destinationAccount\":\"ACC-2\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(created, "$.id");

        mvc.perform(post("/api/risk-entities/" + id + "/score").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.newStatus").value("FLAGGED"));   // 5000 is 5x the 1000 threshold

        mvc.perform(get("/api/audit/entity/" + id).header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].action").value("SCORE_CALCULATED"))
                .andExpect(jsonPath("$[0].performedBy").value("admin"));

        mvc.perform(delete("/api/risk-entities/" + id).header("Authorization", "Bearer " + admin))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/risk-entities/" + id).header("Authorization", "Bearer " + admin))
                .andExpect(status().isNotFound());
    }
}
