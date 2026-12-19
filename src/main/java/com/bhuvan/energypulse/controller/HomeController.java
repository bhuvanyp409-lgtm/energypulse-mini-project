package com.bhuvan.energypulse.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import com.bhuvan.energypulse.dto.HomeRequest;
import com.bhuvan.energypulse.dto.HomeResponse;
import com.bhuvan.energypulse.service.HomeService;

/**
 * HTTP layer for homes.
 *
 *   GET    /api/homes        list homes                 200
 *   POST   /api/homes        add a home                 201 + Location header
 *   GET    /api/homes/{id}   one home                   200, or 404
 *   PUT    /api/homes/{id}   change name or city        200, or 404
 *   DELETE /api/homes/{id}   remove a home              204, or 404
 *
 * @Valid runs the rules on HomeRequest; a bad body becomes a 400 in
 * GlobalExceptionHandler before this code runs.
 */
@RestController
@RequestMapping("/api/homes")
public class HomeController {

    private final HomeService service;

    public HomeController(HomeService service) {
        this.service = service;
    }

    @GetMapping
    public List<HomeResponse> list() {
        return service.list();
    }

    @PostMapping
    public ResponseEntity<HomeResponse> create(@Valid @RequestBody HomeRequest request) {
        HomeResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/homes/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    public HomeResponse get(@PathVariable long id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    public HomeResponse update(@PathVariable long id, @Valid @RequestBody HomeRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
