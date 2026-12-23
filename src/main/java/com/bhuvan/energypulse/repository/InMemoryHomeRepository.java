package com.bhuvan.energypulse.repository;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Repository;

import com.bhuvan.energypulse.model.Home;

/**
 * Keeps homes in memory, so they are lost on restart.
 *
 * ConcurrentHashMap and AtomicLong because Tomcat serves requests on many
 * threads at once: two people adding a home at the same moment must still get
 * different ids.
 */
@Repository
public class InMemoryHomeRepository implements HomeRepository {

    private final Map<Long, Home> homes = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);
    private final Clock clock;

    public InMemoryHomeRepository(Clock clock) {
        this.clock = clock;
    }

    @Override
    public Home save(String name, String city) {
        long id = nextId.getAndIncrement();
        Home home = new Home(id, name, city, Instant.now(clock));
        homes.put(id, home);
        return home;
    }

    @Override
    public Optional<Home> findById(long id) {
        return Optional.ofNullable(homes.get(id));
    }

    @Override
    public List<Home> findAll() {
        return homes.values().stream()
                .sorted(Comparator.comparingLong(Home::getId))
                .toList();
    }

    @Override
    public boolean deleteById(long id) {
        return homes.remove(id) != null;
    }
}
