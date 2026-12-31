package com.bhuvan.energypulse.service;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import org.springframework.stereotype.Component;

import smile.math.matrix.Matrix;
import smile.validation.metric.MAD;
import smile.validation.metric.R2;
import smile.validation.metric.RMSE;

import com.bhuvan.energypulse.model.FeatureRow;
import com.bhuvan.energypulse.model.ForecastModel;
import com.bhuvan.energypulse.model.ModelScore;

/** Trains on 80% of the rows and scores on the other 20%. */
@Component
public class ModelTrainer {

    static final int MAX_ROWS = 150_000;

    private static final long SEED = 42;

    private final Clock clock;

    public ModelTrainer(Clock clock) {
        this.clock = clock;
    }

    /** The same rows always give the same split. Above MAX_ROWS it uses a random sample. */
    public ModelScore linearRegression(List<FeatureRow> rows) {
        List<FeatureRow> shuffled = new ArrayList<>(rows);
        Collections.shuffle(shuffled, new Random(SEED));
        List<FeatureRow> used = shuffled.subList(0, Math.min(shuffled.size(), MAX_ROWS));
        int trainRows = used.size() * 4 / 5;
        List<FeatureRow> train = used.subList(0, trainRows);
        List<FeatureRow> test = used.subList(trainRows, used.size());

        // Smile's OLS class fails on a perfect fit, such as a home whose readings are all the same.
        // SVD also copes with a column that never changes, such as the month in a home's first weeks.
        double[] weights = features(train).svd().solve(kw(train));
        return score(ForecastModel.LINEAR_REGRESSION, trainRows, test, features(test).mv(weights));
    }

    private ModelScore score(ForecastModel model, int trainRows, List<FeatureRow> test, double[] predicted) {
        double[] actual = kw(test);
        boolean allSame = Arrays.stream(actual).distinct().count() == 1;
        return new ModelScore(model, trainRows, test.size(),
                allSame ? null : R2.of(actual, predicted), MAD.of(actual, predicted), RMSE.of(actual, predicted),
                clock.instant().truncatedTo(ChronoUnit.MICROS));
    }

    /** The first column is always 1, for the part of the forecast that doesn't depend on the features. */
    private static Matrix features(List<FeatureRow> rows) {
        return new Matrix(rows.stream()
                .map(r -> new double[] {1, r.hour(), r.month(), r.weekday(), r.previousHourKw()})
                .toArray(double[][]::new));
    }

    private static double[] kw(List<FeatureRow> rows) {
        return rows.stream().mapToDouble(FeatureRow::kw).toArray();
    }
}
