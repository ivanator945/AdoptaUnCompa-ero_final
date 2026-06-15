package com.daw.adoptauncompanero.servicio.impl;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.daw.adoptauncompanero.servicio.interfaces.OpenAiChatService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

@Service
public class OpenAiChatServiceImpl implements OpenAiChatService {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Value("${openai.api.key:}")
    private String apiKey;

    @Value("${openai.model:gpt-4.1-mini}")
    private String model;

    @Value("${openai.enabled:true}")
    private Boolean enabled;

    public OpenAiChatServiceImpl(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newHttpClient();
    }

    @Override
    public boolean disponible() {
        return Boolean.TRUE.equals(enabled)
                && apiKey != null
                && !apiKey.isBlank();
    }

    @Override
    public String generarRespuesta(
            String systemPrompt,
            String userPrompt
    ) {
        if (!disponible()) {
            throw new IllegalStateException("OpenAI no está configurado");
        }

        try {
            ObjectNode body = objectMapper.createObjectNode();

            body.put("model", model);
            body.put("temperature", 0.2);

            ArrayNode input = objectMapper.createArrayNode();

            ObjectNode systemMessage = objectMapper.createObjectNode();
            systemMessage.put("role", "system");
            systemMessage.put("content", systemPrompt);
            input.add(systemMessage);

            ObjectNode userMessage = objectMapper.createObjectNode();
            userMessage.put("role", "user");
            userMessage.put("content", userPrompt);
            input.add(userMessage);

            body.set("input", input);

            String jsonBody = objectMapper.writeValueAsString(body);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.openai.com/v1/responses"))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new RuntimeException(
                        "Error OpenAI HTTP " + response.statusCode() + ": " + response.body()
                );
            }

            JsonNode root = objectMapper.readTree(response.body());

            String outputText = extraerTexto(root);

            if (outputText == null || outputText.isBlank()) {
                return "He consultado la información, pero no he podido generar una respuesta clara ahora mismo.";
            }

            return outputText.trim();

        } catch (Exception e) {
            throw new RuntimeException("Error llamando a OpenAI", e);
        }
    }

    private String extraerTexto(JsonNode root) {
        JsonNode outputText = root.get("output_text");

        if (outputText != null && outputText.isTextual()) {
            return outputText.asText();
        }

        JsonNode output = root.get("output");

        if (output != null && output.isArray()) {
            StringBuilder sb = new StringBuilder();

            for (JsonNode item : output) {
                JsonNode content = item.get("content");

                if (content != null && content.isArray()) {
                    for (JsonNode c : content) {
                        JsonNode text = c.get("text");

                        if (text != null && text.isTextual()) {
                            sb.append(text.asText()).append("\n");
                        }
                    }
                }
            }

            return sb.toString();
        }

        return null;
    }
}