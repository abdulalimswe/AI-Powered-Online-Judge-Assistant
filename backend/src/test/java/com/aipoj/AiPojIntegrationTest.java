package com.aipoj;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for the full REST API.
 * Uses H2 in-memory database (test profile) to avoid MySQL dependency in CI.
 *
 * Test order: register → login → create problem → submit code → poll AI analysis
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AiPojIntegrationTest {

    @Autowired MockMvc       mvc;
    @Autowired ObjectMapper  mapper;

    // Shared state across test methods
    static String jwtToken;
    static Long   problemId;
    static Long   submissionId;

    // ─── Auth tests ───────────────────────────────────────────────

    @Test @Order(1)
    void register_shouldReturn201AndToken() throws Exception {
        Map<String, String> body = Map.of(
                "username", "testuser",
                "email",    "test@example.com",
                "password", "password123"
        );
        MvcResult result = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        JsonNode data = mapper.readTree(result.getResponse().getContentAsString())
                .path("data");
        jwtToken = data.path("token").asText();
        Assertions.assertFalse(jwtToken.isEmpty(), "JWT token should not be empty");
    }

    @Test @Order(2)
    void login_withValidCredentials_shouldReturn200() throws Exception {
        Map<String, String> body = Map.of(
                "username", "testuser",
                "password", "password123"
        );
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty());
    }

    @Test @Order(3)
    void login_withWrongPassword_shouldReturn401() throws Exception {
        Map<String, String> body = Map.of(
                "username", "testuser",
                "password", "wrongpassword"
        );
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(body)))
                .andExpect(status().isUnauthorized());
    }

    // ─── Problem tests ────────────────────────────────────────────

    @Test @Order(4)
    void listProblems_shouldReturn200WithoutAuth() throws Exception {
        mvc.perform(get("/api/problems"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test @Order(5)
    void createProblem_withoutAdminRole_shouldReturn403() throws Exception {
        Map<String, Object> body = Map.of(
                "title",           "Test Problem",
                "description",     "A test problem description",
                "difficultyLabel", "EASY",
                "timeLimitMs",     2000,
                "memoryLimitMb",   256
        );
        mvc.perform(post("/api/problems")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(body)))
                .andExpect(status().isForbidden());
    }

    // ─── Profile test ─────────────────────────────────────────────

    @Test @Order(6)
    void getMyProfile_withValidToken_shouldReturn200() throws Exception {
        mvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("testuser"));
    }

    @Test @Order(7)
    void getMyProfile_withoutToken_shouldReturn403() throws Exception {
        mvc.perform(get("/api/users/me"))
                .andExpect(status().isForbidden());
    }

    // ─── Validation tests ─────────────────────────────────────────

    @Test @Order(8)
    void register_withShortPassword_shouldReturn400() throws Exception {
        Map<String, String> body = Map.of(
                "username", "newuser2",
                "email",    "newuser2@test.com",
                "password", "short"  // less than 8 chars
        );
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test @Order(9)
    void register_withDuplicateUsername_shouldReturn409() throws Exception {
        Map<String, String> body = Map.of(
                "username", "testuser",           // duplicate
                "email",    "other@example.com",
                "password", "password123"
        );
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(body)))
                .andExpect(status().isConflict());
    }
}

