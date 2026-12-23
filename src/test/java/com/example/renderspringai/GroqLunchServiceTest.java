package com.example.renderspringai;

import com.example.renderspringai.service.GroqLunchService;
import com.example.renderspringai.service.GroqLunchService.RecommendationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class GroqLunchServiceTest {

    private static final String ENDPOINT = "https://api.groq.com/openai/v1/chat/completions";
    private final JsonMapper mapper = JsonMapper.builder().build();
    private MockRestServiceServer server;
    private RestClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = builder.build();
    }

    @Test
    void sendsOpenAiCompatibleRequestAndParsesMenu() {
        String content = mapper.writeValueAsString(Map.of(
                "name", "제육볶음",
                "description", "매콤한 돼지고기 볶음과 밥",
                "reason", "든든하게 먹기 좋은 메뉴입니다."));
        String completion = mapper.writeValueAsString(Map.of(
                "choices", List.of(Map.of("message", Map.of("content", content)))));

        server.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer test-key"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.model").value("openai/gpt-oss-120b"))
                .andExpect(jsonPath("$.messages[0].role").value("system"))
                .andExpect(jsonPath("$.messages[1].role").value("user"))
                .andExpect(jsonPath("$.response_format.type").value("json_object"))
                .andRespond(withSuccess(completion, MediaType.APPLICATION_JSON));

        var result = service("test-key").recommend();

        assertThat(result.name()).isEqualTo("제육볶음");
        assertThat(result.description()).contains("돼지고기");
        assertThat(result.reason()).contains("든든");
        server.verify();
    }

    @Test
    void missingApiKeyDoesNotMakeRequest() {
        assertThatThrownBy(() -> service("").recommend())
                .isInstanceOf(RecommendationException.class)
                .hasMessageContaining("GROQ_API_KEY");
        server.verify();
    }

    @Test
    void rateLimitReturnsSafeError() {
        server.expect(requestTo(ENDPOINT))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).body("private upstream details"));

        assertThatThrownBy(() -> service("test-key").recommend())
                .isInstanceOf(RecommendationException.class)
                .hasMessageContaining("사용량 제한")
                .hasMessageNotContaining("private upstream details");
        server.verify();
    }

    @Test
    void incompleteResponseIsRejected() {
        server.expect(requestTo(ENDPOINT))
                .andRespond(withSuccess("{\"choices\":[]}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> service("test-key").recommend())
                .isInstanceOf(RecommendationException.class)
                .hasMessageContaining("응답이 올바르지");
        server.verify();
    }

    private GroqLunchService service(String apiKey) {
        return new GroqLunchService(client, mapper, apiKey);
    }
}
