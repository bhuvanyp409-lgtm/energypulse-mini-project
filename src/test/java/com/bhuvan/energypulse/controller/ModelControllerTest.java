package com.bhuvan.energypulse.controller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import com.bhuvan.energypulse.config.TestDatabase;
import com.bhuvan.energypulse.model.Home;
import com.bhuvan.energypulse.repository.HomeRepository;

@SpringBootTest
@Import(TestDatabase.class)
@AutoConfigureMockMvc
@DirtiesContext
class ModelControllerTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private HomeRepository homes;

    private long flat;
    private long parents;

    @BeforeEach
    void twoHomes() {
        flat = homes.save(new Home("Flat", null, Instant.EPOCH)).getId();
        parents = homes.save(new Home("Parents", null, Instant.EPOCH)).getId();
    }

    private void uploadSample(long home) throws Exception {
        byte[] csv = Files.readAllBytes(Path.of("samples/example_flat_15min.csv"));
        mvc.perform(multipart("/api/homes/{id}/readings/csv", home).file(new MockMultipartFile("file", csv)))
                .andExpect(status().isCreated());
    }

    @Test
    void trainingStoresScoresForThatHomeOnly() throws Exception {
        uploadSample(flat);

        String trained = mvc.perform(post("/api/homes/{id}/model", flat))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].model", containsInAnyOrder("LINEAR_REGRESSION", "GRADIENT_BOOSTING")))
                .andExpect(jsonPath("$[0].r2").isNumber())
                .andExpect(jsonPath("$[0].mae").isNumber())
                .andExpect(jsonPath("$[0].rmse").isNumber())
                .andReturn().getResponse().getContentAsString();

        mvc.perform(get("/api/homes/{id}/model", flat)).andExpect(content().json(trained));
        mvc.perform(get("/api/homes/{id}/model", parents))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void tooFewReadingsIs409() throws Exception {
        mvc.perform(post("/api/homes/{id}/model", flat))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message", containsString("at least 200")));
    }

    @Test
    void unknownHomeIs404() throws Exception {
        mvc.perform(post("/api/homes/9999/model")).andExpect(status().isNotFound());
        mvc.perform(get("/api/homes/9999/model")).andExpect(status().isNotFound());
    }
}
