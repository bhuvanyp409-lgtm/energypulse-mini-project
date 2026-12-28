package com.bhuvan.energypulse.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/** A household. Two saved homes are equal if they have the same id. */
@Entity
@Table(name = "homes")
public class Home {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String city;
    private Instant createdAt;

    @OneToMany(mappedBy = "home")
    @OrderBy("id.timestamp")
    private List<Reading> readings = new ArrayList<>();

    protected Home() {
    }

    public Home(String name, String city, Instant createdAt) {
        this.name = name;
        this.city = city;
        this.createdAt = createdAt;
    }

    /** Null until the home is saved. */
    public Long getId() {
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

    /** Loads every reading. For many readings, use ReadingRepository. */
    public List<Reading> getReadings() {
        return readings;
    }

    public void rename(String name, String city) {
        this.name = name;
        this.city = city;
    }

    // Uses getId() because Hibernate may pass a proxy whose fields are empty.
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        return other instanceof Home home && getId() != null && getId().equals(home.getId());
    }

    // The same before and after saving, when the id changes.
    @Override
    public int hashCode() {
        return Home.class.hashCode();
    }
}
