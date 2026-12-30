package com.bhuvan.energypulse.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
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
        assertThat(homes.search("", Pageable.unpaged(Sort.by("id")))).containsSubsequence(flat, house);
    }

    @Test
    void searchLooksInNameAndCityAndIgnoresCase() {
        Home flat = homes.save(new Home("Lake flat", "Mysuru", NOW));
        Home house = homes.save(new Home("House", "LAKEtown", NOW));
        homes.save(new Home("Shop", null, NOW));

        assertThat(homes.search("lake", Pageable.unpaged(Sort.by("id")))).containsExactly(flat, house);
    }

    @Test
    void percentAndUnderscoreAreOrdinaryCharactersInASearch() {
        Home sale = homes.save(new Home("50% flat", null, NOW));
        homes.save(new Home("Flat 50", null, NOW));

        assertThat(homes.search("50%", Pageable.unpaged())).containsExactly(sale);
        assertThat(homes.search("t_5", Pageable.unpaged())).isEmpty();
    }

    @Test
    void aPageKnowsTheTotal() {
        for (String name : new String[] {"Block A", "Block B", "Block C"}) {
            homes.save(new Home(name, null, NOW));
        }

        Page<Home> page = homes.search("block", PageRequest.of(1, 2, Sort.by("name").descending()));

        assertThat(page).extracting(Home::getName).containsExactly("Block A");
        assertThat(page.getTotalElements()).isEqualTo(3);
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
