package com.bhuvan.energypulse.repository;

import java.util.List;
import java.util.Optional;

import com.bhuvan.energypulse.model.Home;

/**
 * Where homes are stored. The service depends on this interface, not on a
 * concrete class, so on the database day we can swap the in-memory version for
 * a JPA one without touching the service or controller.
 */
public interface HomeRepository {

    Home save(String name, String city);

    Optional<Home> findById(long id);

    List<Home> findAll();

    boolean deleteById(long id);
}
