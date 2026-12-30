package com.bhuvan.energypulse.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.data.domain.Pageable;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import com.bhuvan.energypulse.EnergyPulseApplication;
import com.bhuvan.energypulse.dto.HomeRequest;
import com.bhuvan.energypulse.dto.HomeResponse;
import com.bhuvan.energypulse.dto.ReadingRequest;
import com.bhuvan.energypulse.dto.ReadingResponse;
import com.bhuvan.energypulse.service.HomeService;
import com.bhuvan.energypulse.service.ReadingService;

class RestartTest {

    private static ConfigurableApplicationContext start(String url) {
        return new SpringApplicationBuilder(EnergyPulseApplication.class)
                .web(WebApplicationType.NONE)
                .run("--spring.datasource.url=" + url);
    }

    @Test
    void homesAndReadingsAreStillThereAfterARestart() throws Exception {
        String url = TestDatabase.newDatabase();
        LocalDateTime time = LocalDateTime.parse("2025-01-01T19:30");
        HomeResponse saved;
        try (ConfigurableApplicationContext app = start(url)) {
            HomeService homes = app.getBean(HomeService.class);
            long id = homes.create(new HomeRequest("Old name", null)).id();
            app.getBean(ReadingService.class).add(id, List.of(new ReadingRequest(time, 1.25)));
            saved = homes.update(id, new HomeRequest("Flat", "Bengaluru"));
        }

        try (ConfigurableApplicationContext app = start(url)) {
            assertThat(app.getBean(HomeService.class).list(null, Pageable.unpaged())).containsExactly(saved);
            assertThat(app.getBean(ReadingService.class).list(saved.id(), null, null, Pageable.unpaged()).getContent())
                    .containsExactly(new ReadingResponse(time, 1.25));
        }
    }

    @Test
    void keepsHomesFromADatabaseMadeBeforeFlyway() throws Exception {
        String url = TestDatabase.newDatabase();
        JdbcTemplate jdbc = new JdbcTemplate(new DriverManagerDataSource(url));
        jdbc.execute(new ClassPathResource("db/migration/V1__create_homes_and_readings.sql")
                .getContentAsString(StandardCharsets.UTF_8));
        jdbc.update("INSERT INTO homes (name) VALUES ('Flat')");

        try (ConfigurableApplicationContext app = start(url)) {
            assertThat(app.getBean(HomeService.class).list(null, Pageable.unpaged())).extracting(HomeResponse::name).containsExactly("Flat");
        }
        assertThat(jdbc.queryForList("SELECT version FROM flyway_schema_history WHERE success", String.class))
                .contains("1");
    }
}
