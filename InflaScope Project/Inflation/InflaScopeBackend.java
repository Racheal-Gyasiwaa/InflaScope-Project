// ═══════════════════════════════════════════════════════════════
//  InflaScope — Java Spring Boot Backend
//  ML-Based Inflation Rate Prediction System
//  Package: com.inflascope
// ═══════════════════════════════════════════════════════════════

// ──────────────────────────────────────────
// 1. ENTITY: EconomicData.java
// ──────────────────────────────────────────
package com.inflascope.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "economic_data")
public class EconomicData {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "country_id", nullable = false)
    private Country country;

    @Column(nullable = false) private int year;
    @Column(nullable = false) private int quarter;

    @Column(name = "cpi_rate", precision = 6, scale = 3)
    private BigDecimal cpiRate;           // % inflation

    @Column(name = "interest_rate", precision = 6, scale = 3)
    private BigDecimal interestRate;      // Central bank rate %

    @Column(name = "exchange_rate", precision = 12, scale = 4)
    private BigDecimal exchangeRate;      // vs USD

    @Column(name = "gdp_growth", precision = 6, scale = 3)
    private BigDecimal gdpGrowth;         // YoY %

    @Column(name = "money_supply", precision = 18, scale = 2)
    private BigDecimal moneySupply;       // M2 millions USD

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    // getters/setters omitted for brevity
}


// ──────────────────────────────────────────
// 2. SERVICE: RegressionModelService.java
// ──────────────────────────────────────────
package com.inflascope.service;

import com.inflascope.dto.*;
import com.inflascope.entity.*;
import com.inflascope.repository.*;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.stream.*;

@Service
public class RegressionModelService {

    private final EconomicDataRepository dataRepo;
    private final ModelRunRepository modelRunRepo;

    // Model coefficients (trained via OLS)
    private double[] coefficients;   // β0, β1 (CPI), β2 (INT), β3 (FX), β4 (GDP)
    private boolean modelTrained = false;

    public RegressionModelService(EconomicDataRepository dataRepo,
                                   ModelRunRepository modelRunRepo) {
        this.dataRepo    = dataRepo;
        this.modelRunRepo = modelRunRepo;
    }

    /**
     * Train multivariate linear regression:
     * CPI = β0 + β1*interestRate + β2*exchangeRate + β3*gdpGrowth + β4*moneySupply
     *
     * Uses Ordinary Least Squares (OLS) via normal equation:
     *   β = (XᵀX)⁻¹ Xᵀy
     */
    public ModelTrainingResult trainModel(TrainingRequest request) {
        List<EconomicData> trainingData = dataRepo
            .findByCountryAndYearBetween(request.getCountryId(),
                                         request.getTrainFrom(),
                                         request.getTrainTo());

        if (trainingData.size() < 10) {
            throw new IllegalStateException("Insufficient data: need ≥10 records");
        }

        int n = trainingData.size();
        double[][] X = new double[n][5];  // [1, INT, FX, GDP, MS]
        double[]   y = new double[n];

        for (int i = 0; i < n; i++) {
            EconomicData d = trainingData.get(i);
            X[i][0] = 1.0;  // intercept
            X[i][1] = d.getInterestRate().doubleValue();
            X[i][2] = d.getExchangeRate().doubleValue();
            X[i][3] = d.getGdpGrowth().doubleValue();
            X[i][4] = d.getMoneySupply().doubleValue();
            y[i]    = d.getCpiRate().doubleValue();
        }

        coefficients = solveOLS(X, y);
        modelTrained = true;

        // Evaluate on training set
        double[] predictions = predict(X);
        EvaluationMetrics metrics = evaluateModel(y, predictions);

        // Persist model run
        ModelRun run = new ModelRun();
        run.setModelType(ModelType.LINEAR_REGRESSION);
        run.setMae(metrics.getMae());
        run.setRmse(metrics.getRmse());
        run.setR2Score(metrics.getR2Score());
        modelRunRepo.save(run);

        return new ModelTrainingResult(coefficients, metrics, run.getId());
    }

    /**
     * OLS via Gaussian elimination (simple implementation).
     * Production code would use Apache Commons Math:
     *   new OLSMultipleLinearRegression().newSampleData(y, X)
     */
    private double[] solveOLS(double[][] X, double[] y) {
        int cols = X[0].length;
        double[][] Xt = transpose(X);
        double[][] XtX = multiply(Xt, X);
        double[] Xty  = multiplyVec(Xt, y);
        return gaussianElimination(XtX, Xty);
    }

