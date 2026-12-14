package com.riskguard.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "risk_entities", indexes = {
        @Index(name = "idx_risk_entities_status", columnList = "status"),
        @Index(name = "idx_risk_entities_submitted_by", columnList = "submitted_by"),
        @Index(name = "idx_risk_entities_source_created", columnList = "source_account, created_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RiskEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "entity_type", nullable = false, length = 20)
    private EntityType entityType;

    @Column(name = "reference_id", length = 100)
    private String referenceId;

    @Column(precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(length = 10)
    private String currency;

    @Column(name = "source_account", length = 50)
    private String sourceAccount;

    @Column(name = "destination_account", length = 50)
    private String destinationAccount;

    // This is the foreign key relationship.
    // "Many risk entities can be submitted by one user."
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submitted_by", nullable = false)
    private User submittedBy;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private Status status = Status.PENDING;

    // Soft delete: the row stays for the audit trail (audit_records keeps a
    // foreign key to it) but is hidden from every read endpoint.
    @Column(nullable = false)
    @Builder.Default
    private boolean deleted = false;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public enum EntityType {
        TRANSACTION, CUSTOMER, APPLICATION
    }

    public enum Status {
        PENDING, SCORED, FLAGGED, CLEARED
    }
}