package com.ledgerbank.web;

import com.ledgerbank.repository.AuditLogRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/audit-logs")
public class AuditController {
    private final AuditLogRepository repo;
    public AuditController(AuditLogRepository repo) { this.repo = repo; }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SUPPORT','OPS_MANAGER')")
    public List<Map<String, Object>> list() {
        return repo.findTop100ByOrderByCreatedAtDesc().stream()
                .map(a -> Map.<String, Object>of(
                        "actorEmail", a.getActorEmail(),
                        "action", a.getAction(),
                        "entityType", a.getEntityType(),
                        "entityId", a.getEntityId(),
                        "detail", a.getDetail() == null ? "" : a.getDetail(),
                        "createdAt", a.getCreatedAt().toString()
                )).toList();
    }
}
