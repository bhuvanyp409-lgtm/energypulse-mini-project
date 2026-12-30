package com.bhuvan.energypulse.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import com.bhuvan.energypulse.config.TestDatabase;

@SpringBootTest
@Import(TestDatabase.class)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class HomePageControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void emptyPageInvitesYouToAddAHome() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("homes"))
                .andExpect(content().string(containsString("No homes yet")));
    }

    @Test
    void addingAHomeRedirectsAndShowsIt() throws Exception {
        mvc.perform(post("/homes").param("name", "My flat").param("city", "Bengaluru"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute("message", "Added My flat."));

        mvc.perform(get("/"))
                .andExpect(content().string(containsString("My flat")))
                .andExpect(content().string(containsString("Bengaluru")))
                .andExpect(content().string(not(containsString("No homes yet"))));
    }

    @Test
    void searchShowsOnlyMatchingHomes() throws Exception {
        mvc.perform(post("/homes").param("name", "My flat").param("city", "Bengaluru"));
        mvc.perform(post("/homes").param("name", "Shop"));

        mvc.perform(get("/").param("search", "bengal"))
                .andExpect(content().string(containsString("My flat")))
                .andExpect(content().string(not(containsString("Shop"))));
        mvc.perform(get("/").param("search", "castle"))
                .andExpect(content().string(containsString("No homes match")));
    }

    @Test
    void moreThanTwentyHomesAreSplitIntoPages() throws Exception {
        for (int i = 1; i <= 21; i++) {
            mvc.perform(post("/homes").param("name", "Flat number " + i));
        }

        mvc.perform(get("/").param("search", "flat"))
                .andExpect(content().string(containsString("Page 1 of 2")))
                .andExpect(content().string(containsString("href=\"/?search=flat&amp;page=1\"")))
                .andExpect(content().string(not(containsString("Flat number 21"))));
        mvc.perform(get("/").param("page", "1"))
                .andExpect(content().string(containsString("Flat number 21")))
                .andExpect(content().string(containsString("Previous")));
        mvc.perform(get("/").param("page", "2147483647")).andExpect(redirectedUrl("/"));
    }

    @Test
    void blankNameShowsTheErrorOnThePage() throws Exception {
        mvc.perform(post("/homes").param("name", "  "))
                .andExpect(status().isOk())
                .andExpect(view().name("homes"))
                .andExpect(content().string(containsString("Enter a name for this home.")));
    }

    @Test
    void deleteRemovesTheHome() throws Exception {
        mvc.perform(post("/homes").param("name", "Old flat"));

        mvc.perform(post("/homes/1/delete"))
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute("message", "Deleted Old flat."));
        mvc.perform(post("/homes/1/delete"))
                .andExpect(flash().attribute("error", "That home was already deleted."));
    }
}
