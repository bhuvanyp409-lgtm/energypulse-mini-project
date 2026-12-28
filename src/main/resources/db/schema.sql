CREATE TABLE IF NOT EXISTS homes (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(80) NOT NULL CHECK (name <> ''),
    city       VARCHAR(80),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ts has no time zone: it is the home's own local time.
CREATE TABLE IF NOT EXISTS readings (
    home_id BIGINT           NOT NULL REFERENCES homes (id) ON DELETE CASCADE,
    ts      TIMESTAMP        NOT NULL,
    -- PostgreSQL sorts NaN above Infinity, so the upper limit rejects both.
    kw      DOUBLE PRECISION NOT NULL CHECK (kw >= 0 AND kw < 'Infinity'),
    PRIMARY KEY (home_id, ts)
);
