// ═══════════════════════════════════════════════════════════════
//  File: src/main/java/com/inflascope/dto/DTOs.java
//  All Data Transfer Objects in one file for clarity
// ═══════════════════════════════════════════════════════════════

// ── TrainingRequest ──────────────────────────────────────────
package com.inflascope.dto;

public class TrainingRequest {
    private Long countryId;
    private int trainFrom;   // year e.g. 2015
    private int trainTo;     // year e.g. 2023

    public Long getCountryId()        { return countryId; }
    public void setCountryId(Long id) { this.countryId = id; }
    public int getTrainFrom()         { return trainFrom; }
    public void setTrainFrom(int y)   { this.trainFrom = y; }
    public int getTrainTo()           { return trainTo; }
    public void setTrainTo(int y)     { this.trainTo = y; }
}


// ── EvaluationMetrics ────────────────────────────────────────
package com.inflascope.dto;

public class EvaluationMetrics {
    private final double mae;
    private final double rmse;
    private final double r2Score;
    private final double mape;

    public EvaluationMetrics(double mae, double rmse, double r2Score, double mape) {
        this.mae     = mae;
        this.rmse    = rmse;
        this.r2Score = r2Score;
        this.mape    = mape;
    }

    public double getMae()     { return mae; }
    public double getRmse()    { return rmse; }
    public double getR2Score() { return r2Score; }
    public double getMape()    { return mape; }
}


// ── ModelTrainingResult ──────────────────────────────────────
package com.inflascope.dto;

public class ModelTrainingResult {
    private final double[]          coefficients;
    private final EvaluationMetrics metrics;
    private final Long              modelRunId;

    public ModelTrainingResult(double[] coefficients, EvaluationMetrics metrics, Long runId) {
        this.coefficients = coefficients;
        this.metrics      = metrics;
        this.modelRunId   = runId;
    }

    public double[]          getCoefficients() { return coefficients; }
    public EvaluationMetrics getMetrics()      { return metrics; }
    public Long              getModelRunId()   { return modelRunId; }
}


// ── ForecastRequest ──────────────────────────────────────────
package com.inflascope.dto;

public class ForecastRequest {
    private Long   countryId;
    private int    horizonQuarters = 8;
    private double confidenceLevel = 0.90;

    public Long   getCountryId()                  { return countryId; }
    public void   setCountryId(Long id)           { this.countryId = id; }
    public int    getHorizonQuarters()            { return horizonQuarters; }
    public void   setHorizonQuarters(int h)       { this.horizonQuarters = h; }
    public double getConfidenceLevel()            { return confidenceLevel; }
    public void   setConfidenceLevel(double cl)   { this.confidenceLevel = cl; }
}


// ── ForecastPoint ────────────────────────────────────────────
package com.inflascope.dto;

public class ForecastPoint {
    private int    forecastYear;
    private int    forecastQuarter;
    private double predictedCpi;
    private double ciLower;
    private double ciUpper;
    private double ciLevel;

    public int    getForecastYear()              { return forecastYear; }
    public void   setForecastYear(int y)         { this.forecastYear = y; }
    public int    getForecastQuarter()           { return forecastQuarter; }
    public void   setForecastQuarter(int q)      { this.forecastQuarter = q; }
    public double getPredictedCpi()              { return predictedCpi; }
    public void   setPredictedCpi(double v)      { this.predictedCpi = v; }
    public double getCiLower()                   { return ciLower; }
    public void   setCiLower(double v)           { this.ciLower = v; }
    public double getCiUpper()                   { return ciUpper; }
    public void   setCiUpper(double v)           { this.ciUpper = v; }
    public double getCiLevel()                   { return ciLevel; }
    public void   setCiLevel(double v)           { this.ciLevel = v; }
}


// ── ForecastResult ───────────────────────────────────────────
package com.inflascope.dto;

import java.util.List;

public class ForecastResult {
    private final Long              countryId;
    private final List<ForecastPoint> points;
    private final double            confidenceLevel;

    public ForecastResult(Long countryId, List<ForecastPoint> points, double ciLevel) {
        this.countryId       = countryId;
        this.points          = points;
        this.confidenceLevel = ciLevel;
    }

    public Long               getCountryId()       { return countryId; }
    public List<ForecastPoint> getPoints()         { return points; }
    public double             getConfidenceLevel() { return confidenceLevel; }
}


// ── ForecastHistoryResponse ──────────────────────────────────
package com.inflascope.dto;

import java.util.List;
import java.util.ArrayList;

public class ForecastHistoryResponse {
    private List<ForecastPoint> history = new ArrayList<>();
    public List<ForecastPoint> getHistory() { return history; }
    public void setHistory(List<ForecastPoint> h) { this.history = h; }
}


// ── ScenarioRequest ──────────────────────────────────────────
package com.inflascope.dto;

public class ScenarioRequest {
    private double interestRate;
    private double exchangeRateDepreciation;
    private double gdpGrowth;
    private double moneySupplyGrowth;
    private double oilPrice;
    private double fiscalDeficit;

    public double getInterestRate()               { return interestRate; }
    public void   setInterestRate(double v)       { this.interestRate = v; }
    public double getExchangeRateDepreciation()   { return exchangeRateDepreciation; }
    public void   setExchangeRateDepreciation(double v) { this.exchangeRateDepreciation = v; }
    public double getGdpGrowth()                  { return gdpGrowth; }
    public void   setGdpGrowth(double v)          { this.gdpGrowth = v; }
    public double getMoneySupplyGrowth()          { return moneySupplyGrowth; }
    public void   setMoneySupplyGrowth(double v)  { this.moneySupplyGrowth = v; }
    public double getOilPrice()                   { return oilPrice; }
    public void   setOilPrice(double v)           { this.oilPrice = v; }
    public double getFiscalDeficit()              { return fiscalDeficit; }
    public void   setFiscalDeficit(double v)      { this.fiscalDeficit = v; }
}


// ── ScenarioResult ───────────────────────────────────────────
package com.inflascope.dto;

public class ScenarioResult {
    private final double   predictedInflation;
    private final double[] contributions;
    private final String   insightText;

    public ScenarioResult(double predicted, double[] contributions, String insight) {
        this.predictedInflation = predicted;
        this.contributions      = contributions;
        this.insightText        = insight;
    }

    public double   getPredictedInflation() { return predictedInflation; }
    public double[] getContributions()      { return contributions; }
    public String   getInsightText()        { return insightText; }
}


// ── ImportResult ─────────────────────────────────────────────
package com.inflascope.dto;

public class ImportResult {
    private final int imported;
    private final int skipped;

    public ImportResult(int imported, int skipped) {
        this.imported = imported;
        this.skipped  = skipped;
    }

    public int getImported() { return imported; }
    public int getSkipped()  { return skipped; }
}
