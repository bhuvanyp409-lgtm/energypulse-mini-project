package com.bhuvan.energypulse.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.exception.NotEnoughReadingsException;
import com.bhuvan.energypulse.service.HomeService;
import com.bhuvan.energypulse.service.ModelService;
import com.bhuvan.energypulse.service.OverviewService;

/** The page for one home, with its daily pattern and model scores. */
@Controller
public class HomeDetailPageController {

    private final HomeService homes;
    private final OverviewService overviews;
    private final ModelService models;

    public HomeDetailPageController(HomeService homes, OverviewService overviews, ModelService models) {
        this.homes = homes;
        this.overviews = overviews;
        this.models = models;
    }

    @GetMapping("/homes/{id}")
    public String page(@PathVariable long id, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("home", homes.get(id));
            model.addAttribute("overview", overviews.overview(id));
            model.addAttribute("scores", models.scores(id));
        } catch (HomeNotFoundException e) {
            redirect.addFlashAttribute("error", "That home doesn't exist any more.");
            return "redirect:/";
        }
        return "home";
    }

    @PostMapping("/homes/{id}/model")
    public String train(@PathVariable long id, RedirectAttributes redirect) {
        try {
            models.train(id);
            redirect.addFlashAttribute("message", "Model trained.");
        } catch (NotEnoughReadingsException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        } catch (HomeNotFoundException e) {
            redirect.addFlashAttribute("error", "That home doesn't exist any more.");
            return "redirect:/";
        }
        return "redirect:/homes/" + id;
    }
}
