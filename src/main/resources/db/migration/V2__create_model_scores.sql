CREATE TABLE model_scores (
    home_id    BIGINT           NOT NULL REFERENCES homes (id) ON DELETE CASCADE,
    model      VARCHAR(40)      NOT NULL,
    train_rows INTEGER          NOT NULL,
    test_rows  INTEGER          NOT NULL,
    r2         DOUBLE PRECISION,
    mae        DOUBLE PRECISION NOT NULL,
    rmse       DOUBLE PRECISION NOT NULL,
    trained_at TIMESTAMPTZ      NOT NULL,
    PRIMARY KEY (home_id, model)
);
