package com.bhuvan.energypulse.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import com.bhuvan.energypulse.config.TestDatabase;

@SpringBootTest
@Import(TestDatabase.class)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class HomeControllerTest {

    @Autowired
    private MockMvc mvc;

    private void createHome(String json) throws Exception {
        mvc.perform(post("/api/homes").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated());
    }

    @Test
    void createReturns201WithLocationAndBody() throws Exception {
        mvc.perform(post("/api/homes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"My flat\", \"city\": \"Bengaluru\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/homes/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("My flat"))
                .andExpect(jsonPath("$.city").value("Bengaluru"))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void listShowsEveryHome() throws Exception {
        createHome("{\"name\": \"A\"}");
        createHome("{\"name\": \"B\"}");

        mvc.perform(get("/api/homes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[1].name").value("B"));
    }

    @Test
    void homesCanBeSearchedSortedAndPaged() throws Exception {
        createHome("{\"name\": \"Flat\", \"city\": \"Mysuru\"}");
        createHome("{\"name\": \"Shop\", \"city\": \"Pune\"}");
        createHome("{\"name\": \"Attic\", \"city\": \"Mysuru\"}");

        mvc.perform(get("/api/homes").param("search", "mysuru").param("sort", "name").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "2"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Attic"));
        mvc.perform(get("/api/homes").param("search", "mysuru").param("sort", "name").param("size", "1")
                        .param("page", "1"))
                .andExpect(jsonPath("$[0].name").value("Flat"));
    }

    @Test
    void unknownSortIs400() throws Exception {
        mvc.perform(get("/api/homes").param("sort", "readings"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Can't sort by 'readings'. Use one of: city, createdAt, id, name."));
    }

    @Test
    void blankNameIsRejectedWithFieldMessage() throws Exception {
        mvc.perform(post("/api/homes").contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fields.name").value("Enter a name for this home."));
    }

    @Test
    void malformedJsonIsRejected() throws Exception {
        mvc.perform(post("/api/homes").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void unknownHomeIs404() throws Exception {
        mvc.perform(get("/api/homes/42"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No home with id 42."));
    }

    @Test
    void nonNumericIdIs400() throws Exception {
        mvc.perform(get("/api/homes/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void updateThenDelete() throws Exception {
        createHome("{\"name\": \"Old name\"}");

        mvc.perform(put("/api/homes/1").contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"New name\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("New name"));

        mvc.perform(delete("/api/homes/1")).andExpect(status().isNoContent());
        mvc.perform(get("/api/homes/1")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/homes/1")).andExpect(status().isNotFound());
    }
}
