package com.bhuvan.energypulse.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.bhuvan.energypulse.dto.HomeRequest;
import com.bhuvan.energypulse.dto.HomeResponse;
import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.model.Home;
import com.bhuvan.energypulse.repository.HomeRepository;
import com.bhuvan.energypulse.repository.ReadingRepository;

/**
 * Business rules for homes. The controller only handles HTTP; the repository
 * only stores data; decisions live here.
 *
 * The repository arrives through the constructor (constructor injection):
 * Spring creates the InMemoryHomeRepository bean and passes it in. This makes
 * the service easy to test with a fake repository.
 *
 * It also gets the ReadingRepository so that deleting a home deletes its
 * readings too; otherwise they would stay in memory with no home to own them.
 */
@Service
public class HomeService {

    private final HomeRepository repository;
    private final ReadingRepository readings;

    public HomeService(HomeRepository repository, ReadingRepository readings) {
        this.repository = repository;
        this.readings = readings;
    }

    public HomeResponse create(HomeRequest request) {
        Home home = repository.save(request.name().trim(), clean(request.city()));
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
    }

    private Home find(long id) {
        return repository.findById(id).orElseThrow(() -> new HomeNotFoundException(id));
    }

    private static String clean(String city) {
        return city == null || city.isBlank() ? null : city.trim();
    }
}
