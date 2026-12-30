package com.bhuvan.energypulse.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import com.bhuvan.energypulse.model.Home;

public interface HomeRepository extends Repository<Home, Long> {

    Home save(Home home);

    Optional<Home> findById(long id);

    /** Homes with this text in their name or city, ignoring case. "" finds every home. */
    @Query("""
            select h from Home h
            where locate(lower(:text), lower(h.name)) > 0 or locate(lower(:text), lower(h.city)) > 0""")
    Page<Home> search(String text, Pageable pageable);

    /** Returns how many homes were deleted. The database deletes their readings too. */
    @Modifying
    @Query("delete from Home h where h.id = :id")
    int removeById(long id);
}
