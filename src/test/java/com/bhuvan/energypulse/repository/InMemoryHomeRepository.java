package com.bhuvan.energypulse.repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.test.util.ReflectionTestUtils;

import com.bhuvan.energypulse.model.Home;

/** Lets the service tests run without a database. */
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
    public List<Home> findAllByOrderById() {
        return List.copyOf(homes.values());
    }

    @Override
    public int removeById(long id) {
        return homes.remove(id) == null ? 0 : 1;
    }
}
