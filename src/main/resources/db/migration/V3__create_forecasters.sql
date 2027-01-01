-- model is a serialized Forecaster object.
CREATE TABLE forecasters (
    home_id BIGINT PRIMARY KEY REFERENCES homes (id) ON DELETE CASCADE,
    model   BYTEA  NOT NULL
);
