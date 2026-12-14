package com.studymate.controller;

import com.studymate.repository.UserRepository;
import com.studymate.service.ResourceService;
import com.studymate.service.AuditLogService;
import com.studymate.model.Role;
import com.studymate.model.User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final ResourceService resources;
    private final UserRepository users;
    private final AuditLogService audit;
    public AdminController(ResourceService resources, UserRepository users, AuditLogService audit) {
        this.resources = resources; this.users = users; this.audit = audit;
    }
    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Long> stats() {
        return Map.of("totalResources", resources.count(), "totalUsers", resources.countUsers());
    }
    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public Object users() {
        return users.findAll().stream().map(u -> Map.of(
            "id", u.getId(), "name", u.getName(), "email", u.getEmail(),
            "role", u.getRole().name(), "createdAt", u.getCreatedAt())).toList();
    }

    @GetMapping("/audit-log")
    @PreAuthorize("hasRole('ADMIN')")
    public Object auditLog() { return audit.recent(); }

    @PatchMapping("/users/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> updateRole(@PathVariable Long id, @Valid @RequestBody RoleUpdate request,
            Authentication authentication) {
        User user = users.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        if (user.getEmail().equalsIgnoreCase(authentication.getName()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot change your own role");
        user.setRole(request.role());
        User updated = users.save(user);
        audit.record(authentication, "ROLE_CHANGED", "USER", updated.getId(),
            "Changed role for " + updated.getEmail() + " to " + updated.getRole().name());
        return Map.of("id", updated.getId(), "name", updated.getName(), "email", updated.getEmail(),
            "role", updated.getRole().name(), "createdAt", updated.getCreatedAt());
    }

    public record RoleUpdate(@NotNull Role role) {}
}
