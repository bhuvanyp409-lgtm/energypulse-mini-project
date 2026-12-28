package com.bhuvan.energypulse.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import com.bhuvan.energypulse.config.TestDatabase;
import com.bhuvan.energypulse.model.Home;

@SpringBootTest
@Import(TestDatabase.class)
@Transactional
class HomeRepositoryTest {

    private static final Instant NOW = Instant.parse("2027-02-20T10:00:00.123456Z");

    @Autowired
    private HomeRepository homes;

    @Test
    void savedHomesGetAnIdAndAreListedInOrder() {
        Home flat = homes.save(new Home("Flat", "Bengaluru", NOW));
        Home house = homes.save(new Home("House", null, NOW));

        assertThat(flat.getId()).isLessThan(house.getId());
        assertThat(homes.findAllByOrderById()).containsSubsequence(flat, house);
    }

    @Test
    void removingAHomeSaysIfItWasThere() {
        long id = homes.save(new Home("Flat", null, NOW)).getId();

        assertThat(homes.removeById(id)).isEqualTo(1);
        assertThat(homes.removeById(id)).isZero();
    }

    @Test
    void unsavedHomesAreOnlyEqualToThemselves() {
        Home flat = new Home("Flat", null, NOW);

        assertThat(flat).isEqualTo(flat).isNotEqualTo(new Home("Flat", null, NOW));
    }
}
