package com.bhuvan.energypulse.controller;

import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import com.bhuvan.energypulse.config.TestDatabase;
import com.bhuvan.energypulse.model.Home;
import com.bhuvan.energypulse.model.MeterReading;
import com.bhuvan.energypulse.repository.HomeRepository;
import com.bhuvan.energypulse.repository.ReadingRepository;

@SpringBootTest
@Import(TestDatabase.class)
@AutoConfigureMockMvc
@DirtiesContext
class ForecastControllerTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private HomeRepository homes;
    @Autowired
    private ReadingRepository readings;

    private long flat;

    @BeforeEach
    void aHomeThatUsesMoreInTheEvening() {
        flat = homes.save(new Home("Flat", null, Instant.EPOCH)).getId();
        LocalDateTime start = LocalDateTime.parse("2025-01-01T00:00");
        readings.saveAll(flat, IntStream.range(0, 1000)
                .mapToObj(i -> new MeterReading(start.plusHours(i), i % 24 < 18 ? 0.5 : 2)).toList());
    }

    @Test
    void forecastsADateAfterTheReadings() throws Exception {
        mvc.perform(post("/api/homes/{id}/model", flat)).andExpect(status().isOk());

        mvc.perform(get("/api/homes/{id}/forecast?date=2027-05-14&hour=19", flat))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value("2027-05-14"))
                .andExpect(jsonPath("$.hour").value(19))
                .andExpect(jsonPath("$.kw", closeTo(2, 0.05)))
                .andExpect(jsonPath("$.dailyKwh", closeTo(21, 0.5)))
                .andExpect(jsonPath("$.mae").isNumber());
        mvc.perform(get("/api/homes/{id}/forecast?date=2027-05-14&hour=3", flat))
                .andExpect(jsonPath("$.kw", closeTo(0.5, 0.05)));
    }

    @Test
    void anUntrainedHomeIs409() throws Exception {
        mvc.perform(get("/api/homes/{id}/forecast?date=2027-05-14&hour=19", flat))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Train this home's model first")));
    }

    @Test
    void unknownHomeIs404() throws Exception {
        mvc.perform(get("/api/homes/9999/forecast?date=2027-05-14&hour=19")).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @CsvSource(textBlock = """
            date=2027-05-14,           Add 'hour' to the address.
            hour=19,                   Add 'date' to the address.
            date=14-05-2027&hour=19,   '14-05-2027' isn't a valid date.
            date=2027-05-14&hour=7pm,  '7pm' isn't a valid hour.
            """, quoteCharacter = '"')
    void missingOrUnreadableValuesAre400(String query, String message) throws Exception {
        mvc.perform(get("/api/homes/" + flat + "/forecast?" + query))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(message));
    }

    @ParameterizedTest
    @CsvSource({"-1", "24"})
    void anHourThatDoesNotExistIs400(int hour) throws Exception {
        mvc.perform(get("/api/homes/{id}/forecast?date=2027-05-14&hour={hour}", flat, hour))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.hour").value("Use an hour from 0 to 23."));
    }
}
