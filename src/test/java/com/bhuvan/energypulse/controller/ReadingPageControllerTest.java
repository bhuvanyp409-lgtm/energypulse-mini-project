package com.bhuvan.energypulse.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/** The readings page: rendering, the add form, and the date filter. */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ReadingPageControllerTest {

    @Autowired
    private MockMvc mvc;

    @BeforeEach
    void aHome() throws Exception {
        mvc.perform(post("/homes").param("name", "My flat"));
    }

    @Test
    void homesListLinksToTheReadingsPage() throws Exception {
        mvc.perform(get("/"))
                .andExpect(content().string(containsString("href=\"/homes/1/readings\"")));
    }

    @Test
    void emptyHomeSaysNoReadingsYet() throws Exception {
        mvc.perform(get("/homes/1/readings"))
                .andExpect(status().isOk())
                .andExpect(view().name("readings"))
                .andExpect(content().string(containsString("My flat")))
                .andExpect(content().string(containsString("No readings yet")));
    }

    @Test
    void addingAReadingRedirectsAndShowsItInTheTable() throws Exception {
        mvc.perform(post("/homes/1/readings").param("timestamp", "2025-01-01T19:30").param("kw", "1.25"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/homes/1/readings"))
                .andExpect(flash().attribute("message", "Saved 1.25 kW at 2025-01-01T19:30."));

        mvc.perform(get("/homes/1/readings"))
                .andExpect(content().string(containsString("1 reading stored, from 1 Jan 2025, 19:30")))
                .andExpect(content().string(containsString("Wed 1 Jan 2025, 19:30")))
                .andExpect(content().string(containsString("1.250")));
    }

    @Test
    void negativePowerShowsTheErrorOnThePage() throws Exception {
        mvc.perform(post("/homes/1/readings").param("timestamp", "2025-01-01T19:30").param("kw", "-2"))
                .andExpect(status().isOk())
                .andExpect(view().name("readings"))
                .andExpect(content().string(containsString("Power can&#39;t be negative.")));
    }

    @Test
    void filterHidesReadingsOutsideTheRange() throws Exception {
        mvc.perform(post("/homes/1/readings").param("timestamp", "2025-01-01T10:00").param("kw", "1"));
        mvc.perform(post("/homes/1/readings").param("timestamp", "2025-03-01T10:00").param("kw", "2"));

        mvc.perform(get("/homes/1/readings").param("from", "2025-02-01"))
                .andExpect(content().string(containsString("Sat 1 Mar 2025")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Wed 1 Jan 2025"))));
        mvc.perform(get("/homes/1/readings").param("from", "2026-01-01"))
                .andExpect(content().string(containsString("No readings in that range.")));
    }

    @Test
    void reversedRangeShowsAMessageNotAnErrorPage() throws Exception {
        mvc.perform(get("/homes/1/readings").param("from", "2025-03-01").param("to", "2025-01-01"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("is after")))
                .andExpect(content().string(containsString("Showing all readings instead.")));
    }

    @Test
    void unknownHomeGoesBackToTheList() throws Exception {
        mvc.perform(get("/homes/42/readings"))
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute("error", "That home doesn't exist any more."));
    }
}
