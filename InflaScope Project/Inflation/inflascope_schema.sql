-- ═══════════════════════════════════════════════════════════════
--  InflaScope — Database Schema
--  MySQL 8.0 / PostgreSQL 15 Compatible
--  ML-Based Inflation Rate Prediction System
-- ═══════════════════════════════════════════════════════════════

-- Create and use database
CREATE DATABASE IF NOT EXISTS inflascope
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE inflascope;

-- ──────────────────────────────────────────
-- TABLE 1: countries
-- Master list of tracked emerging economies
-- ──────────────────────────────────────────
CREATE TABLE countries (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    code        CHAR(3)      NOT NULL UNIQUE,          -- ISO alpha-3 (NGA, BRA, GHA)
    name        VARCHAR(100) NOT NULL,
    region      VARCHAR(60)  NOT NULL,                 -- Sub-Saharan Africa, South Asia, etc.
    currency    CHAR(3)      NOT NULL,                 -- ISO 4217 (NGN, BRL, GHS)
    is_emerging BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_countries_code (code)
);

-- Seed data
INSERT INTO countries (code, name, region, currency) VALUES
    ('NGA', 'Nigeria',   'Sub-Saharan Africa',  'NGN'),
    ('BRA', 'Brazil',    'South America',        'BRL'),
    ('GHA', 'Ghana',     'Sub-Saharan Africa',  'GHS'),
    ('IND', 'India',     'South Asia',           'INR'),
    ('EGY', 'Egypt',     'Middle East & Africa', 'EGP'),
    ('TUR', 'Turkey',    'Europe & Central Asia','TRY'),
    ('KEN', 'Kenya',     'Sub-Saharan Africa',  'KES'),
    ('ARG', 'Argentina', 'South America',        'ARS'),
    ('ZAF', 'South Africa','Sub-Saharan Africa','ZAR'),
    ('PAK', 'Pakistan',  'South Asia',           'PKR'),
    ('IDN', 'Indonesia', 'East Asia & Pacific',  'IDR'),
    ('VNM', 'Vietnam',   'East Asia & Pacific',  'VND');


-- ──────────────────────────────────────────
-- TABLE 2: economic_data
-- Core time-series table: quarterly macro indicators
-- ──────────────────────────────────────────
CREATE TABLE economic_data (
    id                    BIGINT          NOT NULL AUTO_INCREMENT,
    country_id            BIGINT          NOT NULL,
    year                  SMALLINT        NOT NULL,         -- 2000–2030
    quarter               TINYINT         NOT NULL,         -- 1, 2, 3, 4
    cpi_rate              DECIMAL(7,3)    NOT NULL,         -- Consumer Price Index YoY %
    interest_rate         DECIMAL(6,3)    NOT NULL,         -- Central bank policy rate %
    exchange_rate         DECIMAL(14,4)   NOT NULL,         -- Local currency per USD
    gdp_growth            DECIMAL(6,3)    NOT NULL,         -- Real GDP growth YoY %
    money_supply          DECIMAL(20,2),                    -- M2 in millions USD
    fiscal_deficit_pct    DECIMAL(5,2),                     -- Deficit as % of GDP
    oil_price_usd         DECIMAL(8,2),                     -- Brent crude USD/barrel
    -- Normalized features (for ML pipeline)
    cpi_norm              DECIMAL(8,6),
    interest_norm         DECIMAL(8,6),
    fx_norm               DECIMAL(8,6),
    gdp_norm              DECIMAL(8,6),
    ms_norm               DECIMAL(8,6),
    -- Metadata
    data_source           VARCHAR(50)     DEFAULT 'World Bank',
    created_at            TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE  KEY uq_econ_data       (country_id, year, quarter),
    FOREIGN KEY fk_econ_country    (country_id) REFERENCES countries(id) ON DELETE CASCADE,
    INDEX idx_econ_year            (year),
    INDEX idx_econ_country_year    (country_id, year),
    CONSTRAINT chk_quarter         CHECK (quarter BETWEEN 1 AND 4),
    CONSTRAINT chk_year            CHECK (year BETWEEN 1990 AND 2099)
);


-- ──────────────────────────────────────────
-- TABLE 3: model_runs
-- Records of each training execution
-- ──────────────────────────────────────────
CREATE TABLE model_runs (
    id              BIGINT           NOT NULL AUTO_INCREMENT,
    model_type      ENUM('LINEAR_REGRESSION','ARIMA','RANDOM_FOREST','LSTM')
                    NOT NULL DEFAULT 'LINEAR_REGRESSION',
    country_id      BIGINT,                                 -- NULL = all countries
    train_from      DATE             NOT NULL,
    train_to        DATE             NOT NULL,
    test_from       DATE,
    test_to         DATE,
    split_ratio     DECIMAL(4,2)     DEFAULT 0.80,          -- 80/20 train-test
    features_used   VARCHAR(200),                           -- comma-separated feature names
    mae             DECIMAL(10,6),                          -- Mean Absolute Error
    rmse            DECIMAL(10,6),                          -- Root Mean Square Error
    r2_score        DECIMAL(8,6),                           -- R² coefficient
    mape            DECIMAL(8,4),                           -- Mean Absolute % Error
    hyperparams     JSON,                                   -- {"alpha": 0.1, "lr": 0.01, ...}
    coefficients    JSON,                                   -- [β0, β1, β2, β3, β4]
    status          ENUM('RUNNING','COMPLETED','FAILED') DEFAULT 'RUNNING',
    run_at          TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at    TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY fk_run_country (country_id) REFERENCES countries(id),
    INDEX idx_run_type   (model_type),
    INDEX idx_run_status (status)
);


