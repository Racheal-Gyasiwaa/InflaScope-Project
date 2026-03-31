// ═══════════════════════════════════════════════════════════════
//  File: src/main/java/com/inflascope/entity/EconomicData.java
// ═══════════════════════════════════════════════════════════════
package com.inflascope.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "economic_data",
    uniqueConstraints = @UniqueConstraint(columnNames = {"country_id","year","quarter"}))
public class EconomicData {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "country_id", nullable = false)
    private Country country;

    @Column(nullable = false)
    private int year;

    @Column(nullable = false)
    private int quarter;

    @Column(name = "cpi_rate", precision = 7, scale = 3)
    private BigDecimal cpiRate;

    @Column(name = "interest_rate", precision = 6, scale = 3)
    private BigDecimal interestRate;

    @Column(name = "exchange_rate", precision = 14, scale = 4)
    private BigDecimal exchangeRate;

    @Column(name = "gdp_growth", precision = 6, scale = 3)
    private BigDecimal gdpGrowth;

    @Column(name = "money_supply", precision = 20, scale = 2)
    private BigDecimal moneySupply;

    @Column(name = "fiscal_deficit_pct", precision = 5, scale = 2)
    private BigDecimal fiscalDeficitPct;

    @Column(name = "oil_price_usd", precision = 8, scale = 2)
    private BigDecimal oilPriceUsd;

    // Normalized columns (for ML pipeline)
    @Column(name = "cpi_norm",      precision = 8, scale = 6)
    private BigDecimal cpiNorm;
    @Column(name = "interest_norm", precision = 8, scale = 6)
    private BigDecimal interestNorm;
    @Column(name = "fx_norm",       precision = 8, scale = 6)
    private BigDecimal fxNorm;
    @Column(name = "gdp_norm",      precision = 8, scale = 6)
    private BigDecimal gdpNorm;
    @Column(name = "ms_norm",       precision = 8, scale = 6)
    private BigDecimal msNorm;

    @Column(name = "data_source")
    private String dataSource = "World Bank";

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void onUpdate() { this.updatedAt = LocalDateTime.now(); }

    // ── Getters & Setters ──
    public Long getId()                                { return id; }
    public Country getCountry()                        { return country; }
    public void setCountry(Country c)                  { this.country = c; }
    public int getYear()                               { return year; }
    public void setYear(int year)                      { this.year = year; }
    public int getQuarter()                            { return quarter; }
    public void setQuarter(int q)                      { this.quarter = q; }
    public BigDecimal getCpiRate()                     { return cpiRate; }
    public void setCpiRate(BigDecimal v)               { this.cpiRate = v; }
    public BigDecimal getInterestRate()                { return interestRate; }
    public void setInterestRate(BigDecimal v)          { this.interestRate = v; }
    public void setInterestRateNorm(BigDecimal v)      { this.interestNorm = v; }
    public BigDecimal getExchangeRate()                { return exchangeRate; }
    public void setExchangeRate(BigDecimal v)          { this.exchangeRate = v; }
    public BigDecimal getGdpGrowth()                   { return gdpGrowth; }
    public void setGdpGrowth(BigDecimal v)             { this.gdpGrowth = v; }
    public BigDecimal getMoneySupply()                 { return moneySupply; }
    public void setMoneySupply(BigDecimal v)           { this.moneySupply = v; }
    public BigDecimal getFiscalDeficitPct()            { return fiscalDeficitPct; }
    public void setFiscalDeficitPct(BigDecimal v)      { this.fiscalDeficitPct = v; }
    public BigDecimal getOilPriceUsd()                 { return oilPriceUsd; }
    public void setOilPriceUsd(BigDecimal v)           { this.oilPriceUsd = v; }
    public String getDataSource()                      { return dataSource; }
    public void setDataSource(String s)                { this.dataSource = s; }
    public LocalDateTime getCreatedAt()                { return createdAt; }
}
