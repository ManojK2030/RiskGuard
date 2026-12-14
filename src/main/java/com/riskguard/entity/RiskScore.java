package com.riskguard.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "risk_scores", indexes = @Index(name = "idx_risk_scores_entity", columnList = "risk_entity_id"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RiskScore {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Many scores can belong to one risk entity (an entity can be re-scored)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "risk_entity_id", nullable = false)
    private RiskEntity riskEntity;

    @Column(name = "strategy_used", nullable = false, length = 50)
    private String strategyUsed;

    @Column(nullable = false)
    private Integer score;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_level", nullable = false, length = 20)
    private RiskLevel riskLevel;

    @Column(name = "scored_at", updatable = false)
    private LocalDateTime scoredAt;

    @PrePersist
    protected void onCreate() {
        this.scoredAt = LocalDateTime.now();
    }

    public enum RiskLevel {
        LOW, MEDIUM, HIGH, CRITICAL
    }
}