-- ──────────────────────────────────────────
-- TABLE 4: forecasts
-- Quarterly inflation point forecasts + CIs
-- ──────────────────────────────────────────
CREATE TABLE forecasts (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    model_run_id    BIGINT         NOT NULL,
    country_id      BIGINT         NOT NULL,
    forecast_year   SMALLINT       NOT NULL,
    forecast_q      TINYINT        NOT NULL,
    predicted_cpi   DECIMAL(7,3)   NOT NULL,               -- Point estimate %
    ci_lower        DECIMAL(7,3),                          -- Lower confidence bound
    ci_upper        DECIMAL(7,3),                          -- Upper confidence bound
    ci_level        DECIMAL(4,2)   DEFAULT 0.90,           -- 0.90 or 0.95
    actual_cpi      DECIMAL(7,3),                          -- Filled when actuals available
    error           DECIMAL(7,3)                           -- actual - predicted
                    GENERATED ALWAYS AS (actual_cpi - predicted_cpi) STORED,
    created_at      TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY fk_fc_run     (model_run_id) REFERENCES model_runs(id),
    FOREIGN KEY fk_fc_country (country_id)  REFERENCES countries(id),
    INDEX idx_fc_country_year (country_id, forecast_year)
);


-- ──────────────────────────────────────────
-- TABLE 5: scenarios
-- User-defined simulation runs
-- ──────────────────────────────────────────
CREATE TABLE scenarios (
    id                   BIGINT         NOT NULL AUTO_INCREMENT,
    name                 VARCHAR(120)   NOT NULL,
    country_id           BIGINT,
    interest_rate        DECIMAL(6,3),
    fx_depreciation_pct  DECIMAL(6,3),
    gdp_growth           DECIMAL(6,3),
    money_supply_growth  DECIMAL(6,3),
    oil_price_usd        DECIMAL(8,2),
    fiscal_deficit_pct   DECIMAL(5,2),
    variables            JSON,                             -- Full input blob
    predicted_inflation  DECIMAL(7,3)   NOT NULL,
    baseline_inflation   DECIMAL(7,3),
    delta_pp             DECIMAL(7,3)
        GENERATED ALWAYS AS (predicted_inflation - baseline_inflation) STORED,
    insight_text         TEXT,
    created_at           TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY fk_scen_country (country_id) REFERENCES countries(id)
);


-- ──────────────────────────────────────────
-- TABLE 6: datasets (uploaded CSV registry)
-- ──────────────────────────────────────────
CREATE TABLE datasets (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    name         VARCHAR(200)  NOT NULL,
    source       VARCHAR(100),                             -- World Bank, IMF WEO, etc.
    file_path    VARCHAR(500),
    row_count    INT           DEFAULT 0,
    status       ENUM('PENDING','PROCESSING','CLEAN','ERROR') DEFAULT 'PENDING',
    uploaded_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMP,
    PRIMARY KEY (id)
);


-- ──────────────────────────────────────────
-- USEFUL VIEWS
-- ──────────────────────────────────────────

-- Latest inflation per country
CREATE OR REPLACE VIEW v_latest_inflation AS
SELECT
    c.name      AS country,
    c.code      AS country_code,
    e.year,
    e.quarter,
    e.cpi_rate  AS inflation_pct,
    e.interest_rate,
    e.gdp_growth
FROM economic_data e
INNER JOIN countries c ON c.id = e.country_id
INNER JOIN (
    SELECT country_id, MAX(year * 10 + quarter) AS latest
    FROM economic_data
    GROUP BY country_id
) mx ON mx.country_id = e.country_id
     AND (e.year * 10 + e.quarter) = mx.latest
ORDER BY e.cpi_rate DESC;


-- Model performance summary
CREATE OR REPLACE VIEW v_model_performance AS
SELECT
    mr.id,
    mr.model_type,
    COALESCE(c.name, 'All Countries') AS country,
    mr.mae,
    mr.rmse,
    mr.r2_score,
    mr.mape,
    mr.status,
    mr.run_at
FROM model_runs mr
LEFT JOIN countries c ON c.id = mr.country_id
WHERE mr.status = 'COMPLETED'
ORDER BY mr.r2_score DESC;


-- Forecast accuracy (where actuals are available)
CREATE OR REPLACE VIEW v_forecast_accuracy AS
SELECT
    c.name       AS country,
    f.forecast_year,
    f.forecast_q,
    f.predicted_cpi,
    f.actual_cpi,
    ABS(f.error) AS abs_error,
    ROUND(ABS(f.error / NULLIF(f.actual_cpi, 0)) * 100, 2) AS pct_error
FROM forecasts f
INNER JOIN countries c ON c.id = f.country_id
WHERE f.actual_cpi IS NOT NULL
ORDER BY f.forecast_year DESC, c.name;
