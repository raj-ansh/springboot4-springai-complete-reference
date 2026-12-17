package com.supporthub.first;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Renders the home page with a Thymeleaf template. */
@Controller
public class HomeController {

    private final SupportDesk desk;

    public HomeController(SupportDesk desk) {
        this.desk = desk;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("open", desk.isOpenNow());
        model.addAttribute("hours", desk.openingHours());
        model.addAttribute("topics", desk.popularTopics());
        return "home";   // resolved to src/main/resources/templates/home.html
    }
}
