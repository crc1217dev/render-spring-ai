package com.example.renderspringai;

import com.example.renderspringai.service.GroqLunchService;
import com.example.renderspringai.service.GroqLunchService.Recommendation;
import com.example.renderspringai.service.GroqLunchService.RecommendationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class HomeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GroqLunchService lunchService;

    @Test
    void homeRendersThymeleafTemplateWithoutCallingGroq() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(content().string(containsString("오늘 뭐 먹지?")));

        verifyNoInteractions(lunchService);
    }

    @Test
    void recommendationRedirectsWithResult() throws Exception {
        var result = new Recommendation("비빔밥", "채소와 밥을 비벼 먹는 메뉴", "든든한 한 끼입니다.");
        when(lunchService.recommend()).thenReturn(result);

        mockMvc.perform(post("/recommend"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute("recommendation", result));

        mockMvc.perform(get("/").flashAttr("recommendation", result))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("비빔밥")))
                .andExpect(content().string(containsString("든든한 한 끼입니다.")));
    }

    @Test
    void errorRedirectsWithFriendlyMessage() throws Exception {
        when(lunchService.recommend()).thenThrow(new RecommendationException("잠시 후 다시 시도해 주세요."));

        mockMvc.perform(post("/recommend"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute("error", "잠시 후 다시 시도해 주세요."));
    }

    @Test
    void modelOutputIsHtmlEscaped() throws Exception {
        var result = new Recommendation("<script>alert(1)</script>", "설명", "이유");

        mockMvc.perform(get("/").flashAttr("recommendation", result))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("&lt;script&gt;alert(1)&lt;/script&gt;")))
                .andExpect(content().string(not(containsString("<script>alert(1)</script>"))));
    }
}
