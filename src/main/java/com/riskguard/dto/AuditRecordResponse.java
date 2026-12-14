package com.riskguard.dto;

import com.riskguard.entity.AuditRecord;

import java.time.LocalDateTime;

public record AuditRecordResponse(Long id, String action, String performedBy, Long entityId,
                                  String details, String ipAddress, LocalDateTime timestamp) {

    public static AuditRecordResponse fromEntity(AuditRecord record) {
        return new AuditRecordResponse(
                record.getId(),
                record.getAction(),
                record.getPerformedBy().getUsername(),
                record.getEntity() == null ? null : record.getEntity().getId(),
                record.getDetails(),
                record.getIpAddress(),
                record.getTimestamp());
    }
}
