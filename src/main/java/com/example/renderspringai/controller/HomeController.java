package com.example.renderspringai.controller;

import com.example.renderspringai.service.GroqLunchService;
import com.example.renderspringai.service.GroqLunchService.RecommendationException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class HomeController {

    private final GroqLunchService lunchService;

    public HomeController(GroqLunchService lunchService) {
        this.lunchService = lunchService;
    }

    @GetMapping("/")
    public String home() {
        return "index";
    }

    @PostMapping("/recommend")
    public String recommend(RedirectAttributes redirectAttributes) {
        try {
            redirectAttributes.addFlashAttribute("recommendation", lunchService.recommend());
        } catch (RecommendationException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        // Post/Redirect/Get: 새로고침 시 API를 다시 호출하지 않음.
        return "redirect:/";
    }
}
