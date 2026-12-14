package com.studymate.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "account_tokens", indexes = @Index(name = "idx_account_token_user_purpose", columnList = "user_id,purpose"))
public class AccountToken {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AccountTokenPurpose purpose;
    @Column(nullable = false)
    private LocalDateTime expiresAt;

    protected AccountToken() {}
    public AccountToken(String tokenHash, User user, AccountTokenPurpose purpose, LocalDateTime expiresAt) {
        this.tokenHash = tokenHash; this.user = user; this.purpose = purpose; this.expiresAt = expiresAt;
    }
    public Long getId() { return id; }
    public String getTokenHash() { return tokenHash; }
    public User getUser() { return user; }
    public AccountTokenPurpose getPurpose() { return purpose; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
}