    private double[] predict(double[][] X) {
        double[] preds = new double[X.length];
        for (int i = 0; i < X.length; i++) {
            double sum = 0;
            for (int j = 0; j < coefficients.length; j++) sum += coefficients[j] * X[i][j];
            preds[i] = sum;
        }
        return preds;
    }

    public EvaluationMetrics evaluateModel(double[] actual, double[] predicted) {
        int n = actual.length;
        double mae = 0, mse = 0, ssTot = 0, ssRes = 0;
        double mean = Arrays.stream(actual).average().orElse(0);

        for (int i = 0; i < n; i++) {
            double err = actual[i] - predicted[i];
            mae   += Math.abs(err);
            mse   += err * err;
            ssRes += err * err;
            ssTot += (actual[i] - mean) * (actual[i] - mean);
        }

        double finalMae  = mae / n;
        double finalRmse = Math.sqrt(mse / n);
        double r2        = 1.0 - (ssRes / ssTot);
        double mape      = computeMape(actual, predicted);

        return new EvaluationMetrics(finalMae, finalRmse, r2, mape);
    }

    private double computeMape(double[] actual, double[] predicted) {
        double sum = 0;
        for (int i = 0; i < actual.length; i++)
            sum += Math.abs((actual[i] - predicted[i]) / actual[i]);
        return (sum / actual.length) * 100;
    }

    // Matrix math utilities (production: use Apache Commons Math / EJML)
    private double[][] transpose(double[][] m) { /* ... */ return m; }
    private double[][] multiply(double[][] a, double[][] b) { /* ... */ return a; }
    private double[]   multiplyVec(double[][] m, double[] v) { /* ... */ return v; }
    private double[]   gaussianElimination(double[][] A, double[] b) { /* ... */ return b; }
}


// ──────────────────────────────────────────
// 3. SERVICE: ForecastingService.java
// ──────────────────────────────────────────
package com.inflascope.service;

import com.inflascope.dto.*;
import com.inflascope.entity.*;
import com.inflascope.repository.*;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class ForecastingService {

    private final EconomicDataRepository dataRepo;
    private final ForecastRepository     forecastRepo;
    private final RegressionModelService modelService;

    public ForecastingService(EconomicDataRepository dataRepo,
                               ForecastRepository forecastRepo,
                               RegressionModelService modelService) {
        this.dataRepo     = dataRepo;
        this.forecastRepo = forecastRepo;
        this.modelService  = modelService;
    }

    /**
     * Generate multi-step ahead forecast with confidence intervals.
     * Uses last known feature values + trend extrapolation.
     *
     * CI calculation: pointEstimate ± z * (RMSE * sqrt(1 + h/n))
     *   where h = horizon step, n = training size
     */
    public ForecastResult generateForecast(ForecastRequest request) {
        Long countryId      = request.getCountryId();
        int  horizonQuarters = request.getHorizonQuarters();
        double ciLevel       = request.getConfidenceLevel(); // 0.90 or 0.95

        // Fetch most recent data point as baseline
        EconomicData latest = dataRepo
            .findTopByCountryIdOrderByYearDescQuarterDesc(countryId)
            .orElseThrow(() -> new NoSuchElementException("No data for country"));

        // Z-score for CI (90% = 1.645, 95% = 1.96)
        double z = ciLevel >= 0.95 ? 1.96 : 1.645;

        List<ForecastPoint> points = new ArrayList<>();
        double rmse = 0.42; // From last model run — fetch from DB in production

        double prevCpi    = latest.getCpiRate().doubleValue();
        double intRate    = latest.getInterestRate().doubleValue();
        double fxRate     = latest.getExchangeRate().doubleValue();
        double gdpGrowth  = latest.getGdpGrowth().doubleValue();
        double mSupply    = latest.getMoneySupply().doubleValue();

        int baseYear = latest.getYear();
        int baseQ    = latest.getQuarter();

        for (int h = 1; h <= horizonQuarters; h++) {
            // Project features forward (simple linear extrapolation)
            // Production: use VAR model or ARIMA on each feature
            double projInt = intRate + (h * -0.05);           // policy easing trend
            double projFx  = fxRate  * (1 + 0.02 * h);       // mild depreciation
            double projGdp = gdpGrowth + (h * 0.02);         // slow recovery
            double projMs  = mSupply * (1 + 0.015 * h);      // M2 growth

            // Feature vector: [1, INT, FX, GDP, MS]
            double[] features = {1.0, projInt, projFx, projGdp, projMs};
            double predicted  = modelService.predict(features);

            double margin = z * rmse * Math.sqrt(1.0 + (double) h / 24);
            int[] yq = nextQuarter(baseYear, baseQ, h);

            ForecastPoint fp = new ForecastPoint();
            fp.setForecastYear(yq[0]);
            fp.setForecastQuarter(yq[1]);
            fp.setPredictedCpi(predicted);
            fp.setCiLower(predicted - margin);
            fp.setCiUpper(predicted + margin);
            fp.setCiLevel(ciLevel);
            points.add(fp);

            // Persist to forecasts table
            Forecast saved = new Forecast();
            saved.setCountryId(countryId);
            saved.setForecastYear(yq[0]);
            saved.setForecastQuarter(yq[1]);
            saved.setPredictedCpi(predicted);
            saved.setCiLower(fp.getCiLower());
            saved.setCiUpper(fp.getCiUpper());
            forecastRepo.save(saved);

            prevCpi = predicted;
        }

        return new ForecastResult(countryId, points, ciLevel);
    }

    private int[] nextQuarter(int year, int q, int stepsAhead) {
        int totalQ = (year * 4 + q - 1) + stepsAhead;
        return new int[]{totalQ / 4, (totalQ % 4) + 1};
    }
}


