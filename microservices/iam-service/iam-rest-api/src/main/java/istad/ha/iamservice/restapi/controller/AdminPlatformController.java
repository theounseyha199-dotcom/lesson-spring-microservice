package istad.ha.iamservice.restapi.controller;

import java.util.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import istad.ha.iamservice.application.port.IamPlatformPort;
import istad.ha.iamservice.application.result.IamPlatformModels.*;
import istad.ha.iamservice.application.result.PageResult;
import istad.ha.iamservice.restapi.dto.Requests;

@RestController
@RequiredArgsConstructor
public class AdminPlatformController {
    private final IamPlatformPort platform;

    public record ReviewNote(@Size(max = 500) String reviewNote) implements Requests.Strict {
    }

    public record PolicyUpdate(@Min(5) @Max(1440) int sessionMinutes,
                               @Min(1) @Max(60) int accessMinutes,
                               @Min(5) @Max(43200) int refreshMinutes,
                               @Min(8) @Max(64) int passwordMinimum,
                               boolean requireNumber,
                               boolean requireUppercase,
                               boolean requireConsent) implements Requests.Strict {
    }

    @GetMapping("/api/admin/overview")
    @PreAuthorize("hasAuthority('user:read')")
    public AdminOverviewResult overview() {
        return platform.getAdminOverview();
    }

    @GetMapping("/api/admin/deactivation-requests")
    @PreAuthorize("hasAuthority('user:read')")
    public List<DeactivationRequestResult> deactivationRequests(
            @RequestParam(name = "status", required = false) String status) {
        return platform.listDeactivationRequests(status);
    }

    @PostMapping("/api/admin/deactivation-requests/{subject}/approve")
    @PreAuthorize("hasAuthority('user:update')")
    public DeactivationRequestResult approveDeactivation(@PathVariable("subject") UUID subject,
                                                         @RequestBody(required = false) @Valid ReviewNote note,
                                                         @AuthenticationPrincipal Jwt jwt,
                                                         HttpServletRequest http) {
        var result = platform.reviewDeactivationRequest(subject, UUID.fromString(jwt.getSubject()), true,
                note == null ? null : note.reviewNote());
        platform.recordActivity(jwt.getSubject(), "DEACTIVATION_APPROVED", true, ip(http), http.getHeader("User-Agent"), subject.toString());
        return result;
    }

    @PostMapping("/api/admin/deactivation-requests/{subject}/reject")
    @PreAuthorize("hasAuthority('user:update')")
    public DeactivationRequestResult rejectDeactivation(@PathVariable("subject") UUID subject,
                                                        @RequestBody(required = false) @Valid ReviewNote note,
                                                        @AuthenticationPrincipal Jwt jwt,
                                                        HttpServletRequest http) {
        var result = platform.reviewDeactivationRequest(subject, UUID.fromString(jwt.getSubject()), false,
                note == null ? null : note.reviewNote());
        platform.recordActivity(jwt.getSubject(), "DEACTIVATION_REJECTED", true, ip(http), http.getHeader("User-Agent"), subject.toString());
        return result;
    }

    @GetMapping("/api/audit-logs")
    @PreAuthorize("hasAuthority('audit:read')")
    public PageResult<ActivityRecord> auditLogs(@RequestParam(name = "page", defaultValue = "0") int page,
                                                @RequestParam(name = "size", defaultValue = "20") int size,
                                                @RequestParam(name = "subject", required = false) String subject,
                                                @RequestParam(name = "event", required = false) String event,
                                                @RequestParam(name = "success", required = false) Boolean success,
                                                @RequestParam(name = "search", required = false) String search) {
        return platform.listActivity(subject, event, success, search, page, size);
    }

    @GetMapping("/api/policies")
    @PreAuthorize("hasAuthority('policy:read')")
    public WorkspacePolicyResult getPolicy() {
        return platform.getWorkspacePolicy();
    }

    @PutMapping("/api/policies")
    @PreAuthorize("hasAuthority('policy:update')")
    public WorkspacePolicyResult updatePolicy(@Valid @RequestBody PolicyUpdate input,
                                              @AuthenticationPrincipal Jwt jwt,
                                              HttpServletRequest http) {
        var updated = platform.updateWorkspacePolicy(new WorkspacePolicyResult(
                input.sessionMinutes(), input.accessMinutes(), input.refreshMinutes(),
                input.passwordMinimum(), input.requireNumber(), input.requireUppercase(),
                input.requireConsent(), 0L));
        platform.recordActivity(jwt.getSubject(), "POLICY_UPDATED", true, ip(http), http.getHeader("User-Agent"), "workspace-policy");
        return updated;
    }

    private static String ip(HttpServletRequest request) {
        String fwd = request.getHeader("X-Forwarded-For");
        return fwd != null && !fwd.isBlank() ? fwd.split(",")[0].strip() : request.getRemoteAddr();
    }
}
