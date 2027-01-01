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

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import com.bhuvan.energypulse.config.TestDatabase;
import com.bhuvan.energypulse.model.MeterReading;
import com.bhuvan.energypulse.repository.ReadingRepository;

@SpringBootTest
@Import(TestDatabase.class)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class HomeDetailPageControllerTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ReadingRepository readings;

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

    @Test
    void trainingShowsTheScores() throws Exception {
        LocalDateTime start = LocalDateTime.parse("2025-01-01T00:00");
        List<MeterReading> hourly = IntStream.range(0, 300)
                .mapToObj(i -> new MeterReading(start.plusHours(i), i % 24 < 18 ? 0.5 : 2)).toList();
        readings.saveAll(1, hourly);
        assertThat(page()).contains("Train model").doesNotContain("Linear regression");

        mvc.perform(post("/homes/1/model"))
                .andExpect(redirectedUrl("/homes/1"))
                .andExpect(flash().attribute("message", "Model trained."));

        assertThat(page()).contains("Linear regression", "Gradient boosting", "60 readings", "Train again");
    }

    @Test
    void constantReadingsHaveNoR2() throws Exception {
        LocalDateTime start = LocalDateTime.parse("2025-01-01T00:00");
        readings.saveAll(1, IntStream.range(0, 300)
                .mapToObj(i -> new MeterReading(start.plusHours(i), 0)).toList());

        mvc.perform(post("/homes/1/model")).andExpect(flash().attribute("message", "Model trained."));

        assertThat(page()).containsPattern("Linear regression</td>\\s*<td class=\"num\">None</td>");
    }

    @Test
    void tooFewReadingsToTrainShowsAnError() throws Exception {
        addReading("2025-01-01T08:00", "0.5");

        mvc.perform(post("/homes/1/model"))
                .andExpect(redirectedUrl("/homes/1"))
                .andExpect(flash().attribute("error", containsString("at least 200")));

        mvc.perform(get("/homes/1").flashAttr("error", "Too few readings"))
                .andExpect(content().string(containsString("Too few readings")));
    }

    @Test
    void trainingAnUnknownHomeGoesBackToTheList() throws Exception {
        mvc.perform(post("/homes/42/model"))
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute("error", "That home doesn't exist any more."));
    }

    @Test
    void aTrainedHomeShowsForecasts() throws Exception {
        LocalDateTime start = LocalDateTime.parse("2025-01-01T00:00");
        readings.saveAll(1, IntStream.range(0, 300).mapToObj(i -> new MeterReading(start.plusHours(i), 0.5)).toList());
        assertThat(page()).doesNotContain("Show forecast");
        mvc.perform(post("/homes/1/model"));
        assertThat(page()).contains("Show forecast").doesNotContain("Whole day");

        mvc.perform(get("/homes/1?date=2027-05-14&hour=19"))
                .andExpect(content().string(containsString("14 May 2027, 19:00")))
                .andExpect(content().string(containsString("0.5 kW")))
                .andExpect(content().string(containsString("12.0 kWh")))
                .andExpect(content().string(containsString("<option value=\"19\" selected=\"selected\">19:00")));
    }

    @Test
    void anUntrainedHomeAskedForAForecastSaysToTrainFirst() throws Exception {
        mvc.perform(get("/homes/1?date=2027-05-14&hour=19"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Train this home&#39;s model first")));
    }

    @Test
    void anHourThatDoesNotExistIs400() throws Exception {
        mvc.perform(get("/homes/1?date=2027-05-14&hour=24")).andExpect(status().isBadRequest());
    }
}