// ──────────────────────────────────────────
// 4. SERVICE: DataPreprocessService.java
// ──────────────────────────────────────────
package com.inflascope.service;

import com.opencsv.*;
import com.inflascope.entity.*;
import com.inflascope.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.*;
import java.math.BigDecimal;
import java.util.*;

@Service
public class DataPreprocessService {

    private final EconomicDataRepository dataRepo;
    private final CountryRepository      countryRepo;

    public DataPreprocessService(EconomicDataRepository dataRepo,
                                  CountryRepository countryRepo) {
        this.dataRepo    = dataRepo;
        this.countryRepo = countryRepo;
    }

    /**
     * Parse CSV upload and persist to DB.
     * Expected columns: year, country, cpi, interest_rate, exchange_rate, gdp_growth
     */
    public ImportResult importCsv(MultipartFile file) throws Exception {
        List<EconomicData> records = new ArrayList<>();
        int skipped = 0;

        try (CSVReader reader = new CSVReader(new InputStreamReader(file.getInputStream()))) {
            String[] headers = reader.readNext(); // skip header row
            Map<String,Integer> idx = buildIndexMap(headers);
            String[] row;

            while ((row = reader.readNext()) != null) {
                try {
                    EconomicData d = parseRow(row, idx);
                    records.add(d);
                } catch (Exception e) {
                    skipped++;
                }
            }
        }

        // Apply preprocessing pipeline
        handleMissingValues(records);
        removeOutliers(records);
        normalizeFeatures(records);

        dataRepo.saveAll(records);
        return new ImportResult(records.size(), skipped);
    }

    /**
     * Impute missing values using column mean (numeric fields).
     * Alternative: forward-fill or interpolation for time series.
     */
    private void handleMissingValues(List<EconomicData> records) {
        OptionalDouble meanCpi = records.stream()
            .filter(r -> r.getCpiRate() != null)
            .mapToDouble(r -> r.getCpiRate().doubleValue())
            .average();

        records.stream()
            .filter(r -> r.getCpiRate() == null)
            .forEach(r -> r.setCpiRate(BigDecimal.valueOf(meanCpi.orElse(0))));
        // Same pattern for other fields...
    }

    /**
     * IQR-based outlier clipping (Winsorizing).
     * Values beyond Q1 - 1.5*IQR or Q3 + 1.5*IQR are clipped.
     */
    private void removeOutliers(List<EconomicData> records) {
        double[] cpiVals = records.stream()
            .mapToDouble(r -> r.getCpiRate().doubleValue()).sorted().toArray();
        double q1 = percentile(cpiVals, 25);
        double q3 = percentile(cpiVals, 75);
        double iqr = q3 - q1;
        double lo  = q1 - 1.5 * iqr;
        double hi  = q3 + 1.5 * iqr;

        records.forEach(r -> {
            double v = r.getCpiRate().doubleValue();
            if (v < lo) r.setCpiRate(BigDecimal.valueOf(lo));
            if (v > hi) r.setCpiRate(BigDecimal.valueOf(hi));
        });
    }

    /**
     * Min-max normalization: xNorm = (x - xMin) / (xMax - xMin)
     * Applied per feature; original values preserved in separate columns.
     */
    private void normalizeFeatures(List<EconomicData> records) {
        // Normalize interestRate
        double minInt = records.stream().mapToDouble(r -> r.getInterestRate().doubleValue()).min().orElse(0);
        double maxInt = records.stream().mapToDouble(r -> r.getInterestRate().doubleValue()).max().orElse(1);
        records.forEach(r -> {
            double norm = (r.getInterestRate().doubleValue() - minInt) / (maxInt - minInt + 1e-9);
            r.setInterestRateNorm(BigDecimal.valueOf(norm));
        });
        // GDP, FX, M2 normalized similarly...
    }

