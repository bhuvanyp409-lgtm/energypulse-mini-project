package com.bhuvan.energypulse.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import com.bhuvan.energypulse.model.Home;

public interface HomeRepository extends Repository<Home, Long> {

    Home save(Home home);

    Optional<Home> findById(long id);

    List<Home> findAllByOrderById();

    /** Returns how many homes were deleted. The database deletes their readings too. */
    @Modifying
    @Query("delete from Home h where h.id = :id")
    int removeById(long id);
}
