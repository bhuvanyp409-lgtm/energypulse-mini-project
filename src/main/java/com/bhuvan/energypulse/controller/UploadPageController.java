package com.bhuvan.energypulse.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.exception.UploadNotFoundException;
import com.bhuvan.energypulse.service.HomeService;
import com.bhuvan.energypulse.service.UploadJobService;

/** The progress page of a background upload. */
@Controller
public class UploadPageController {

    private final HomeService homes;
    private final UploadJobService uploads;

    public UploadPageController(HomeService homes, UploadJobService uploads) {
        this.homes = homes;
        this.uploads = uploads;
    }

    @GetMapping("/homes/{homeId}/uploads/{id}")
    public String page(@PathVariable long homeId, @PathVariable long id, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("home", homes.get(homeId));
            model.addAttribute("upload", uploads.get(homeId, id));
        } catch (HomeNotFoundException e) {
            redirect.addFlashAttribute("error", "That home doesn't exist any more.");
            return "redirect:/";
        } catch (UploadNotFoundException e) {
            redirect.addFlashAttribute("uploadError", "That upload isn't listed any more.");
            return "redirect:/homes/" + homeId + "/readings";
        }
        return "upload";
    }
}
