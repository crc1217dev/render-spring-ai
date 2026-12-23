package com.example.renderspringai.service;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
public class GroqLunchService {

    private static final String ENDPOINT = "https://api.groq.com/openai/v1/chat/completions";
    private static final String MODEL = "openai/gpt-oss-120b";

    private static final String SYSTEM_PROMPT = """
            당신은 한국에서 점심 메뉴를 추천하는 도우미입니다.
            일상적으로 구할 수 있는 다양한 한식, 중식, 일식, 양식 등에서
            오늘 점심으로 먹기 좋은 메뉴를 하나 골라주세요.
            한국어로 간결하게 작성하고, 다음 세 문자열 필드만 있는 JSON 객체를 반환하세요.
            - name: 메뉴 이름
            - description: 음식 특징과 곁들임을 한두 문장으로 설명
            - reason: 점심 메뉴로 추천하는 이유를 한 문장으로 설명
            Markdown이나 코드 블록은 사용하지 마세요.
            """;

    private final RestClient client;
    private final JsonMapper mapper;
    private final String apiKey;

    public GroqLunchService(
            @Qualifier("groqRestClient") RestClient client,
            JsonMapper mapper,
            @Value("${groq.api-key:}") String apiKey) {
        this.client = client;
        this.mapper = mapper;
        this.apiKey = apiKey.strip();
    }

    public Recommendation recommend() {
        if (apiKey.isBlank()) {
            throw new RecommendationException("서버에 GROQ_API_KEY 환경변수가 설정되지 않았습니다.");
        }

        var request = Map.of(
                "model", MODEL,
                "messages", List.of(
                        Map.of("role", "system", "content", SYSTEM_PROMPT),
                        Map.of("role", "user", "content", "오늘 점심으로 먹을 메뉴를 하나 추천해 줘.")),
                "reasoning_effort", "low",
                "temperature", 0.8,
                "max_completion_tokens", 1024,
                "response_format", Map.of("type", "json_object"));

        try {
            String response = client.post()
                    .uri(ENDPOINT)
                    .headers(headers -> headers.setBearerAuth(apiKey))
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(String.class);

            if (response == null || response.isBlank()) {
                throw invalidResponse();
            }

            JsonNode completion = mapper.readTree(response);
            String content = requiredText(completion.path("choices").path(0).path("message"), "content");
            JsonNode menu = mapper.readTree(content);

            return new Recommendation(
                    requiredText(menu, "name"),
                    requiredText(menu, "description"),
                    requiredText(menu, "reason"));
        } catch (RestClientResponseException e) {
            int status = e.getStatusCode().value();
            if (status == 401 || status == 403) {
                throw new RecommendationException("Groq API 인증에 실패했습니다. 서버 설정을 확인해 주세요.");
            }
            if (status == 429) {
                throw new RecommendationException("Groq API 사용량 제한에 도달했습니다. 잠시 후 다시 시도해 주세요.");
            }
            throw new RecommendationException("Groq API 요청에 실패했습니다. 잠시 후 다시 시도해 주세요.");
        } catch (ResourceAccessException e) {
            throw new RecommendationException("Groq API에 연결할 수 없거나 응답 시간이 초과되었습니다. 다시 시도해 주세요.");
        } catch (RestClientException e) {
            throw new RecommendationException("메뉴 추천 요청에 실패했습니다. 다시 시도해 주세요.");
        } catch (JacksonException e) {
            throw invalidResponse();
        }
    }

    private static String requiredText(JsonNode node, String key) {
        if (node == null) {
            throw invalidResponse();
        }
        JsonNode value = node.path(key);
        if (!value.isString() || value.asString().isBlank()) {
            throw invalidResponse();
        }
        return value.asString().strip();
    }

    private static RecommendationException invalidResponse() {
        return new RecommendationException("추천 응답이 올바르지 않습니다. 다시 추천받아 주세요.");
    }

    public record Recommendation(String name, String description, String reason) {
    }

    public static class RecommendationException extends RuntimeException {
        public RecommendationException(String message) {
            super(message);
        }
    }
}
