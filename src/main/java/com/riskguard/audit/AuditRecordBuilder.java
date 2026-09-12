package com.riskguard.audit;

import com.riskguard.entity.AuditRecord;
import com.riskguard.entity.RiskEntity;
import com.riskguard.entity.User;

import java.time.LocalDateTime;

public class AuditRecordBuilder {

    private String action;
    private User performedBy;
    private RiskEntity entity;
    private String details;
    private String ipAddress;

    public AuditRecordBuilder action(String action) {
        this.action = action;
        return this;
    }

    public AuditRecordBuilder performedBy(User user) {
        this.performedBy = user;
        return this;
    }

    public AuditRecordBuilder entity(RiskEntity entity) {
        this.entity = entity;
        return this;
    }

    public AuditRecordBuilder details(String details) {
        this.details = details;
        return this;
    }

    public AuditRecordBuilder ipAddress(String ipAddress) {
        this.ipAddress = ipAddress;
        return this;
    }

    public AuditRecord build() {
        // Domain validation the builder enforces - Lombok's generic builder
        // can't do this. This is the actual justification for hand-writing it.
        if (action == null || action.isBlank()) {
            throw new IllegalStateException("AuditRecord requires an action");
        }
        if (performedBy == null) {
            throw new IllegalStateException("AuditRecord requires performedBy");
        }
        return AuditRecord.builder()
                .action(action)
                .performedBy(performedBy)
                .entity(entity)          // nullable - fine per schema
                .details(details)
                .ipAddress(ipAddress)
                .timestamp(LocalDateTime.now())
                .build();
    }
}