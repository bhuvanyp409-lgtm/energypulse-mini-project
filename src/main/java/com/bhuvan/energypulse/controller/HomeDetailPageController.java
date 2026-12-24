package com.bhuvan.energypulse.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.service.HomeService;
import com.bhuvan.energypulse.service.OverviewService;

/** The page for one home, with its daily pattern. */
@Controller
public class HomeDetailPageController {

    private final HomeService homes;
    private final OverviewService overviews;

    public HomeDetailPageController(HomeService homes, OverviewService overviews) {
        this.homes = homes;
        this.overviews = overviews;
    }

    @GetMapping("/homes/{id}")
    public String page(@PathVariable long id, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("home", homes.get(id));
            model.addAttribute("overview", overviews.overview(id));
        } catch (HomeNotFoundException e) {
            redirect.addFlashAttribute("error", "That home doesn't exist any more.");
            return "redirect:/";
        }
        return "home";
    }
}
