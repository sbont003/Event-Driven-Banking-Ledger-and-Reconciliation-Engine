package com.ledgerbank.service;

import com.ledgerbank.domain.AuditLog;
import com.ledgerbank.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {
    private final AuditLogRepository repo;
    public AuditService(AuditLogRepository repo) { this.repo = repo; }

    @Transactional
    public void record(String actor, String action, String entityType, String entityId, String detail) {
        AuditLog log = new AuditLog();
        log.setActorEmail(actor == null ? "system" : actor);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetail(detail);
        log.setCorrelationId(java.util.UUID.randomUUID().toString());
        repo.save(log);
    }
}