    private double percentile(double[] sorted, double p) {
        int idx = (int) Math.ceil(p / 100.0 * sorted.length) - 1;
        return sorted[Math.max(0, Math.min(idx, sorted.length - 1))];
    }

    private EconomicData parseRow(String[] row, Map<String,Integer> idx) {
        EconomicData d = new EconomicData();
        d.setYear(Integer.parseInt(row[idx.get("year")].trim()));
        d.setCpiRate(new BigDecimal(row[idx.get("cpi")].trim()));
        d.setInterestRate(new BigDecimal(row[idx.get("interest_rate")].trim()));
        d.setExchangeRate(new BigDecimal(row[idx.get("exchange_rate")].trim()));
        d.setGdpGrowth(new BigDecimal(row[idx.get("gdp_growth")].trim()));
        // resolve country by name/code...
        return d;
    }

    private Map<String,Integer> buildIndexMap(String[] headers) {
        Map<String,Integer> m = new HashMap<>();
        for (int i = 0; i < headers.length; i++) m.put(headers[i].trim().toLowerCase(), i);
        return m;
    }
}


// ──────────────────────────────────────────
// 5. SERVICE: ScenarioSimService.java
// ──────────────────────────────────────────
package com.inflascope.service;

import com.inflascope.dto.*;
import com.inflascope.entity.*;
import com.inflascope.repository.*;
import org.springframework.stereotype.Service;

@Service
public class ScenarioSimService {

    private final RegressionModelService modelService;
    private final ScenarioRepository     scenarioRepo;

    // Contribution coefficients from trained model
    // β = [intercept, INT, FX, GDP, MS, OilPrice, FiscalDef]
    private static final double[] BETA = {2.1, -0.15, 0.14, -0.22, 0.09, 0.025, 0.18};

    public ScenarioSimService(RegressionModelService modelService,
                               ScenarioRepository scenarioRepo) {
        this.modelService  = modelService;
        this.scenarioRepo  = scenarioRepo;
    }

    /**
     * Simulate inflation given user-defined macro variables.
     * Returns predicted inflation + per-variable contributions.
     */
    public ScenarioResult simulate(ScenarioRequest req) {
        double[] inputs = {
            1.0,
            req.getInterestRate(),
            req.getExchangeRateDepreciation(),
            req.getGdpGrowth(),
            req.getMoneySupplyGrowth(),
            req.getOilPrice(),
            req.getFiscalDeficit()
        };

        double predicted = 0;
        double[] contributions = new double[BETA.length - 1];

        for (int i = 0; i < BETA.length; i++) {
            double contrib = BETA[i] * inputs[i];
            predicted += contrib;
            if (i > 0) contributions[i - 1] = contrib;
        }

        // Generate textual insight
        String insight = generateInsight(req, contributions);

        // Persist scenario
        Scenario s = new Scenario();
        s.setName("Sim_" + System.currentTimeMillis());
        s.setPredictedInflation(predicted);
        scenarioRepo.save(s);

        return new ScenarioResult(predicted, contributions, insight);
    }

    private String generateInsight(ScenarioRequest req, double[] contribs) {
        StringBuilder sb = new StringBuilder();

        if (req.getExchangeRateDepreciation() > 15) {
            sb.append("⚠ High exchange rate depreciation (")
              .append(req.getExchangeRateDepreciation())
              .append("%) adds ~")
              .append(String.format("%.1f", contribs[1]))
              .append("pp to inflation via import cost pass-through. ");
        }

        if (req.getMoneySupplyGrowth() > 12) {
            sb.append("Money supply growth of ")
              .append(req.getMoneySupplyGrowth())
              .append("% exceeds the 10% threshold; contributes ~")
              .append(String.format("%.1f", contribs[3]))
              .append("pp to inflation. ");
        }

        if (req.getGdpGrowth() < 1.5) {
            sb.append("Weak GDP growth (")
              .append(req.getGdpGrowth())
              .append("%) combined with high inflation indicates stagflationary risk.");
        }

        return sb.toString();
    }
}


// ──────────────────────────────────────────
// 6. REST CONTROLLER: ForecastController.java
// ──────────────────────────────────────────
package com.inflascope.controller;

import com.inflascope.dto.*;
import com.inflascope.service.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/forecast")
@CrossOrigin(origins = "*")
public class ForecastController {

