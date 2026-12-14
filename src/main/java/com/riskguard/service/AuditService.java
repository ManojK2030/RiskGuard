package com.riskguard.service;

import com.riskguard.audit.AuditRecordBuilder;
import com.riskguard.dto.AuditRecordResponse;
import com.riskguard.dto.PageResponse;
import com.riskguard.entity.AuditRecord;
import com.riskguard.entity.RiskEntity;
import com.riskguard.entity.User;
import com.riskguard.repository.AuditRecordRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditRecordRepository auditRecordRepository;

    /**
     * Joins the caller's transaction, so an audit row is only committed if the
     * business change it describes is committed too.
     */
    @Transactional
    public void log(String action, User performedBy, RiskEntity entity, String details) {
        AuditRecord record = new AuditRecordBuilder()
                .action(action)
                .performedBy(performedBy)
                .entity(entity)
                .details(details)
                .ipAddress(currentClientIp())
                .build();
        auditRecordRepository.save(record);
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditRecordResponse> getAll(Pageable pageable) {
        return PageResponse.from(auditRecordRepository.findAllBy(pageable), AuditRecordResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public List<AuditRecordResponse> getForEntity(Long entityId) {
        return auditRecordRepository.findByEntityIdOrderByTimestampDesc(entityId).stream()
                .map(AuditRecordResponse::fromEntity)
                .toList();
    }

    // IP of the HTTP request being handled, or null outside a web request.
    private String currentClientIp() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest request = attrs.getRequest();
            return request.getRemoteAddr();
        }
        return null;
    }
}
