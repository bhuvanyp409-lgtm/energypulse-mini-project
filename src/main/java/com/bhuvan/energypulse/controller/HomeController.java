package com.bhuvan.energypulse.controller;

import java.net.URI;
import java.util.List;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;

import com.bhuvan.energypulse.dto.HomeRequest;
import com.bhuvan.energypulse.dto.HomeResponse;
import com.bhuvan.energypulse.service.HomeService;

/** JSON API for homes. */
@RestController
@RequestMapping("/api/homes")
public class HomeController {

    private final HomeService service;

    public HomeController(HomeService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<HomeResponse>> list(@RequestParam(required = false) String search, @ParameterObject Pageable pageable) {
        return PagedList.of(service.list(search, pageable));
    }

    @PostMapping
    @ApiResponse(responseCode = "201", useReturnTypeSchema = true)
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
    @ApiResponse(responseCode = "204")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
