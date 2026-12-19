package com.bhuvan.energypulse.model;

import java.time.Instant;
import java.util.Objects;

/**
 * A household whose meter readings we analyse.
 *
 * Fields are private and changed only through methods (encapsulation).
 * equals() and hashCode() use the id alone, so two Home objects with the same
 * id are treated as the same home in a HashMap or HashSet.
 */
public class Home {

    private final long id;
    private String name;
    private String city;
    private final Instant createdAt;

    public Home(long id, String name, String city, Instant createdAt) {
        this.id = id;
        this.name = name;
        this.city = city;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCity() {
        return city;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void rename(String name, String city) {
        this.name = name;
        this.city = city;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Home home)) {
            return false;
        }
        return id == home.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