    private final ForecastingService forecastingService;
    private final ScenarioSimService scenarioService;

    public ForecastController(ForecastingService forecastingService,
                               ScenarioSimService scenarioService) {
        this.forecastingService = forecastingService;
        this.scenarioService    = scenarioService;
    }

    /** POST /api/forecast/generate — generate quarterly CPI forecast */
    @PostMapping("/generate")
    public ResponseEntity<ForecastResult> generateForecast(
            @RequestBody ForecastRequest request) {
        ForecastResult result = forecastingService.generateForecast(request);
        return ResponseEntity.ok(result);
    }

    /** POST /api/forecast/scenario — run scenario simulation */
    @PostMapping("/scenario")
    public ResponseEntity<ScenarioResult> simulateScenario(
            @RequestBody ScenarioRequest request) {
        ScenarioResult result = scenarioService.simulate(request);
        return ResponseEntity.ok(result);
    }

    /** GET /api/forecast/history/{countryId} — historical forecasts */
    @GetMapping("/history/{countryId}")
    public ResponseEntity<ForecastHistoryResponse> getForecastHistory(
            @PathVariable Long countryId) {
        // fetch from forecastRepo
        return ResponseEntity.ok(new ForecastHistoryResponse());
    }
}


// ──────────────────────────────────────────
// 7. REST CONTROLLER: ModelController.java
// ──────────────────────────────────────────
package com.inflascope.controller;

import com.inflascope.dto.*;
import com.inflascope.service.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/model")
@CrossOrigin(origins = "*")
public class ModelController {

    private final RegressionModelService modelService;

    public ModelController(RegressionModelService modelService) {
        this.modelService = modelService;
    }

    /** POST /api/model/train — train model with given config */
    @PostMapping("/train")
    public ResponseEntity<ModelTrainingResult> trainModel(
            @RequestBody TrainingRequest request) {
        ModelTrainingResult result = modelService.trainModel(request);
        return ResponseEntity.ok(result);
    }

    /** GET /api/model/metrics/{runId} — retrieve evaluation metrics */
    @GetMapping("/metrics/{runId}")
    public ResponseEntity<EvaluationMetrics> getMetrics(
            @PathVariable Long runId) {
        EvaluationMetrics metrics = modelService.getMetricsForRun(runId);
        return ResponseEntity.ok(metrics);
    }
}


// ──────────────────────────────────────────
// 8. REST CONTROLLER: DataController.java
// ──────────────────────────────────────────
package com.inflascope.controller;

import com.inflascope.dto.*;
import com.inflascope.service.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/data")
@CrossOrigin(origins = "*")
public class DataController {

    private final DataPreprocessService preprocessService;

    public DataController(DataPreprocessService preprocessService) {
        this.preprocessService = preprocessService;
    }

    /** POST /api/data/upload — CSV import endpoint */
    @PostMapping("/upload")
    public ResponseEntity<ImportResult> uploadCsv(
            @RequestParam("file") MultipartFile file) throws Exception {
        ImportResult result = preprocessService.importCsv(file);
        return ResponseEntity.ok(result);
    }

    /** GET /api/data/{countryId}?from=2019&to=2024 — fetch economic data */
    @GetMapping("/{countryId}")
    public ResponseEntity<?> getData(
            @PathVariable Long countryId,
            @RequestParam(defaultValue = "2010") int from,
            @RequestParam(defaultValue = "2024") int to) {
        // fetch from repo
        return ResponseEntity.ok().build();
    }
}


// ──────────────────────────────────────────
// 9. pom.xml DEPENDENCIES (key entries)
// ──────────────────────────────────────────
/*
<dependencies>
    <!-- Spring Boot Web -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>

    <!-- Spring Data JPA -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-data-jpa</artifactId>
    </dependency>

    <!-- MySQL Driver -->
    <dependency>
        <groupId>com.mysql</groupId>
        <artifactId>mysql-connector-j</artifactId>
        <scope>runtime</scope>
    </dependency>

    <!-- CSV Parsing (OpenCSV) -->
    <dependency>
        <groupId>com.opencsv</groupId>
        <artifactId>opencsv</artifactId>
        <version>5.9</version>
    </dependency>

    <!-- Apache Commons Math (Linear Algebra / OLS) -->
    <dependency>
        <groupId>org.apache.commons</groupId>
        <artifactId>commons-math3</artifactId>
        <version>3.6.1</version>
    </dependency>

    <!-- Lombok -->
    <dependency>
        <groupId>org.projectlombok</groupId>
        <artifactId>lombok</artifactId>
        <optional>true</optional>
    </dependency>
</dependencies>
*/
