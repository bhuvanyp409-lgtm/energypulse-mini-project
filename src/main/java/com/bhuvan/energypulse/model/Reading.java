package com.bhuvan.energypulse.model;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

/** A row in the readings table. The rest of the app uses MeterReading. */
@Entity
@Table(name = "readings")
public class Reading {

    @EmbeddedId
    private ReadingId id;

    @MapsId("homeId")
    @ManyToOne(fetch = FetchType.LAZY)
    private Home home;

    private double kw;

    protected Reading() {
    }

    public ReadingId getId() {
        return id;
    }

    public Home getHome() {
        return home;
    }

    public double getKw() {
        return kw;
    }
}
