package com.bhuvan.energypulse.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.exception.NotEnoughReadingsException;
import com.bhuvan.energypulse.model.Home;
import com.bhuvan.energypulse.model.MeterReading;
import com.bhuvan.energypulse.repository.InMemoryHomeRepository;
import com.bhuvan.energypulse.repository.InMemoryReadingRepository;
import com.bhuvan.energypulse.repository.ModelScoreRepository;

class ModelServiceTest {

    private final InMemoryHomeRepository homes = new InMemoryHomeRepository();
    private final InMemoryReadingRepository readings = new InMemoryReadingRepository();
    private final ModelScoreRepository scores = mock(ModelScoreRepository.class);
    private final ModelService service = new ModelService(new ReadingService(homes, readings), readings,
            new ModelTrainer(Clock.systemUTC()), scores);
    private final long flat = homes.save(new Home("Flat", null, Instant.EPOCH)).getId();

    private static List<MeterReading> hourly(int count) {
        LocalDateTime start = LocalDateTime.parse("2025-01-01T00:00");
        return IntStream.range(0, count).mapToObj(i -> new MeterReading(start.plusHours(i), i % 24)).toList();
    }

    @Test
    void trainsWithJustEnoughReadings() {
        // The first reading has none before it, so it can't be used.
        readings.saveAll(flat, hourly(ModelService.MIN_ROWS + 1));

        service.train(flat);

        verify(scores, times(2)).save(eq(flat), any());
    }

    @Test
    void refusesWithOneReadingTooFew() {
        readings.saveAll(flat, hourly(ModelService.MIN_ROWS));

        assertThatThrownBy(() -> service.train(flat)).isInstanceOf(NotEnoughReadingsException.class)
                .hasMessageContaining("at least 200").hasMessageContaining("has 199");
        verifyNoInteractions(scores);
    }

    @Test
    void aHomeDeletedDuringTrainingIsNotFound() {
        readings.saveAll(flat, hourly(300));
        doAnswer(call -> {
            homes.removeById(flat);
            throw new DataIntegrityViolationException("no home");
        }).when(scores).save(eq(flat), any());

        assertThatThrownBy(() -> service.train(flat)).isInstanceOf(HomeNotFoundException.class);
    }
}
