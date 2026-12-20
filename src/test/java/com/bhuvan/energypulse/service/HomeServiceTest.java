package com.bhuvan.energypulse.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.bhuvan.energypulse.dto.HomeRequest;
import com.bhuvan.energypulse.dto.HomeResponse;
import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.repository.InMemoryHomeRepository;
import com.bhuvan.energypulse.repository.InMemoryReadingRepository;

/** Plain unit tests: no Spring, just the service and a real in-memory repository. */
class HomeServiceTest {

    private static final Instant NOW = Instant.parse("2027-02-20T10:00:00Z");

    private HomeService service;

    @BeforeEach
    void setUp() {
        Clock fixed = Clock.fixed(NOW, ZoneOffset.UTC);
        service = new HomeService(new InMemoryHomeRepository(fixed), new InMemoryReadingRepository());
    }

    @Test
    void createTrimsInputAndGivesIncreasingIds() {
        HomeResponse first = service.create(new HomeRequest("  My flat ", " Bengaluru "));
        HomeResponse second = service.create(new HomeRequest("Parents' house", null));

        assertThat(first.id()).isEqualTo(1);
        assertThat(first.name()).isEqualTo("My flat");
        assertThat(first.city()).isEqualTo("Bengaluru");
        assertThat(first.createdAt()).isEqualTo(NOW);
        assertThat(second.id()).isEqualTo(2);
        assertThat(second.city()).isNull();
    }

    @Test
    void blankCityIsStoredAsNoCity() {
        HomeResponse home = service.create(new HomeRequest("Flat", "   "));
        assertThat(home.city()).isNull();
    }

    @Test
    void listReturnsHomesInIdOrder() {
        service.create(new HomeRequest("A", null));
        service.create(new HomeRequest("B", null));
        service.create(new HomeRequest("C", null));

        assertThat(service.list()).extracting(HomeResponse::name).containsExactly("A", "B", "C");
    }

    @Test
    void updateChangesNameAndCity() {
        long id = service.create(new HomeRequest("Old", "Mysuru")).id();

        HomeResponse updated = service.update(id, new HomeRequest("New", "Bengaluru"));

        assertThat(updated.name()).isEqualTo("New");
        assertThat(service.get(id).city()).isEqualTo("Bengaluru");
    }

    @Test
    void missingHomeThrowsNotFound() {
        assertThatThrownBy(() -> service.get(99))
                .isInstanceOf(HomeNotFoundException.class)
                .hasMessage("No home with id 99.");
        assertThatThrownBy(() -> service.delete(99)).isInstanceOf(HomeNotFoundException.class);
    }

    @Test
    void deleteRemovesTheHome() {
        long id = service.create(new HomeRequest("Flat", null)).id();

        service.delete(id);

        assertThat(service.list()).isEmpty();
        assertThatThrownBy(() -> service.get(id)).isInstanceOf(HomeNotFoundException.class);
    }
}
