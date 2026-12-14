-- Monthly IPCA rates fetched from the Central Bank (RN-32, IMP-75), kept for use without internet.
-- rate_hundredths is the monthly change in hundredths of a percent (0.39% = 39), so no floating point is stored (RNF-01).
CREATE TABLE inflation_rate (
    period          TEXT    NOT NULL PRIMARY KEY,
    rate_hundredths INTEGER NOT NULL,
    fetched_at      TEXT    NOT NULL
);
