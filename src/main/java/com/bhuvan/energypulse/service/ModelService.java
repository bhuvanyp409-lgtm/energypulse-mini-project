package com.bhuvan.energypulse.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

import com.bhuvan.energypulse.dto.ForecastResponse;
import com.bhuvan.energypulse.dto.ModelScoreResponse;
import com.bhuvan.energypulse.exception.ModelNotTrainedException;
import com.bhuvan.energypulse.exception.NotEnoughReadingsException;
import com.bhuvan.energypulse.model.FeatureRow;
import com.bhuvan.energypulse.model.ForecastModel;
import com.bhuvan.energypulse.model.Forecaster;
import com.bhuvan.energypulse.model.ModelScore;
import com.bhuvan.energypulse.model.TrainedModels;
import com.bhuvan.energypulse.repository.ForecasterRepository;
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
    private final ForecasterRepository forecasters;
    private final TransactionOperations transaction;

    public ModelService(ReadingService homes, ReadingRepository readings, ModelTrainer trainer,
                        ModelScoreRepository scores, ForecasterRepository forecasters,
                        TransactionOperations transaction) {
        this.homes = homes;
        this.readings = readings;
        this.trainer = trainer;
        this.scores = scores;
        this.forecasters = forecasters;
        this.transaction = transaction;
    }

    public List<ModelScoreResponse> train(long homeId) {
        homes.requireHome(homeId);
        List<FeatureRow> rows = Features.from(
                readings.findBetween(homeId, LocalDateTime.MIN, LocalDateTime.MAX));
        if (rows.size() < MIN_ROWS) {
            throw new NotEnoughReadingsException(rows.size(), MIN_ROWS);
        }
        TrainedModels trained = trainer.train(rows);
        try {
            transaction.executeWithoutResult(status -> {
                trained.scores().forEach(score -> scores.save(homeId, score));
                forecasters.save(homeId, trained.forecaster());
            });
        } catch (DataIntegrityViolationException e) {
            // The home may have been deleted during training.
            homes.requireHome(homeId);
            throw e;
        }
        log.info("Trained the models for home {} on {} rows", homeId, trained.scores().get(0).trainRows());
        return scores(homeId);
    }

    /** Empty until the home's first training. */
    public List<ModelScoreResponse> scores(long homeId) {
        homes.requireHome(homeId);
        return scores.findByHome(homeId).stream().map(ModelScoreResponse::from).toList();
    }

    public ForecastResponse forecast(long homeId, LocalDate date, int hour) {
        homes.requireHome(homeId);
        Forecaster forecaster = forecasters.findByHome(homeId).orElseThrow(ModelNotTrainedException::new);
        double mae = scores.findByHome(homeId).stream()
                .filter(score -> score.model() == ForecastModel.GRADIENT_BOOSTING)
                .mapToDouble(ModelScore::mae).findFirst().orElseThrow(ModelNotTrainedException::new);
        double dailyKwh = IntStream.range(0, 24).mapToDouble(h -> forecaster.predictKw(date, h)).sum();
        return new ForecastResponse(date, hour, round(forecaster.predictKw(date, hour), 1000), round(dailyKwh, 10),
                round(mae, 1000));
    }

    private static double round(double value, int scale) {
        return Math.round(value * scale) / (double) scale;
    }
}
