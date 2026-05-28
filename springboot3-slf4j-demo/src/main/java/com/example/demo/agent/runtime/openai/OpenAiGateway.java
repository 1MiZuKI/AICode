package com.example.demo.agent.runtime.openai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

public class OpenAiGateway {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final OpenAiProperties properties;

    public OpenAiGateway(HttpClient httpClient, ObjectMapper objectMapper, OpenAiProperties properties) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    public boolean isConfigured() {
        return properties.isEnabled()
                && properties.getApiKey() != null
                && !properties.getApiKey().isBlank();
    }

    public LlmResult generatePodcastScript(String input, String persona, String tone, String overrideModel) {
        String model = pick(overrideModel, properties.getResponsesModel());
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", model);
        payload.put("input", """
                你是%s。
                请把用户主题改写成一段适合中文 AI 播客播报的完整串词。
                要求：
                1. 使用自然、专业、富有节奏感的中文。
                2. 直接输出最终串词，不要输出解释。
                3. 控制在 3 到 5 段。
                4. 语气风格：%s。

                用户主题：%s
                """.formatted(persona, tone, input));

        JsonNode jsonNode = postJson("/v1/responses", payload);
        return new LlmResult(model, extractOutputText(jsonNode));
    }

    public SpeechResult synthesizeSpeech(String input, String voice, String instructions, String modelOverride) {
        String model = pick(modelOverride, properties.getTtsModel());
        String format = properties.getTtsFormat();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", model);
        payload.put("input", input);
        payload.put("voice", pick(voice, properties.getTtsVoice()));
        payload.put("response_format", format);
        if (instructions != null && !instructions.isBlank()) {
            payload.put("instructions", instructions);
        }

        byte[] audioBytes = postBinary("/v1/audio/speech", payload);
        String mimeType = switch (format) {
            case "wav" -> "audio/wav";
            case "opus" -> "audio/opus";
            case "aac" -> "audio/aac";
            case "flac" -> "audio/flac";
            case "pcm" -> "audio/pcm";
            default -> "audio/mpeg";
        };
        String base64 = Base64.getEncoder().encodeToString(audioBytes);
        return new SpeechResult(model, pick(voice, properties.getTtsVoice()), format,
                "data:%s;base64,%s".formatted(mimeType, base64));
    }

    private JsonNode postJson(String path, Map<String, Object> payload) {
        HttpRequest request = baseRequest(path)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .POST(bodyPublisher(payload))
                .build();
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() >= 300) {
                throw new IllegalStateException("OpenAI request failed: " + response.statusCode() + " " + response.body());
            }
            return objectMapper.readTree(response.body());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("OpenAI request failed", exception);
        } catch (IOException exception) {
            throw new IllegalStateException("OpenAI request failed", exception);
        }
    }

    private byte[] postBinary(String path, Map<String, Object> payload) {
        HttpRequest request = baseRequest(path)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .POST(bodyPublisher(payload))
                .build();
        try {
            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() >= 300) {
                throw new IllegalStateException("OpenAI speech request failed: " + response.statusCode());
            }
            return response.body();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("OpenAI speech request failed", exception);
        } catch (IOException exception) {
            throw new IllegalStateException("OpenAI speech request failed", exception);
        }
    }

    private HttpRequest.Builder baseRequest(String path) {
        return HttpRequest.newBuilder()
                .uri(URI.create(properties.getBaseUrl() + path))
                .timeout(java.time.Duration.ofSeconds(90))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey());
    }

    private HttpRequest.BodyPublisher bodyPublisher(Map<String, Object> payload) {
        try {
            return HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to serialize request payload", exception);
        }
    }

    private String extractOutputText(JsonNode response) {
        JsonNode output = response.path("output");
        if (output.isArray()) {
            StringBuilder builder = new StringBuilder();
            for (JsonNode item : output) {
                JsonNode content = item.path("content");
                if (!content.isArray()) {
                    continue;
                }
                for (JsonNode contentItem : content) {
                    if ("output_text".equals(contentItem.path("type").asText())) {
                        if (!builder.isEmpty()) {
                            builder.append("\n");
                        }
                        builder.append(contentItem.path("text").asText(""));
                    }
                }
            }
            if (!builder.isEmpty()) {
                return builder.toString();
            }
        }
        return response.path("output_text").asText("");
    }

    private String pick(String override, String fallback) {
        return override != null && !override.isBlank() ? override : fallback;
    }

    public record LlmResult(String model, String text) {
    }

    public record SpeechResult(String model, String voice, String format, String audioUrl) {
    }
}
