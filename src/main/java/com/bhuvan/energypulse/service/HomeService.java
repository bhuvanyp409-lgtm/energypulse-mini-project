package com.bhuvan.energypulse.service;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bhuvan.energypulse.dto.HomeRequest;
import com.bhuvan.energypulse.dto.HomeResponse;
import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.model.Home;
import com.bhuvan.energypulse.repository.HomeRepository;

@Service
public class HomeService {

    private static final Logger log = LoggerFactory.getLogger(HomeService.class);

    private static final Map<String, String> SORTABLE =
            Map.of("id", "id", "name", "name", "city", "city", "createdAt", "createdAt");

    private final HomeRepository repository;
    private final Clock clock;

    public HomeService(HomeRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public HomeResponse create(HomeRequest request) {
        // PostgreSQL keeps microseconds.
        Home home = repository.save(new Home(request.name().trim(), clean(request.city()),
                clock.instant().truncatedTo(ChronoUnit.MICROS)));
        log.info("Added home {}", home.getId());
        return HomeResponse.from(home);
    }

    /** search looks in names and cities. Null or blank finds every home. */
    public Page<HomeResponse> list(String search, Pageable pageable) {
        return repository.search(search == null ? "" : search.trim(), Paging.resolve(pageable, SORTABLE, "id"))
                .map(HomeResponse::from);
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
        log.info("Deleted home {} and its readings", id);
    }

    private Home find(long id) {
        return repository.findById(id).orElseThrow(() -> new HomeNotFoundException(id));
    }

    private static String clean(String city) {
        return city == null || city.isBlank() ? null : city.trim();
    }
}
