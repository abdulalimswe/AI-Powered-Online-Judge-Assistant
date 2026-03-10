package com.aipoj.client.service;

import com.fasterxml.jackson.databind.JsonNode;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.util.Map;

/**
 * Auth service — wraps login/register API calls.
 * Stores JWT token in ApiClient on success.
 */
public class AuthService {

    private final ApiClient client = ApiClient.getInstance();

    public JsonNode login(String username, String password) throws Exception {
        Map<String, String> body = Map.of("username", username, "password", password);
        JsonNode data = client.postAnonymous("/api/auth/login", body);
        String token = data.path("token").asText();
        if (!token.isEmpty()) {
            client.setToken(token);
        }
        return data;
    }

    public JsonNode register(String username, String email, String password) throws Exception {
        Map<String, String> body = Map.of(
                "username", username,
                "email", email,
                "password", password);
        JsonNode data = client.postAnonymous("/api/auth/register", body);
        String token = data.path("token").asText();
        if (!token.isEmpty()) {
            client.setToken(token);
        }
        return data;
    }

    public void logout() {
        client.clearToken();
    }
}

