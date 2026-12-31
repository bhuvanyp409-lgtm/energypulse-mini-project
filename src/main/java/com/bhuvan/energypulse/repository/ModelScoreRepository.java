package com.bhuvan.energypulse.repository;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.bhuvan.energypulse.model.ForecastModel;
import com.bhuvan.energypulse.model.ModelScore;

@Repository
public class ModelScoreRepository {

    private final JdbcClient jdbc;

    public ModelScoreRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Replaces the home's earlier score for the same model. */
    public void save(long homeId, ModelScore score) {
        jdbc.sql("""
                INSERT INTO model_scores (home_id, model, train_rows, test_rows, r2, mae, rmse, trained_at)
                VALUES (:homeId, :model, :trainRows, :testRows, :r2, :mae, :rmse, :trainedAt)
                ON CONFLICT (home_id, model) DO UPDATE SET
                    train_rows = EXCLUDED.train_rows, test_rows = EXCLUDED.test_rows, r2 = EXCLUDED.r2,
                    mae = EXCLUDED.mae, rmse = EXCLUDED.rmse, trained_at = EXCLUDED.trained_at""")
                .param("homeId", homeId)
                .param("model", score.model().name())
                .param("trainRows", score.trainRows())
                .param("testRows", score.testRows())
                .param("r2", score.r2(), Types.DOUBLE)
                .param("mae", score.mae())
                .param("rmse", score.rmse())
                .param("trainedAt", score.trainedAt().atOffset(ZoneOffset.UTC))
                .update();
    }

    public List<ModelScore> findByHome(long homeId) {
        return jdbc.sql("SELECT * FROM model_scores WHERE home_id = :homeId ORDER BY model")
                .param("homeId", homeId)
                .query((row, number) -> new ModelScore(
                        ForecastModel.valueOf(row.getString("model")),
                        row.getInt("train_rows"), row.getInt("test_rows"),
                        row.getObject("r2", Double.class), row.getDouble("mae"), row.getDouble("rmse"),
                        row.getObject("trained_at", OffsetDateTime.class).toInstant()))
                .list();
    }
}
