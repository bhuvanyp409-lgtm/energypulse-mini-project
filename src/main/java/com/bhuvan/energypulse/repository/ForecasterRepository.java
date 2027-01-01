package com.bhuvan.energypulse.repository;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.util.SerializationUtils;

import com.bhuvan.energypulse.model.Forecaster;

@Repository
public class ForecasterRepository {

    private static final Logger log = LoggerFactory.getLogger(ForecasterRepository.class);

    private final JdbcClient jdbc;

    public ForecasterRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Replaces the home's earlier model. */
    public void save(long homeId, Forecaster forecaster) {
        jdbc.sql("""
                INSERT INTO forecasters (home_id, model) VALUES (:homeId, :model)
                ON CONFLICT (home_id) DO UPDATE SET model = EXCLUDED.model""")
                .param("homeId", homeId)
                .param("model", SerializationUtils.serialize(forecaster))
                .update();
    }

    /** Also empty if the saved model can't be read, which can happen after a Smile upgrade. Training again fixes it. */
    public Optional<Forecaster> findByHome(long homeId) {
        return jdbc.sql("SELECT model FROM forecasters WHERE home_id = :homeId")
                .param("homeId", homeId)
                .query((row, number) -> row.getBytes("model"))
                .optional()
                .flatMap(bytes -> read(homeId, bytes));
    }

    private static Optional<Forecaster> read(long homeId, byte[] bytes) {
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
            return Optional.of((Forecaster) in.readObject());
        } catch (IOException | ClassNotFoundException e) {
            log.warn("Can't read the saved model of home {}", homeId, e);
            return Optional.empty();
        }
    }
}
