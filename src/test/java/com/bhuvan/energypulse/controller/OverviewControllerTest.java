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
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import com.bhuvan.energypulse.config.TestDatabase;

@SpringBootTest
@Import(TestDatabase.class)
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
    void overviewShowsMonthsDailyKwhAndDemandLevels() throws Exception {
        mvc.perform(post("/api/homes/1/readings").contentType(MediaType.APPLICATION_JSON).content("""
                [ {"timestamp": "2025-01-04T10:00", "kw": 1.0},
                  {"timestamp": "2025-02-03T10:00", "kw": 2.0},
                  {"timestamp": "2025-02-04T10:00", "kw": 3.0} ]"""));

        mvc.perform(get("/api/homes/1/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.months", hasSize(2)))
                .andExpect(jsonPath("$.months[0].month").value("Jan"))
                .andExpect(jsonPath("$.months[1].kw").value(2.5))
                .andExpect(jsonPath("$.dailyKwh").value(48.0))
                .andExpect(jsonPath("$.weekdayKw").value(2.5))
                .andExpect(jsonPath("$.weekendKw").value(1.0))
                .andExpect(jsonPath("$.levels.lowBelow").value(2.0))
                .andExpect(jsonPath("$.levels.highFrom").value(2.8));
    }

    @Test
    void weekdayOnlyReadingsGet200WithNoWeekendAverage() throws Exception {
        mvc.perform(post("/api/homes/1/readings").contentType(MediaType.APPLICATION_JSON).content("""
                [ {"timestamp": "2025-01-01T10:00", "kw": 1.0} ]"""));

        mvc.perform(get("/api/homes/1/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weekdayKw").value(1.0))
                .andExpect(jsonPath("$.weekendKw").value(nullValue()));
    }

    @Test
    void homeWithNoReadingsGets200WithEmptyOverview() throws Exception {
        mvc.perform(get("/api/homes/1/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readings").value(0))
                .andExpect(jsonPath("$.busiestHour").value(nullValue()))
                .andExpect(jsonPath("$.levels").value(nullValue()))
                .andExpect(jsonPath("$.months", hasSize(0)))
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
