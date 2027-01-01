package com.bhuvan.energypulse.controller;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.bhuvan.energypulse.dto.ModelScoreResponse;
import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.exception.ModelNotTrainedException;
import com.bhuvan.energypulse.exception.NotEnoughReadingsException;
import com.bhuvan.energypulse.model.ForecastModel;
import com.bhuvan.energypulse.service.HomeService;
import com.bhuvan.energypulse.service.ModelService;
import com.bhuvan.energypulse.service.OverviewService;

/** The page for one home, with its daily pattern, model scores and forecasts. */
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
    public String page(@PathVariable long id,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                       @RequestParam(required = false) @Min(0) @Max(23) Integer hour,
                       Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("home", homes.get(id));
            model.addAttribute("overview", overviews.overview(id));
            List<ModelScoreResponse> scores = models.scores(id);
            model.addAttribute("scores", scores);
            model.addAttribute("canForecast",
                    scores.stream().anyMatch(score -> score.model() == ForecastModel.GRADIENT_BOOSTING));
            model.addAttribute("date", date);
            model.addAttribute("hour", hour);
            if (date != null && hour != null) {
                model.addAttribute("forecast", models.forecast(id, date, hour));
            }
        } catch (ModelNotTrainedException e) {
            model.addAttribute("error", e.getMessage());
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
