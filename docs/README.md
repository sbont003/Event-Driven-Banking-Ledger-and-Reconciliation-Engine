# Architecture notes

MVP is a **modular monolith** (Account + Transaction + Ledger + Reconciliation in one Spring Boot service).

Kafka / Debezium / Redis are deferred until the core ledger is proven. Outbox rows are still written in the same DB transaction as postings.
