package com.bhuvan.energypulse.controller;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.bhuvan.energypulse.dto.HomeForm;
import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.exception.InvalidPageRequestException;
import com.bhuvan.energypulse.service.HomeService;

import jakarta.validation.Valid;

/** The homes page. Deleting is a POST because HTML forms can't send DELETE. */
@Controller
public class HomePageController {

    static final int PAGE_ROWS = 20;

    private final HomeService service;

    public HomePageController(HomeService service) {
        this.service = service;
    }

    @GetMapping("/")
    public String homes(@RequestParam(required = false) String search, @RequestParam(defaultValue = "0") int page,
                        Model model) {
        if (!model.containsAttribute("homeForm")) {
            model.addAttribute("homeForm", new HomeForm());
        }
        model.addAttribute("search", search);
        try {
            model.addAttribute("homes", service.list(search, PageRequest.of(Math.max(page, 0), PAGE_ROWS)));
        } catch (InvalidPageRequestException e) {
            return "redirect:/";
        }
        return "homes";
    }

    @PostMapping("/homes")
    public String add(@Valid @ModelAttribute("homeForm") HomeForm form, BindingResult errors,
                      Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            model.addAttribute("homes", service.list(null, PageRequest.of(0, PAGE_ROWS)));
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
