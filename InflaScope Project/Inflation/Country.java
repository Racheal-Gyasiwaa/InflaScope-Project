// ═══════════════════════════════════════════════════════════════
//  File: src/main/java/com/inflascope/entity/Country.java
// ═══════════════════════════════════════════════════════════════
package com.inflascope.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "countries")
public class Country {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 3)
    private String code;           // ISO alpha-3 e.g. NGA, GHA

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 60)
    private String region;

    @Column(nullable = false, length = 3)
    private String currency;       // ISO 4217 e.g. NGN, GHS

    @Column(name = "is_emerging", nullable = false)
    private boolean isEmerging = true;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    // ── Getters & Setters ──
    public Long getId()                       { return id; }
    public void setId(Long id)                { this.id = id; }
    public String getCode()                   { return code; }
    public void setCode(String code)          { this.code = code; }
    public String getName()                   { return name; }
    public void setName(String name)          { this.name = name; }
    public String getRegion()                 { return region; }
    public void setRegion(String region)      { this.region = region; }
    public String getCurrency()               { return currency; }
    public void setCurrency(String currency)  { this.currency = currency; }
    public boolean isEmerging()               { return isEmerging; }
    public void setEmerging(boolean e)        { this.isEmerging = e; }
    public LocalDateTime getCreatedAt()       { return createdAt; }
}
