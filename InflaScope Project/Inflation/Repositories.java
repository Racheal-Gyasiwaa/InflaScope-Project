// ═══════════════════════════════════════════════════════════════
//  File: src/main/java/com/inflascope/repository/CountryRepository.java
// ═══════════════════════════════════════════════════════════════
package com.inflascope.repository;

import com.inflascope.entity.Country;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface CountryRepository extends JpaRepository<Country, Long> {
    Optional<Country> findByCode(String code);
    Optional<Country> findByName(String name);
}


// ═══════════════════════════════════════════════════════════════
//  File: src/main/java/com/inflascope/repository/EconomicDataRepository.java
// ═══════════════════════════════════════════════════════════════
package com.inflascope.repository;

import com.inflascope.entity.EconomicData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface EconomicDataRepository extends JpaRepository<EconomicData, Long> {

    // Find data for a country within a year range (used by training)
    @Query("SELECT e FROM EconomicData e WHERE e.country.id = :countryId " +
           "AND e.year BETWEEN :fromYear AND :toYear ORDER BY e.year, e.quarter")
    List<EconomicData> findByCountryAndYearBetween(
        @Param("countryId") Long countryId,
        @Param("fromYear")  int fromYear,
        @Param("toYear")    int toYear);

    // Get latest data point for a country (for forecasting baseline)
    Optional<EconomicData> findTopByCountryIdOrderByYearDescQuarterDesc(Long countryId);

    // All data for a country
    List<EconomicData> findByCountryIdOrderByYearAscQuarterAsc(Long countryId);
}


// ═══════════════════════════════════════════════════════════════
//  File: src/main/java/com/inflascope/repository/ModelRunRepository.java
// ═══════════════════════════════════════════════════════════════
package com.inflascope.repository;

import com.inflascope.entity.ModelRun;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ModelRunRepository extends JpaRepository<ModelRun, Long> {
    List<ModelRun> findByStatusOrderByRunAtDesc(String status);
}


// ═══════════════════════════════════════════════════════════════
//  File: src/main/java/com/inflascope/repository/ForecastRepository.java
// ═══════════════════════════════════════════════════════════════
package com.inflascope.repository;

import com.inflascope.entity.Forecast;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ForecastRepository extends JpaRepository<Forecast, Long> {
    List<Forecast> findByCountryIdOrderByForecastYearAscForecastQAsc(Long countryId);
}


// ═══════════════════════════════════════════════════════════════
//  File: src/main/java/com/inflascope/repository/ScenarioRepository.java
// ═══════════════════════════════════════════════════════════════
package com.inflascope.repository;

import com.inflascope.entity.Scenario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ScenarioRepository extends JpaRepository<Scenario, Long> {
}
