package com.bhuvan.energypulse.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.annotation.DirtiesContext;

import com.bhuvan.energypulse.config.TestDatabase;
import com.bhuvan.energypulse.model.ForecastModel;
import com.bhuvan.energypulse.model.Home;
import com.bhuvan.energypulse.model.ModelScore;
import com.bhuvan.energypulse.service.HomeService;

@SpringBootTest
@Import(TestDatabase.class)
@DirtiesContext
class ModelScoreRepositoryTest {

    private static final ModelScore SCORE = new ModelScore(ForecastModel.LINEAR_REGRESSION, 800, 200, 0.5, 0.1, 0.2,
            Instant.parse("2025-06-01T10:00:00.123456Z"));

    @Autowired
    private ModelScoreRepository scores;
    @Autowired
    private HomeRepository homes;
    @Autowired
    private HomeService homeService;

    private long flat;
    private long parents;

    @BeforeEach
    void twoHomes() {
        flat = homes.save(new Home("Flat", null, Instant.EPOCH)).getId();
        parents = homes.save(new Home("Parents", null, Instant.EPOCH)).getId();
    }

    @Test
    void eachHomeHasItsOwnScores() {
        scores.save(flat, SCORE);

        assertThat(scores.findByHome(flat)).containsExactly(SCORE);
        assertThat(scores.findByHome(parents)).isEmpty();
    }

    @Test
    void trainingAgainReplacesTheScore() {
        ModelScore newer = new ModelScore(ForecastModel.LINEAR_REGRESSION, 1600, 400, null, 0, 0,
                Instant.parse("2025-06-02T10:00:00Z"));
        scores.save(flat, SCORE);
        scores.save(flat, newer);

        assertThat(scores.findByHome(flat)).containsExactly(newer);
    }

    @Test
    void deletingAHomeDeletesItsScores() {
        scores.save(flat, SCORE);
        scores.save(parents, SCORE);

        homeService.delete(flat);

        assertThat(scores.findByHome(flat)).isEmpty();
        assertThat(scores.findByHome(parents)).hasSize(1);
    }

    @Test
    void aScoreNeedsAHome() {
        assertThatThrownBy(() -> scores.save(-1, SCORE)).isInstanceOf(DataIntegrityViolationException.class);
    }
}
