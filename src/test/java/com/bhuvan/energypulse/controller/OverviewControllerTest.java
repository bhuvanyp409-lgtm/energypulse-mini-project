package com.bhuvan.energypulse.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/** The overview API over HTTP: JSON shape and status codes. */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class OverviewControllerTest {

    @Autowired
    private MockMvc mvc;

    @BeforeEach
    void oneHome() throws Exception {
        mvc.perform(post("/api/homes").contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Flat\"}"));
    }

    @Test
    void overviewShowsHourlyAveragesAndBusiestHour() throws Exception {
        mvc.perform(post("/api/homes/1/readings").contentType(MediaType.APPLICATION_JSON).content("""
                [ {"timestamp": "2025-01-01T07:00", "kw": 1.0},
                  {"timestamp": "2025-01-01T19:00", "kw": 4.0},
                  {"timestamp": "2025-01-02T19:00", "kw": 5.0} ]"""));

        mvc.perform(get("/api/homes/1/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.homeId").value(1))
                .andExpect(jsonPath("$.readings").value(3))
                .andExpect(jsonPath("$.firstDay").value("2025-01-01"))
                .andExpect(jsonPath("$.lastDay").value("2025-01-02"))
                .andExpect(jsonPath("$.averageKw").value(3.333))
                .andExpect(jsonPath("$.busiestHour.hour").value(19))
                .andExpect(jsonPath("$.busiestHour.kw").value(4.5))
                .andExpect(jsonPath("$.quietestHour.hour").value(7))
                .andExpect(jsonPath("$.hours", hasSize(24)))
                .andExpect(jsonPath("$.hours[19].kw").value(4.5))
                .andExpect(jsonPath("$.hours[0].kw").value(nullValue()));
    }

    @Test
    void homeWithNoReadingsGets200WithEmptyOverview() throws Exception {
        mvc.perform(get("/api/homes/1/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readings").value(0))
                .andExpect(jsonPath("$.busiestHour").value(nullValue()))
                .andExpect(jsonPath("$.hours", hasSize(24)));
    }

    @Test
    void unknownHomeIs404() throws Exception {
        mvc.perform(get("/api/homes/99/overview"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void nonNumberIdIs400() throws Exception {
        mvc.perform(get("/api/homes/abc/overview")).andExpect(status().isBadRequest());
    }
}
