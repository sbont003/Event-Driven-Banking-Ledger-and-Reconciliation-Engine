package com.ledgerbank.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ledgerbank.domain.OutboxEvent;
import com.ledgerbank.repository.OutboxEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

@Service
public class OutboxService {
    private final OutboxEventRepository repo;
    private final ObjectMapper mapper;

    public OutboxService(OutboxEventRepository repo, ObjectMapper mapper) {
        this.repo = repo;
        this.mapper = mapper;
    }

    @Transactional
    public OutboxEvent enqueue(String aggregateType, String aggregateId, String eventType, Map<String, Object> payload) {
        try {
            OutboxEvent e = new OutboxEvent();
            e.setAggregateType(aggregateType);
            e.setAggregateId(aggregateId);
            e.setEventType(eventType);
            e.setPayload(mapper.writeValueAsString(payload));
            // MVP: mark published immediately (Kafka/Debezium deferred)
            e.setPublishedAt(Instant.now());
            return repo.save(e);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize outbox payload", ex);
        }
    }
}
