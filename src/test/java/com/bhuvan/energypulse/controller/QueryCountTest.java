package com.bhuvan.energypulse.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import com.bhuvan.energypulse.config.TestDatabase;
import com.bhuvan.energypulse.model.Home;
import com.bhuvan.energypulse.model.MeterReading;
import com.bhuvan.energypulse.repository.HomeRepository;
import com.bhuvan.energypulse.repository.ReadingRepository;

/** Lists must not run an extra query for every row (N+1 queries). */
@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@Import(TestDatabase.class)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class QueryCountTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private HomeRepository homes;
    @Autowired
    private ReadingRepository readings;
    @Autowired
    private TransactionTemplate transaction;
    @Autowired
    private SessionFactory sessions;

    private Statistics statistics;

    @BeforeEach
    void fiveHomesWithReadings() {
        LocalDateTime start = LocalDateTime.parse("2025-01-01T00:00");
        for (int i = 0; i < 5; i++) {
            long id = homes.save(new Home("Flat", null, Instant.EPOCH)).getId();
            readings.saveAll(id, List.of(new MeterReading(start, 1), new MeterReading(start.plusHours(1), 2)));
        }
        statistics = sessions.getStatistics();
        statistics.clear();
    }

    @Test
    void listingHomesTakesOneQuery() throws Exception {
        mvc.perform(get("/api/homes")).andExpect(jsonPath("$.length()").value(5));

        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void listingReadingsTakesOneQueryAfterFindingTheHome() throws Exception {
        mvc.perform(get("/api/homes/1/readings")).andExpect(jsonPath("$.length()").value(2));

        assertThat(statistics.getPrepareStatementCount()).isEqualTo(2);
    }

    /** Shows that the count would catch the problem. */
    @Test
    void goingThroughEachHomesReadingsTakesAQueryPerHome() {
        transaction.executeWithoutResult(status ->
                homes.search("", Pageable.unpaged()).forEach(home -> assertThat(home.getReadings()).hasSize(2)));

        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1 + 5);
    }
}
