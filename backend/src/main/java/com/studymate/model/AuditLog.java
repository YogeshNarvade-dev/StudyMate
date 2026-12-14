package com.studymate.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs", indexes = @Index(name = "idx_audit_created_at", columnList = "created_at"))
public class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 150)
    private String actorEmail;
    @Column(nullable = false, length = 20)
    private String actorRole;
    @Column(nullable = false, length = 60)
    private String action;
    @Column(nullable = false, length = 60)
    private String targetType;
    @Column(length = 80)
    private String targetId;
    @Column(nullable = false, length = 500)
    private String description;
    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected AuditLog() {}
    public AuditLog(String actorEmail, String actorRole, String action, String targetType,
            String targetId, String description) {
        this.actorEmail = actorEmail; this.actorRole = actorRole; this.action = action;
        this.targetType = targetType; this.targetId = targetId; this.description = description;
    }
    public Long getId() { return id; }
    public String getActorEmail() { return actorEmail; }
    public String getActorRole() { return actorRole; }
    public String getAction() { return action; }
    public String getTargetType() { return targetType; }
    public String getTargetId() { return targetId; }
    public String getDescription() { return description; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
