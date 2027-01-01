package com.bhuvan.energypulse.model;

import java.io.Serializable;
import java.time.LocalDate;

import smile.data.Tuple;
import smile.data.type.DataTypes;
import smile.data.type.StructField;
import smile.data.type.StructType;
import smile.regression.GradientTreeBoost;

/** A home's trained gradient boosting model. It needs only a date and an hour, so it can forecast any day. */
public class Forecaster implements Serializable {

    public static final StructType INPUTS = DataTypes.struct(
            new StructField("hour", DataTypes.DoubleType),
            new StructField("month", DataTypes.DoubleType),
            new StructField("weekday", DataTypes.DoubleType));

    private static final long serialVersionUID = 1;

    private final GradientTreeBoost trees;

    public Forecaster(GradientTreeBoost trees) {
        this.trees = trees;
    }

    public double predictKw(LocalDate date, int hour) {
        return predictKw(hour, date.getMonthValue(), date.getDayOfWeek().getValue());
    }

    /** Never below 0, which the trees can go slightly under. */
    public double predictKw(int hour, int month, int weekday) {
        return Math.max(0, trees.predict(Tuple.of(new double[] {hour, month, weekday}, INPUTS)));
    }
}
