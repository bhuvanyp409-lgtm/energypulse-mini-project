package com.bhuvan.energypulse.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import com.bhuvan.energypulse.dto.HomeRequest;
import com.bhuvan.energypulse.dto.ReadingRequest;
import com.bhuvan.energypulse.dto.ReadingResponse;
import com.bhuvan.energypulse.dto.ReadingSummary;
import com.bhuvan.energypulse.dto.ReadingsAddedResponse;
import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.exception.InvalidDateRangeException;
import com.bhuvan.energypulse.model.Home;
import com.bhuvan.energypulse.repository.HomeRepository;
import com.bhuvan.energypulse.repository.InMemoryHomeRepository;
import com.bhuvan.energypulse.repository.InMemoryReadingRepository;
import com.bhuvan.energypulse.repository.ReadingRepository;

class ReadingServiceTest {

    private HomeService homes;
    private ReadingService service;
    private long flat;
    private long parents;

    @BeforeEach
    void setUp() {
        InMemoryHomeRepository homeRepo = new InMemoryHomeRepository();
        InMemoryReadingRepository readingRepo = new InMemoryReadingRepository();
        homes = new HomeService(homeRepo, Clock.systemUTC());
        service = new ReadingService(homeRepo, readingRepo);
        flat = homes.create(new HomeRequest("Flat", null)).id();
        parents = homes.create(new HomeRequest("Parents", null)).id();
    }

    private static ReadingRequest at(String time, double kw) {
        return new ReadingRequest(LocalDateTime.parse(time), kw);
    }

    @Test
    void readingsComeBackOldestFirst() {
        service.add(flat, List.of(at("2025-01-02T10:00", 2.0), at("2025-01-01T10:00", 1.0)));

        assertThat(service.list(flat, null, null))
                .extracting(ReadingResponse::kw).containsExactly(1.0, 2.0);
    }

    @Test
    void oneHomesReadingsAreNotVisibleFromAnother() {
        service.add(flat, List.of(at("2025-01-01T10:00", 1.0)));

        assertThat(service.list(parents, null, null)).isEmpty();
        assertThat(service.list(flat, null, null)).hasSize(1);
    }

    @Test
    void sameTimeTwiceReplacesTheOldValue() {
        service.add(flat, List.of(at("2025-01-01T10:00", 1.0)));
        ReadingsAddedResponse result = service.add(flat,
                List.of(at("2025-01-01T10:00", 3.0), at("2025-01-01T10:15", 4.0)));

        assertThat(result.added()).isEqualTo(1);
        assertThat(result.replaced()).isEqualTo(1);
        assertThat(result.total()).isEqualTo(2);
        assertThat(service.list(flat, null, null).get(0).kw()).isEqualTo(3.0);
    }

    @Test
    void dateRangeIncludesWholeDaysAtBothEnds() {
        service.add(flat, List.of(
                at("2024-12-31T23:45", 1.0),
                at("2025-01-01T00:00", 2.0),
                at("2025-01-02T23:59", 3.0),
                at("2025-01-03T00:00", 4.0)));

        List<ReadingResponse> found = service.list(flat, LocalDate.parse("2025-01-01"), LocalDate.parse("2025-01-02"));

        assertThat(found).extracting(ReadingResponse::kw).containsExactly(2.0, 3.0);
    }

    @Test
    void onlyFromOrOnlyToIsOpenEnded() {
        service.add(flat, List.of(at("2025-01-01T10:00", 1.0), at("2025-02-01T10:00", 2.0)));

        assertThat(service.list(flat, LocalDate.parse("2025-01-15"), null)).extracting(ReadingResponse::kw).containsExactly(2.0);
        assertThat(service.list(flat, null, LocalDate.parse("2025-01-15"))).extracting(ReadingResponse::kw).containsExactly(1.0);
    }

    @Test
    void rangeWithNoReadingsIsEmptyNotAnError() {
        service.add(flat, List.of(at("2025-01-01T10:00", 1.0)));

        assertThat(service.list(flat, LocalDate.parse("2026-01-01"), LocalDate.parse("2026-01-31"))).isEmpty();
    }

    @Test
    void reversedRangeIsRejected() {
        assertThatThrownBy(() -> service.list(flat, LocalDate.parse("2025-03-01"), LocalDate.parse("2025-01-01")))
                .isInstanceOf(InvalidDateRangeException.class)
                .hasMessageContaining("is after");
    }

    @Test
    void unknownHomeIsNotFoundAndNothingIsStored() {
        assertThatThrownBy(() -> service.add(99, List.of(at("2025-01-01T10:00", 1.0))))
                .isInstanceOf(HomeNotFoundException.class);
        assertThatThrownBy(() -> service.list(99, null, null)).isInstanceOf(HomeNotFoundException.class);
    }

    @Test
    void deletingAHomeDeletesItsReadings() {
        service.add(flat, List.of(at("2025-01-01T10:00", 1.0)));

        homes.delete(flat);

        assertThatThrownBy(() -> service.list(flat, null, null)).isInstanceOf(HomeNotFoundException.class);
    }

    @Test
    void summaryGivesTheSpanAndLimitsRows() {
        List<ReadingRequest> many = new java.util.ArrayList<>();
        LocalDateTime t = LocalDateTime.parse("2025-01-01T00:00");
        for (int i = 0; i < ReadingService.PAGE_ROWS + 50; i++) {
            many.add(new ReadingRequest(t.plusMinutes(15L * i), 0.5));
        }
        service.add(flat, many);

        ReadingSummary summary = service.summary(flat, null, null);

        assertThat(summary.shown()).hasSize(ReadingService.PAGE_ROWS);
        assertThat(summary.matched()).isEqualTo(ReadingService.PAGE_ROWS + 50);
        assertThat(summary.first()).isEqualTo(t);
        assertThat(summary.last()).isEqualTo(t.plusMinutes(15L * (ReadingService.PAGE_ROWS + 49)));
        assertThat(service.summary(parents, null, null).first()).isNull();
    }

    @Test
    void aHomeDeletedWhileSavingIsNotFound() {
        HomeRepository homeRepo = mock(HomeRepository.class);
        ReadingRepository readingRepo = mock(ReadingRepository.class);
        when(homeRepo.findById(1)).thenReturn(Optional.of(new Home("Flat", null, Instant.EPOCH)), Optional.empty());
        when(readingRepo.saveAll(anyLong(), anyList())).thenThrow(new DataIntegrityViolationException("no home"));

        assertThatThrownBy(() -> new ReadingService(homeRepo, readingRepo)
                .add(1, List.of(at("2025-01-01T10:00", 1.0))))
                .isInstanceOf(HomeNotFoundException.class);
    }
}
