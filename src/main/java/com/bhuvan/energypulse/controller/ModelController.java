package com.bhuvan.energypulse.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bhuvan.energypulse.dto.ModelScoreResponse;
import com.bhuvan.energypulse.service.ModelService;

/** JSON API for training a home's model and reading its scores. */
@RestController
@RequestMapping("/api/homes/{homeId}/model")
public class ModelController {

    private final ModelService service;

    public ModelController(ModelService service) {
        this.service = service;
    }

    @PostMapping
    public List<ModelScoreResponse> train(@PathVariable long homeId) {
        return service.train(homeId);
    }

    @GetMapping
    public List<ModelScoreResponse> scores(@PathVariable long homeId) {
        return service.scores(homeId);
    }
}
