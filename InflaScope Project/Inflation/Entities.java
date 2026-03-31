// ═══════════════════════════════════════════════════════════════
//  File: src/main/java/com/inflascope/entity/ModelRun.java
// ═══════════════════════════════════════════════════════════════
package com.inflascope.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "model_runs")
public class ModelRun {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "model_type", nullable = false)
    private ModelType modelType = ModelType.LINEAR_REGRESSION;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "country_id")
    private Country country;

    @Column(name = "train_from", nullable = false)
    private java.time.LocalDate trainFrom;

    @Column(name = "train_to", nullable = false)
    private java.time.LocalDate trainTo;

    @Column(name = "mae",      precision = 10, scale = 6) private BigDecimal mae;
    @Column(name = "rmse",     precision = 10, scale = 6) private BigDecimal rmse;
    @Column(name = "r2_score", precision = 8,  scale = 6) private BigDecimal r2Score;
    @Column(name = "mape",     precision = 8,  scale = 4) private BigDecimal mape;

    @Column(name = "features_used") private String featuresUsed;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private RunStatus status = RunStatus.RUNNING;

    @Column(name = "run_at")       private LocalDateTime runAt       = LocalDateTime.now();
    @Column(name = "completed_at") private LocalDateTime completedAt;

    // ── Getters & Setters ──
    public Long getId()                          { return id; }
    public ModelType getModelType()              { return modelType; }
    public void setModelType(ModelType t)        { this.modelType = t; }
    public BigDecimal getMae()                   { return mae; }
    public void setMae(double v)                 { this.mae = BigDecimal.valueOf(v); }
    public BigDecimal getRmse()                  { return rmse; }
    public void setRmse(double v)                { this.rmse = BigDecimal.valueOf(v); }
    public BigDecimal getR2Score()               { return r2Score; }
    public void setR2Score(double v)             { this.r2Score = BigDecimal.valueOf(v); }
    public BigDecimal getMape()                  { return mape; }
    public void setMape(double v)                { this.mape = BigDecimal.valueOf(v); }
    public RunStatus getStatus()                 { return status; }
    public void setStatus(RunStatus s)           { this.status = s; }
    public void setCompletedAt(LocalDateTime t)  { this.completedAt = t; }
    public void setTrainFrom(java.time.LocalDate d) { this.trainFrom = d; }
    public void setTrainTo(java.time.LocalDate d)   { this.trainTo = d; }
}


// ═══════════════════════════════════════════════════════════════
//  File: src/main/java/com/inflascope/entity/ModelType.java
// ═══════════════════════════════════════════════════════════════
package com.inflascope.entity;

public enum ModelType {
    LINEAR_REGRESSION, ARIMA, RANDOM_FOREST, LSTM
}


// ═══════════════════════════════════════════════════════════════
//  File: src/main/java/com/inflascope/entity/RunStatus.java
// ═══════════════════════════════════════════════════════════════
package com.inflascope.entity;

public enum RunStatus {
    RUNNING, COMPLETED, FAILED
}


// ═══════════════════════════════════════════════════════════════
//  File: src/main/java/com/inflascope/entity/Forecast.java
// ═══════════════════════════════════════════════════════════════
package com.inflascope.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "forecasts")
public class Forecast {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "model_run_id", nullable = false)
    private Long modelRunId;

    @Column(name = "country_id", nullable = false)
    private Long countryId;

    @Column(name = "forecast_year")  private int forecastYear;
    @Column(name = "forecast_q")     private int forecastQ;
    @Column(name = "predicted_cpi",  precision = 7, scale = 3) private BigDecimal predictedCpi;
    @Column(name = "ci_lower",       precision = 7, scale = 3) private BigDecimal ciLower;
    @Column(name = "ci_upper",       precision = 7, scale = 3) private BigDecimal ciUpper;
    @Column(name = "ci_level",       precision = 4, scale = 2) private BigDecimal ciLevel;
    @Column(name = "actual_cpi",     precision = 7, scale = 3) private BigDecimal actualCpi;
    @Column(name = "created_at")     private LocalDateTime createdAt = LocalDateTime.now();

    // ── Getters & Setters ──
    public Long getId()                          { return id; }
    public Long getCountryId()                   { return countryId; }
    public void setCountryId(Long id)            { this.countryId = id; }
    public Long getModelRunId()                  { return modelRunId; }
    public void setModelRunId(Long id)           { this.modelRunId = id; }
    public int getForecastYear()                 { return forecastYear; }
    public void setForecastYear(int y)           { this.forecastYear = y; }
    public int getForecastQuarter()              { return forecastQ; }
    public void setForecastQuarter(int q)        { this.forecastQ = q; }
    public double getPredictedCpi()              { return predictedCpi == null ? 0 : predictedCpi.doubleValue(); }
    public void setPredictedCpi(double v)        { this.predictedCpi = BigDecimal.valueOf(v); }
    public double getCiLower()                   { return ciLower == null ? 0 : ciLower.doubleValue(); }
    public void setCiLower(double v)             { this.ciLower = BigDecimal.valueOf(v); }
    public double getCiUpper()                   { return ciUpper == null ? 0 : ciUpper.doubleValue(); }
    public void setCiUpper(double v)             { this.ciUpper = BigDecimal.valueOf(v); }
    public void setCiLevel(double v)             { this.ciLevel = BigDecimal.valueOf(v); }
}


// ═══════════════════════════════════════════════════════════════
//  File: src/main/java/com/inflascope/entity/Scenario.java
// ═══════════════════════════════════════════════════════════════
package com.inflascope.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "scenarios")
public class Scenario {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "country_id")         private Long countryId;
    @Column(name = "interest_rate",      precision = 6, scale = 3) private BigDecimal interestRate;
    @Column(name = "fx_depreciation_pct",precision = 6, scale = 3) private BigDecimal fxDepreciationPct;
    @Column(name = "gdp_growth",         precision = 6, scale = 3) private BigDecimal gdpGrowth;
    @Column(name = "money_supply_growth",precision = 6, scale = 3) private BigDecimal moneySupplyGrowth;
    @Column(name = "oil_price_usd",      precision = 8, scale = 2) private BigDecimal oilPriceUsd;
    @Column(name = "fiscal_deficit_pct", precision = 5, scale = 2) private BigDecimal fiscalDeficitPct;
    @Column(name = "predicted_inflation",precision = 7, scale = 3, nullable = false)
    private BigDecimal predictedInflation;
    @Column(name = "baseline_inflation", precision = 7, scale = 3) private BigDecimal baselineInflation;
    @Column(name = "insight_text", columnDefinition = "TEXT")       private String insightText;
    @Column(name = "created_at")         private LocalDateTime createdAt = LocalDateTime.now();

    // ── Getters & Setters ──
    public Long getId()                          { return id; }
    public String getName()                      { return name; }
    public void setName(String n)                { this.name = n; }
    public void setPredictedInflation(double v)  { this.predictedInflation = BigDecimal.valueOf(v); }
    public void setInsightText(String t)         { this.insightText = t; }
}
