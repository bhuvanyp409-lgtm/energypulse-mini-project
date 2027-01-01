package com.bhuvan.energypulse.service;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.bhuvan.energypulse.dto.ModelScoreResponse;
import com.bhuvan.energypulse.exception.NotEnoughReadingsException;
import com.bhuvan.energypulse.model.FeatureRow;
import com.bhuvan.energypulse.model.ModelScore;
import com.bhuvan.energypulse.repository.ModelScoreRepository;
import com.bhuvan.energypulse.repository.ReadingRepository;

@Service
public class ModelService {

    static final int MIN_ROWS = 200;

    private static final Logger log = LoggerFactory.getLogger(ModelService.class);

    private final ReadingService homes;
    private final ReadingRepository readings;
    private final ModelTrainer trainer;
    private final ModelScoreRepository scores;

    public ModelService(ReadingService homes, ReadingRepository readings, ModelTrainer trainer,
                        ModelScoreRepository scores) {
        this.homes = homes;
        this.readings = readings;
        this.trainer = trainer;
        this.scores = scores;
    }

    public List<ModelScoreResponse> train(long homeId) {
        homes.requireHome(homeId);
        List<FeatureRow> rows = Features.from(
                readings.findBetween(homeId, LocalDateTime.MIN, LocalDateTime.MAX));
        if (rows.size() < MIN_ROWS) {
            throw new NotEnoughReadingsException(rows.size(), MIN_ROWS);
        }
        List<ModelScore> trained = trainer.train(rows).scores();
        try {
            trained.forEach(score -> scores.save(homeId, score));
        } catch (DataIntegrityViolationException e) {
            // The home may have been deleted during training.
            homes.requireHome(homeId);
            throw e;
        }
        log.info("Trained the models for home {} on {} rows", homeId, trained.get(0).trainRows());
        return scores(homeId);
    }

    /** Empty until the home's first training. */
    public List<ModelScoreResponse> scores(long homeId) {
        homes.requireHome(homeId);
        return scores.findByHome(homeId).stream().map(ModelScoreResponse::from).toList();
    }
}
