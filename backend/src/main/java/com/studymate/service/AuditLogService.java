package com.studymate.service;

import com.studymate.model.AuditLog;
import com.studymate.repository.AuditLogRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class AuditLogService {
    private final AuditLogRepository logs;
    public AuditLogService(AuditLogRepository logs) { this.logs = logs; }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Authentication actor, String action, String targetType, Object targetId, String description) {
        String role = actor.getAuthorities().stream().map(GrantedAuthority::getAuthority)
            .filter(value -> value.startsWith("ROLE_")).map(value -> value.substring(5)).findFirst().orElse("UNKNOWN");
        logs.save(new AuditLog(actor.getName(), role, action, targetType,
            targetId == null ? null : targetId.toString(), description));
    }

    @Transactional(readOnly = true)
    public List<AuditLog> recent() { return logs.findTop200ByOrderByCreatedAtDesc(); }
}
