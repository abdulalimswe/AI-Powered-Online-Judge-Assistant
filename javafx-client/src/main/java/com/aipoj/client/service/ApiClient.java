package com.aipoj.client.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Singleton HTTP client for the Spring Boot backend.
 *
 * Usage:
 *   ApiClient client = ApiClient.getInstance();
 *   client.setToken(jwtToken);           // after login
 *   JsonNode data = client.get("/api/problems?page=0&size=20");
 *   JsonNode result = client.post("/api/submissions", bodyMap);
 */
public class ApiClient {

    private static final ApiClient INSTANCE = new ApiClient();
    private static final String BASE_URL = "http://localhost:8080";

    private final HttpClient    httpClient;
    private final ObjectMapper  mapper;
    private       String        jwtToken;

    private ApiClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.mapper = new ObjectMapper();
        this.mapper.findAndRegisterModules();   // register JavaTimeModule etc.
    }

    public static ApiClient getInstance() { return INSTANCE; }

    public void setToken(String token) { this.jwtToken = token; }
    public void clearToken()           { this.jwtToken = null; }
    public boolean isAuthenticated()   { return jwtToken != null; }

    // ─── HTTP helpers ─────────────────────────────────────────────

    public JsonNode get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .header("Authorization", "Bearer " + jwtToken)
                .header("Accept", "application/json")
                .GET()
                .build();
        return send(request);
    }

    public JsonNode post(String path, Object body) throws Exception {
        String json = mapper.writeValueAsString(body);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + jwtToken)
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return send(request);
    }

    public JsonNode postAnonymous(String path, Object body) throws Exception {
        String json = mapper.writeValueAsString(body);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return send(request);
    }

    public JsonNode put(String path, Object body) throws Exception {
        String json = mapper.writeValueAsString(body);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + jwtToken)
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return send(request);
    }

    public JsonNode delete(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .header("Authorization", "Bearer " + jwtToken)
                .DELETE()
                .build();
        return send(request);
    }

    private JsonNode send(HttpRequest request) throws Exception {
        HttpResponse<String> response = httpClient.send(
                request, HttpResponse.BodyHandlers.ofString());
        JsonNode node = mapper.readTree(response.body());
        if (response.statusCode() >= 400) {
            String error = node.path("error").asText("Request failed");
            throw new ApiException(response.statusCode(), error);
        }
        return node.path("data");
    }

    public ObjectMapper getMapper() { return mapper; }

    // ── Inner exception class ─────────────────────────────────────

    public static class ApiException extends RuntimeException {
        private final int statusCode;
        public ApiException(int statusCode, String message) {
            super(message);
            this.statusCode = statusCode;
        }
        public int getStatusCode() { return statusCode; }
    }
}

