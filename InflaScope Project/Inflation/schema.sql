-- ═══════════════════════════════════════════════════════════════
--  InflaScope — Schema Init (classpath:schema.sql)
--  Spring Boot runs this automatically on startup
--  Place this file at: src/main/resources/schema.sql
-- ═══════════════════════════════════════════════════════════════

-- Create database if it doesn't exist
CREATE DATABASE IF NOT EXISTS inflascope
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE inflascope;

-- ── TABLE 1: countries ──────────────────────────────────
CREATE TABLE IF NOT EXISTS countries (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    code        CHAR(3)      NOT NULL,
    name        VARCHAR(100) NOT NULL,
    region      VARCHAR(60)  NOT NULL,
    currency    CHAR(3)      NOT NULL,
    is_emerging BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_country_code (code),
    INDEX idx_countries_code (code)
);

-- Seed countries (INSERT IGNORE = skip if already exists)
INSERT IGNORE INTO countries (code, name, region, currency) VALUES
    ('NGA', 'Nigeria',      'Sub-Saharan Africa',   'NGN'),
    ('BRA', 'Brazil',       'South America',         'BRL'),
    ('GHA', 'Ghana',        'Sub-Saharan Africa',   'GHS'),
    ('IND', 'India',        'South Asia',            'INR'),
    ('EGY', 'Egypt',        'Middle East & Africa',  'EGP'),
    ('TUR', 'Turkey',       'Europe & Central Asia', 'TRY'),
    ('KEN', 'Kenya',        'Sub-Saharan Africa',   'KES'),
    ('ARG', 'Argentina',    'South America',         'ARS'),
    ('ZAF', 'South Africa', 'Sub-Saharan Africa',   'ZAR'),
    ('PAK', 'Pakistan',     'South Asia',            'PKR'),
    ('IDN', 'Indonesia',    'East Asia & Pacific',   'IDR'),
    ('VNM', 'Vietnam',      'East Asia & Pacific',   'VND');

-- ── TABLE 2: economic_data ──────────────────────────────
CREATE TABLE IF NOT EXISTS economic_data (
    id                    BIGINT          NOT NULL AUTO_INCREMENT,
    country_id            BIGINT          NOT NULL,
    year                  SMALLINT        NOT NULL,
    quarter               TINYINT         NOT NULL,
    cpi_rate              DECIMAL(7,3)    NOT NULL,
    interest_rate         DECIMAL(6,3)    NOT NULL,
    exchange_rate         DECIMAL(14,4)   NOT NULL,
    gdp_growth            DECIMAL(6,3)    NOT NULL,
    money_supply          DECIMAL(20,2),
    fiscal_deficit_pct    DECIMAL(5,2),
    oil_price_usd         DECIMAL(8,2),
    cpi_norm              DECIMAL(8,6),
    interest_norm         DECIMAL(8,6),
    fx_norm               DECIMAL(8,6),
    gdp_norm              DECIMAL(8,6),
    ms_norm               DECIMAL(8,6),
    data_source           VARCHAR(50)     DEFAULT 'World Bank',
    created_at            TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_econ_data    (country_id, year, quarter),
    FOREIGN KEY fk_econ_country (country_id) REFERENCES countries(id) ON DELETE CASCADE,
    INDEX idx_econ_year         (year),
    INDEX idx_econ_country_year (country_id, year),
    CONSTRAINT chk_quarter CHECK (quarter BETWEEN 1 AND 4),
    CONSTRAINT chk_year    CHECK (year BETWEEN 1990 AND 2099)
);

-- ── TABLE 3: model_runs ─────────────────────────────────
CREATE TABLE IF NOT EXISTS model_runs (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    model_type      ENUM('LINEAR_REGRESSION','ARIMA','RANDOM_FOREST','LSTM')
                    NOT NULL DEFAULT 'LINEAR_REGRESSION',
    country_id      BIGINT,
    train_from      DATE         NOT NULL,
    train_to        DATE         NOT NULL,
    test_from       DATE,
    test_to         DATE,
    split_ratio     DECIMAL(4,2) DEFAULT 0.80,
    features_used   VARCHAR(200),
    mae             DECIMAL(10,6),
    rmse            DECIMAL(10,6),
    r2_score        DECIMAL(8,6),
    mape            DECIMAL(8,4),
    hyperparams     JSON,
    coefficients    JSON,
    status          ENUM('RUNNING','COMPLETED','FAILED') DEFAULT 'RUNNING',
    run_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at    TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY fk_run_country (country_id) REFERENCES countries(id),
    INDEX idx_run_type   (model_type),
    INDEX idx_run_status (status)
);

-- ── TABLE 4: forecasts ──────────────────────────────────
CREATE TABLE IF NOT EXISTS forecasts (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    model_run_id    BIGINT         NOT NULL,
    country_id      BIGINT         NOT NULL,
    forecast_year   SMALLINT       NOT NULL,
    forecast_q      TINYINT        NOT NULL,
    predicted_cpi   DECIMAL(7,3)   NOT NULL,
    ci_lower        DECIMAL(7,3),
    ci_upper        DECIMAL(7,3),
    ci_level        DECIMAL(4,2)   DEFAULT 0.90,
    actual_cpi      DECIMAL(7,3),
    error           DECIMAL(7,3)   GENERATED ALWAYS AS (actual_cpi - predicted_cpi) STORED,
    created_at      TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY fk_fc_run     (model_run_id) REFERENCES model_runs(id),
    FOREIGN KEY fk_fc_country (country_id)  REFERENCES countries(id),
    INDEX idx_fc_country_year (country_id, forecast_year)
);

-- ── TABLE 5: scenarios ──────────────────────────────────
CREATE TABLE IF NOT EXISTS scenarios (
    id                   BIGINT         NOT NULL AUTO_INCREMENT,
    name                 VARCHAR(120)   NOT NULL,
    country_id           BIGINT,
    interest_rate        DECIMAL(6,3),
    fx_depreciation_pct  DECIMAL(6,3),
    gdp_growth           DECIMAL(6,3),
    money_supply_growth  DECIMAL(6,3),
    oil_price_usd        DECIMAL(8,2),
    fiscal_deficit_pct   DECIMAL(5,2),
    variables            JSON,
    predicted_inflation  DECIMAL(7,3)   NOT NULL,
    baseline_inflation   DECIMAL(7,3),
    delta_pp             DECIMAL(7,3)   GENERATED ALWAYS AS (predicted_inflation - baseline_inflation) STORED,
    insight_text         TEXT,
    created_at           TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY fk_scen_country (country_id) REFERENCES countries(id)
);

-- ── TABLE 6: datasets ───────────────────────────────────
CREATE TABLE IF NOT EXISTS datasets (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    name         VARCHAR(200)  NOT NULL,
    source       VARCHAR(100),
    file_path    VARCHAR(500),
    row_count    INT           DEFAULT 0,
    status       ENUM('PENDING','PROCESSING','CLEAN','ERROR') DEFAULT 'PENDING',
    uploaded_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMP,
    PRIMARY KEY (id)
);
