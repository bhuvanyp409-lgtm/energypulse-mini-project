package com.bhuvan.energypulse.exception;

public class ModelNotTrainedException extends RuntimeException {

    public ModelNotTrainedException() {
        super("Train this home's model first, then ask for a forecast.");
    }
}
