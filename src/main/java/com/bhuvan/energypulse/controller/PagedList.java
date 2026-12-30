package com.bhuvan.energypulse.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;

final class PagedList {

    private PagedList() {
    }

    /** The page as a plain JSON list, with the number of matches in the X-Total-Count header. */
    static <T> ResponseEntity<List<T>> of(Page<T> page) {
        return ResponseEntity.ok()
                .header("X-Total-Count", String.valueOf(page.getTotalElements()))
                .body(page.getContent());
    }
}
