package com.bhuvan.energypulse.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.bhuvan.energypulse.dto.ReadingForm;
import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.exception.InvalidDateRangeException;
import com.bhuvan.energypulse.service.HomeService;
import com.bhuvan.energypulse.service.ReadingService;

import jakarta.validation.Valid;

/**
 * The readings web page for one home (templates/readings.html).
 *
 *   GET  /homes/{id}/readings?from=&to=   list readings; the date filter is a plain GET form
 *   POST /homes/{id}/readings             add one reading from the form, then redirect back
 *
 * Errors are shown on the page, not as JSON: an unknown home sends you back to
 * the homes list with a message; a reversed date range shows a message above
 * the table.
 */
@Controller
public class ReadingPageController {

    private final HomeService homes;
    private final ReadingService readings;

    public ReadingPageController(HomeService homes, ReadingService readings) {
        this.homes = homes;
        this.readings = readings;
    }

    @GetMapping("/homes/{id}/readings")
    public String page(@PathVariable long id,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                       Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("home", homes.get(id));
        } catch (HomeNotFoundException e) {
            redirect.addFlashAttribute("error", "That home doesn't exist any more.");
            return "redirect:/";
        }
        if (!model.containsAttribute("readingForm")) {
            model.addAttribute("readingForm", new ReadingForm());
        }
        fill(model, id, from, to);
        return "readings";
    }

    @PostMapping("/homes/{id}/readings")
    public String add(@PathVariable long id, @Valid @ModelAttribute("readingForm") ReadingForm form,
                      BindingResult errors, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("home", homes.get(id));
            if (errors.hasErrors()) {
                fill(model, id, null, null);
                return "readings";
            }
            readings.add(id, List.of(form.toRequest()));
        } catch (HomeNotFoundException e) {
            redirect.addFlashAttribute("error", "That home doesn't exist any more.");
            return "redirect:/";
        }
        redirect.addFlashAttribute("message", "Saved " + form.getKw() + " kW at " + form.getTimestamp() + ".");
        return "redirect:/homes/" + id + "/readings";
    }

    private void fill(Model model, long id, LocalDate from, LocalDate to) {
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("pageRows", ReadingService.PAGE_ROWS);
        try {
            model.addAttribute("summary", readings.summary(id, from, to));
        } catch (InvalidDateRangeException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("summary", readings.summary(id, null, null));
        }
    }
}
