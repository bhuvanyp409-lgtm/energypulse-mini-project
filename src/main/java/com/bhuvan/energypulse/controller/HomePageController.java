package com.bhuvan.energypulse.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.bhuvan.energypulse.dto.HomeForm;
import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.service.HomeService;

import jakarta.validation.Valid;

/**
 * Web pages, made in Java with Thymeleaf. No JavaScript: the browser sends a
 * normal form, this controller handles it, and returns the name of a template
 * in src/main/resources/templates that Thymeleaf fills in with the model.
 *
 *   GET  /                    the homes page (templates/homes.html)
 *   POST /homes               add a home from the form
 *   POST /homes/{id}/delete   delete a home (HTML forms can only GET or POST)
 *
 * After a successful POST it redirects back to "/" (Post/Redirect/Get), so
 * refreshing the page doesn't submit the form twice.
 *
 * It uses the same HomeService as the JSON API (HomeController), so the rules
 * live in one place.
 */
@Controller
public class HomePageController {

    private final HomeService service;

    public HomePageController(HomeService service) {
        this.service = service;
    }

    @GetMapping("/")
    public String homes(Model model) {
        if (!model.containsAttribute("homeForm")) {
            model.addAttribute("homeForm", new HomeForm());
        }
        model.addAttribute("homes", service.list());
        return "homes";
    }

    @PostMapping("/homes")
    public String add(@Valid @ModelAttribute("homeForm") HomeForm form, BindingResult errors,
                      Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            // Show the same page again with the messages next to the fields.
            model.addAttribute("homes", service.list());
            return "homes";
        }
        String name = service.create(form.toRequest()).name();
        redirect.addFlashAttribute("message", "Added " + name + ".");
        return "redirect:/";
    }

    @PostMapping("/homes/{id}/delete")
    public String delete(@PathVariable long id, RedirectAttributes redirect) {
        try {
            String name = service.get(id).name();
            service.delete(id);
            redirect.addFlashAttribute("message", "Deleted " + name + ".");
        } catch (HomeNotFoundException e) {
            redirect.addFlashAttribute("error", "That home was already deleted.");
        }
        return "redirect:/";
    }
}
