package com.bhuvan.energypulse.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.bhuvan.energypulse.exception.InvalidPageRequestException;

class PagingTest {

    private static final Map<String, String> SORTABLE = Map.of("timestamp", "id.timestamp", "kw", "kw");

    private static Pageable resolve(Pageable requested) {
        return Paging.resolve(requested, SORTABLE, "id.timestamp");
    }

    @Test
    void tiesAreOrderedByTheUniqueProperty() {
        assertThat(resolve(PageRequest.of(2, 10, Sort.by("kw").descending())))
                .isEqualTo(PageRequest.of(2, 10, Sort.by("kw").descending().and(Sort.by("id.timestamp"))));
        assertThat(resolve(PageRequest.of(0, 10)).getSort()).isEqualTo(Sort.by("id.timestamp"));
    }

    @Test
    void theUniquePropertyIsNotAddedTwice() {
        assertThat(resolve(PageRequest.of(0, 10, Sort.by("timestamp").descending())).getSort())
                .isEqualTo(Sort.by("id.timestamp").descending());
    }

    @Test
    void unknownNamesAreRejected() {
        assertThatThrownBy(() -> resolve(PageRequest.of(0, 10, Sort.by("home.name"))))
                .isInstanceOf(InvalidPageRequestException.class)
                .hasMessage("Can't sort by 'home.name'. Use one of: kw, timestamp.");
    }

    @Test
    void aPageTooFarForTheDatabaseIsRejected() {
        assertThatThrownBy(() -> resolve(PageRequest.of(Integer.MAX_VALUE, 10)))
                .isInstanceOf(InvalidPageRequestException.class);
    }
}
