package com.studymate.service;

import com.studymate.dto.ResourceResponse;
import com.studymate.model.*;
import com.studymate.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ModerationService {
    private final ResourceRepository resources;
    private final ResourceReportRepository reports;
    private final UserRepository users;
    private final ResourceService resourceService;

    public ModerationService(ResourceRepository resources, ResourceReportRepository reports,
            UserRepository users, ResourceService resourceService) {
        this.resources = resources;
        this.reports = reports;
        this.users = users;
        this.resourceService = resourceService;
    }

    @Transactional
    public void report(Long resourceId, String reason, Authentication auth) {
        User reporter = users.findByEmailIgnoreCase(auth.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        Resource resource = resourceService.getVisibleEntity(resourceId, auth);
        if (reports.existsByResource_IdAndReportedBy_Id(resourceId, reporter.getId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already reported this resource");
        reports.save(new ResourceReport(resource, reporter, reason.trim()));
    }

    public List<ReportView> openReports() {
        return reports.findAllByStatusOrderByCreatedAtAsc(ResourceReportStatus.OPEN).stream()
            .map(report -> new ReportView(report.getId(), report.getResource().getId(),
                report.getResource().getTitle(), report.getReason(), report.getCreatedAt())).toList();
    }

    public List<ResourceResponse> resources(Authentication auth) {
        return resourceService.search(null, null, null, null, null, null, auth);
    }

    @Transactional
    public void dismiss(Long reportId) {
        ResourceReport report = getReport(reportId);
        report.setStatus(ResourceReportStatus.DISMISSED);
        reports.save(report);
    }

    @Transactional
    public void hide(Long reportId) {
        ResourceReport report = getReport(reportId);
        Resource resource = report.getResource();
        resource.setHidden(true);
        report.setStatus(ResourceReportStatus.HIDDEN);
        resources.save(resource);
        reports.save(report);
    }

    @Transactional
    public void restore(Long resourceId) {
        Resource resource = resources.findById(resourceId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Resource not found"));
        resource.setHidden(false);
        resources.save(resource);
    }

    @Transactional
    public void hideResource(Long resourceId) {
        Resource resource = resources.findById(resourceId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Resource not found"));
        resource.setHidden(true);
        resources.save(resource);
    }

    private ResourceReport getReport(Long id) {
        ResourceReport report = reports.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found"));
        if (report.getStatus() != ResourceReportStatus.OPEN)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This report has already been reviewed");
        return report;
    }

    public record ReportView(Long id, Long resourceId, String resourceTitle, String reason,
            java.time.LocalDateTime createdAt) {}
}
