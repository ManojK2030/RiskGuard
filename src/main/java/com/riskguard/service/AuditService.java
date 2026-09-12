package com.riskguard.service;

import com.riskguard.audit.AuditRecordBuilder;
import com.riskguard.entity.AuditRecord;
import com.riskguard.entity.RiskEntity;
import com.riskguard.entity.User;
import com.riskguard.repository.AuditRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditRecordRepository auditRecordRepository;

    public void log(String action, User performedBy, RiskEntity entity, String details, String ipAddress) {
        AuditRecord record = new AuditRecordBuilder()
                .action(action)
                .performedBy(performedBy)
                .entity(entity)
                .details(details)
                .ipAddress(ipAddress)
                .build();
        auditRecordRepository.save(record);
    }
}