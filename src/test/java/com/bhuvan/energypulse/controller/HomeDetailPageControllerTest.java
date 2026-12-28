package com.bhuvan.energypulse.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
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
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import com.bhuvan.energypulse.config.TestDatabase;

@SpringBootTest
@Import(TestDatabase.class)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class HomeDetailPageControllerTest {

    @Autowired
    private MockMvc mvc;

    @BeforeEach
    void aHome() throws Exception {
        mvc.perform(post("/homes").param("name", "My flat"));
    }

    private void addReading(String time, String kw) throws Exception {
        mvc.perform(post("/homes/1/readings").param("timestamp", time).param("kw", kw))
                .andExpect(redirectedUrl("/homes/1/readings"));
    }

    private String page() throws Exception {
        return mvc.perform(get("/homes/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("home"))
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void homesListLinksToTheHomePage() throws Exception {
        mvc.perform(get("/")).andExpect(content().string(containsString("href=\"/homes/1\"")));
    }

    @Test
    void homeWithNoReadingsHasNoChart() throws Exception {
        assertThat(page()).contains("My flat", "No readings yet", "href=\"/homes/1/readings\"")
                .doesNotContain("Daily pattern");
    }

    @Test
    void barsAreScaledToTheBusiestHour() throws Exception {
        addReading("2025-01-01T08:00", "0.5");
        addReading("2025-01-01T19:00", "2");

        String html = page();

        assertThat(html).contains("08:00: 0.5 kW", "19:00: 2.0 kW", "03:00: no readings", "30.0 kWh");
        assertThat(html.split("class=\"bar", -1)).hasSize(3);
        assertThat(html).containsPattern("class=\"bar\"[^>]*height=\"37.5\"");
        assertThat(html).containsPattern("class=\"bar busiest\"[^>]*height=\"150.0\"");
    }

    @Test
    void weekdayOnlyReadingsSaySoForWeekends() throws Exception {
        addReading("2025-01-01T08:00", "0.5");

        assertThat(page()).containsPattern("Weekdays</dt><dd>0.5 kW")
                .containsPattern("Weekends</dt><dd>No readings");
    }

    @Test
    void allZeroReadingsStillDrawTheChart() throws Exception {
        addReading("2025-01-01T08:00", "0");

        assertThat(page()).contains("08:00: 0.0 kW", "height=\"0.0\"").doesNotContain("NaN");
    }

    @Test
    void homeNameIsEscaped() throws Exception {
        mvc.perform(post("/homes").param("name", "<b>Flat</b>"));

        mvc.perform(get("/homes/2")).andExpect(content().string(not(containsString("<b>Flat"))));
    }

    @Test
    void unknownHomeGoesBackToTheList() throws Exception {
        mvc.perform(get("/homes/42"))
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute("error", "That home doesn't exist any more."));
    }
}
