package com.studymate.controller;

import com.studymate.dto.ResourceResponse;
import com.studymate.service.ModerationService;
import com.studymate.service.AuditLogService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/moderation")
@PreAuthorize("hasRole('ADMIN')")
public class ModerationController {
    private final ModerationService service;
    private final AuditLogService audit;
    public ModerationController(ModerationService service, AuditLogService audit) {
        this.service = service; this.audit = audit;
    }

    @GetMapping("/reports")
    public List<ModerationService.ReportView> reports() { return service.openReports(); }

    @PatchMapping("/reports/{id}/dismiss")
    public ResponseEntity<Void> dismiss(@PathVariable Long id, Authentication auth) {
        service.dismiss(id);
        audit.record(auth, "REPORT_DISMISSED", "REPORT", id, "Dismissed resource report " + id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/reports/{id}/hide")
    public ResponseEntity<Void> hide(@PathVariable Long id, Authentication auth) {
        service.hide(id);
        audit.record(auth, "RESOURCE_HIDDEN", "REPORT", id, "Hid resource from report " + id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/resources/{id}/restore")
    public ResponseEntity<Void> restore(@PathVariable Long id, Authentication auth) {
        service.restore(id);
        audit.record(auth, "RESOURCE_RESTORED", "RESOURCE", id, "Restored resource " + id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/resources")
    public List<ResourceResponse> resources(Authentication auth) {
        return service.resources(auth);
    }

    @PatchMapping("/resources/{id}/hide")
    public ResponseEntity<Void> hideResource(@PathVariable Long id, Authentication auth) {
        service.hideResource(id);
        audit.record(auth, "RESOURCE_HIDDEN", "RESOURCE", id, "Hid resource " + id);
        return ResponseEntity.noContent().build();
    }
}
