package com.studymate.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "resource_reports", uniqueConstraints =
    @UniqueConstraint(name = "uk_resource_reporter", columnNames = {"resource_id", "reported_by_id"}))
public class ResourceReport {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resource_id", nullable = false)
    private Resource resource;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reported_by_id", nullable = false)
    private User reportedBy;
    @Column(nullable = false, length = 1000)
    private String reason;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ResourceReportStatus status = ResourceReportStatus.OPEN;
    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected ResourceReport() {}
    public ResourceReport(Resource resource, User reportedBy, String reason) {
        this.resource = resource;
        this.reportedBy = reportedBy;
        this.reason = reason;
    }
    public Long getId() { return id; }
    public Resource getResource() { return resource; }
    public User getReportedBy() { return reportedBy; }
    public String getReason() { return reason; }
    public ResourceReportStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setStatus(ResourceReportStatus status) { this.status = status; }
}
