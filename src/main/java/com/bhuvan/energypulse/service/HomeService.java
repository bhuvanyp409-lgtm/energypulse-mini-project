package com.bhuvan.energypulse.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.bhuvan.energypulse.dto.HomeRequest;
import com.bhuvan.energypulse.dto.HomeResponse;
import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.model.Home;
import com.bhuvan.energypulse.repository.HomeRepository;

/**
 * Business rules for homes. The controller only handles HTTP; the repository
 * only stores data; decisions live here.
 *
 * The repository arrives through the constructor (constructor injection):
 * Spring creates the InMemoryHomeRepository bean and passes it in. This makes
 * the service easy to test with a fake repository.
 */
@Service
public class HomeService {

    private final HomeRepository repository;

    public HomeService(HomeRepository repository) {
        this.repository = repository;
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
    }

    private Home find(long id) {
        return repository.findById(id).orElseThrow(() -> new HomeNotFoundException(id));
    }

    private static String clean(String city) {
        return city == null || city.isBlank() ? null : city.trim();
    }
}
