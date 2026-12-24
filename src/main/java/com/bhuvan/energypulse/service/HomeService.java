package com.bhuvan.energypulse.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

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

    public HomeService(HomeRepository repository, ReadingRepository readings) {
        this.repository = repository;
        this.readings = readings;
    }

    public HomeResponse create(HomeRequest request) {
        Home home = repository.save(request.name().trim(), clean(request.city()));
        log.info("Added home {}", home.getId());
        return HomeResponse.from(home);
    }

    public List<HomeResponse> list() {
        return repository.findAll().stream().map(HomeResponse::from).toList();
    }

    public HomeResponse get(long id) {
        return HomeResponse.from(find(id));
    }

    public HomeResponse update(long id, HomeRequest request) {
        Home home = find(id);
        home.rename(request.name().trim(), clean(request.city()));
        return HomeResponse.from(home);
    }

    public void delete(long id) {
        if (!repository.deleteById(id)) {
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
