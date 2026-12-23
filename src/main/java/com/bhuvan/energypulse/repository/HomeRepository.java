package com.bhuvan.energypulse.repository;

import java.util.List;
import java.util.Optional;

import com.bhuvan.energypulse.model.Home;

public interface HomeRepository {

    Home save(String name, String city);

    Optional<Home> findById(long id);

    List<Home> findAll();

    boolean deleteById(long id);
}
