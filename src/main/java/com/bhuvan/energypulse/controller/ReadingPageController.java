package com.bhuvan.energypulse.controller;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.bhuvan.energypulse.dto.CsvUploadResponse;
import com.bhuvan.energypulse.dto.ReadingForm;
import com.bhuvan.energypulse.exception.CsvFormatException;
import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.exception.InvalidDateRangeException;
import com.bhuvan.energypulse.exception.InvalidPageRequestException;
import com.bhuvan.energypulse.exception.UploadQueueFullException;
import com.bhuvan.energypulse.service.CsvUploadService;
import com.bhuvan.energypulse.service.HomeService;
import com.bhuvan.energypulse.service.ReadingService;
import com.bhuvan.energypulse.service.UploadJobService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/** The readings page for one home. */
@Controller
public class ReadingPageController {

    static final int PAGE_ROWS = 200;

    private final HomeService homes;
    private final ReadingService readings;
    private final CsvUploadService uploads;
    private final UploadJobService uploadJobs;
    private final DataSize backgroundFrom;

    public ReadingPageController(HomeService homes, ReadingService readings, CsvUploadService uploads,
                                 UploadJobService uploadJobs,
                                 @Value("${energypulse.upload.background-from}") DataSize backgroundFrom) {
        this.homes = homes;
        this.readings = readings;
        this.uploads = uploads;
        this.uploadJobs = uploadJobs;
        this.backgroundFrom = backgroundFrom;
    }

    @GetMapping("/homes/{id}/readings")
    public String page(@PathVariable long id,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                       Pageable pageable, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("home", homes.get(id));
        } catch (HomeNotFoundException e) {
            redirect.addFlashAttribute("error", "That home doesn't exist any more.");
            return "redirect:/";
        }
        if (!model.containsAttribute("readingForm")) {
            model.addAttribute("readingForm", new ReadingForm());
        }
        fill(model, id, from, to, PageRequest.of(pageable.getPageNumber(), PAGE_ROWS, pageable.getSort()));
        return "readings";
    }

    @PostMapping("/homes/{id}/readings")
    public String add(@PathVariable long id, @Valid @ModelAttribute("readingForm") ReadingForm form,
                      BindingResult errors, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("home", homes.get(id));
            if (errors.hasErrors()) {
                fill(model, id, null, null, PageRequest.of(0, PAGE_ROWS));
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

    @PostMapping("/homes/{id}/readings/csv")
    public String upload(@PathVariable long id, @RequestParam(required = false) MultipartFile file,
                         RedirectAttributes redirect) throws IOException {
        // Pressing Upload without choosing a file still sends an empty one.
        if (file == null || file.isEmpty()) {
            redirect.addFlashAttribute("uploadError", "Choose a CSV file with readings in it.");
            return "redirect:/homes/" + id + "/readings";
        }
        try (InputStream in = file.getInputStream()) {
            if (file.getSize() >= backgroundFrom.toBytes()) {
                return "redirect:/homes/" + id + "/uploads/" + uploadJobs.submit(id, in).id();
            }
            redirect.addFlashAttribute("message", describe(uploads.upload(id, in)));
        } catch (CsvFormatException e) {
            redirect.addFlashAttribute("uploadError", e.getMessage() + " Nothing was saved.");
        } catch (UploadQueueFullException e) {
            redirect.addFlashAttribute("uploadError", e.getMessage());
        } catch (HomeNotFoundException e) {
            redirect.addFlashAttribute("error", "That home doesn't exist any more.");
            return "redirect:/";
        }
        return "redirect:/homes/" + id + "/readings";
    }

    /**
     * Too-big files fail before upload() runs. The home id is read from the request
     * because an @ExceptionHandler can't take a @PathVariable.
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String tooBig(HttpServletRequest request, RedirectAttributes redirect) {
        Map<?, ?> path = (Map<?, ?>) request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        redirect.addFlashAttribute("uploadError",
                "That file is too big. Upload a shorter period, such as one year.");
        return "redirect:/homes/" + path.get("id") + "/readings";
    }

    /** e.g. "Uploaded: 4032 added, 12 replaced, 3 skipped with no power value." */
    private static String describe(CsvUploadResponse result) {
        String text = "Uploaded: " + result.added() + " added";
        if (result.replaced() > 0) {
            text += ", " + result.replaced() + " replaced";
        }
        if (result.skipped() > 0) {
            text += ", " + result.skipped() + " skipped with no power value";
        }
        return text + ".";
    }

    private void fill(Model model, long id, LocalDate from, LocalDate to, Pageable pageable) {
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        // As it was in the address, so that links to other pages keep it.
        model.addAttribute("sort", pageable.getSort().stream().findFirst().map(ReadingPageController::param).orElse(null));
        try {
            model.addAttribute("summary", readings.summary(id, from, to, pageable));
        } catch (InvalidDateRangeException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("summary", readings.summary(id, null, null, pageable));
        } catch (InvalidPageRequestException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("sort", null);
            model.addAttribute("summary", readings.summary(id, null, null, PageRequest.of(0, PAGE_ROWS)));
        }
    }

    private static String param(Sort.Order order) {
        return order.getProperty() + (order.isAscending() ? ",asc" : ",desc");
    }
}
