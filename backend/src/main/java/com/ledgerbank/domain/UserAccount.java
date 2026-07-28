package com.ledgerbank.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users")
public class UserAccount {
    @Id private String id = UUID.randomUUID().toString();
    @Column(unique = true, nullable = false) private String email;
    private String fullName;
    private String passwordHash;
    @Enumerated(EnumType.STRING) private UserRole role;
    private boolean active = true;
    private Instant createdAt = Instant.now();
    public String getId() { return id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public UserRole getRole() { return role; }
    public void setRole(UserRole role) { this.role = role; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
}
