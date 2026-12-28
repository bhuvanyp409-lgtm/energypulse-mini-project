package com.bhuvan.energypulse.service;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bhuvan.energypulse.dto.HomeRequest;
import com.bhuvan.energypulse.dto.HomeResponse;
import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.model.Home;
import com.bhuvan.energypulse.repository.HomeRepository;
import com.bhuvan.energypulse.repository.ReadingRepository;

@Service
public class HomeService {

    private static final Logger log = LoggerFactory.getLogger(HomeService.class);

    private final HomeRepository repository;
    private final ReadingRepository readings;
    private final Clock clock;

    public HomeService(HomeRepository repository, ReadingRepository readings, Clock clock) {
        this.repository = repository;
        this.readings = readings;
        this.clock = clock;
    }

    public HomeResponse create(HomeRequest request) {
        // PostgreSQL keeps microseconds.
        Home home = repository.save(new Home(request.name().trim(), clean(request.city()),
                clock.instant().truncatedTo(ChronoUnit.MICROS)));
        log.info("Added home {}", home.getId());
        return HomeResponse.from(home);
    }

    public List<HomeResponse> list() {
        return repository.findAllByOrderById().stream().map(HomeResponse::from).toList();
    }

    public HomeResponse get(long id) {
        return HomeResponse.from(find(id));
    }

    /** Hibernate saves the changed home when the transaction ends. */
    @Transactional
    public HomeResponse update(long id, HomeRequest request) {
        Home home = find(id);
        home.rename(request.name().trim(), clean(request.city()));
        return HomeResponse.from(home);
    }

    @Transactional
    public void delete(long id) {
        if (repository.removeById(id) == 0) {
            throw new HomeNotFoundException(id);
        }
        readings.deleteAllForHome(id);
        log.info("Deleted home {} and its readings", id);
    }

    private Home find(long id) {
        return repository.findById(id).orElseThrow(() -> new HomeNotFoundException(id));
    }

    private static String clean(String city) {
        return city == null || city.isBlank() ? null : city.trim();
    }
}
