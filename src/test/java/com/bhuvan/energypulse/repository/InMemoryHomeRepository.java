package com.bhuvan.energypulse.repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import com.bhuvan.energypulse.model.Home;

/** Lets the service tests run without a database. Doesn't search, sort or page. */
public class InMemoryHomeRepository implements HomeRepository {

    private final Map<Long, Home> homes = new ConcurrentSkipListMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    @Override
    public Home save(Home home) {
        if (home.getId() == null) {
            ReflectionTestUtils.setField(home, "id", nextId.getAndIncrement());
        }
        homes.put(home.getId(), home);
        return home;
    }

    @Override
    public Optional<Home> findById(long id) {
        return Optional.ofNullable(homes.get(id));
    }

    @Override
    public Page<Home> search(String text, Pageable pageable) {
        return new PageImpl<>(List.copyOf(homes.values()));
    }

    @Override
    public int removeById(long id) {
        return homes.remove(id) == null ? 0 : 1;
    }
}
