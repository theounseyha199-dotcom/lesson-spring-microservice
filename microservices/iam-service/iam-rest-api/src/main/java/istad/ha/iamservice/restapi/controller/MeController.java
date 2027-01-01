package istad.ha.iamservice.restapi.controller;

import java.util.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import istad.ha.iamservice.application.port.IamPlatformPort;
import istad.ha.iamservice.application.result.IamPlatformModels.*;
import istad.ha.iamservice.application.result.PageResult;
import istad.ha.iamservice.application.usecase.*;
import istad.ha.iamservice.restapi.dto.*;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class MeController {
    private final GetUserUseCase getUserUseCase;
    private final UpdateUserProfileUseCase updateUserProfileUseCase;
    private final ChangePasswordUseCase changePasswordUseCase;
    private final ListUserIdentitiesUseCase listUserIdentitiesUseCase;
    private final UnlinkIdentityUseCase unlinkIdentityUseCase;
    private final IamPlatformPort platform;

    public record DeactivationInput(@NotBlank @Size(max = 500) String reason) implements Requests.Strict {
    }

    private UUID subject(Jwt jwt) {
        try {
            var uuid = UUID.fromString(jwt.getSubject());
            if (!uuid.toString().equalsIgnoreCase(jwt.getSubject())) throw new IllegalArgumentException();
            return uuid;
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new org.springframework.security.access.AccessDeniedException("An internal user subject is required");
        }
    }

    @GetMapping
    public Responses.UserDetail get(@AuthenticationPrincipal Jwt jwt) {
        return Responses.userDetail(getUserUseCase.execute(subject(jwt)));
    }

    @PatchMapping
    public Responses.UserDetail update(@AuthenticationPrincipal Jwt jwt,
                                       @Valid @RequestBody ProfileRequest request,
                                       HttpServletRequest http) {
        var updated = updateUserProfileUseCase.execute(request.command(subject(jwt)));
        platform.recordActivity(updated.username(), "PROFILE_UPDATED", true, ip(http), ua(http), updated.uuid().toString());
        return Responses.userDetail(updated);
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal Jwt jwt,
                               @Valid @RequestBody Requests.ChangePassword request,
                               HttpServletRequest http) {
        var user = getUserUseCase.execute(subject(jwt));
        changePasswordUseCase.execute(request.command(user.uuid()));
        platform.recordActivity(user.username(), "PASSWORD_CHANGED", true, ip(http), ua(http), user.uuid().toString());
    }

    @GetMapping("/identities")
    public List<Responses.Identity> identities(@AuthenticationPrincipal Jwt jwt) {
        return listUserIdentitiesUseCase.execute(subject(jwt)).stream().map(Responses::identity).toList();
    }

    @DeleteMapping("/identities/{identityUuid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlink(@AuthenticationPrincipal Jwt jwt,
                       @PathVariable("identityUuid") UUID identityUuid,
                       HttpServletRequest http) {
        var user = getUserUseCase.execute(subject(jwt));
        unlinkIdentityUseCase.execute(user.uuid(), identityUuid);
        platform.recordActivity(user.username(), "IDENTITY_UNLINKED", true, ip(http), ua(http), identityUuid.toString());
    }

    @GetMapping("/sessions")
    public List<SessionInfo> sessions(@AuthenticationPrincipal Jwt jwt) {
        var user = getUserUseCase.execute(subject(jwt));
        return platform.listUserSessions(user.username(), jwt.getTokenValue());
    }

    @DeleteMapping("/sessions/{sessionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeSession(@AuthenticationPrincipal Jwt jwt,
                              @PathVariable("sessionId") String sessionId,
                              HttpServletRequest http) {
        var user = getUserUseCase.execute(subject(jwt));
        platform.revokeUserSession(user.username(), sessionId);
        platform.recordActivity(user.username(), "SESSION_REVOKED", true, ip(http), ua(http), sessionId);
    }

    @DeleteMapping("/sessions")
    public Map<String, Integer> revokeAllSessions(@AuthenticationPrincipal Jwt jwt, HttpServletRequest http) {
        var user = getUserUseCase.execute(subject(jwt));
        int revoked = platform.revokeAllUserSessions(user.username());
        platform.recordActivity(user.username(), "ALL_SESSIONS_REVOKED", true, ip(http), ua(http), "count=" + revoked);
        return Map.of("revoked", revoked);
    }

    @GetMapping("/login-history")
    public PageResult<ActivityRecord> loginHistory(@AuthenticationPrincipal Jwt jwt,
                                                   @RequestParam(name = "page", defaultValue = "0") int page,
                                                   @RequestParam(name = "size", defaultValue = "20") int size,
                                                   @RequestParam(name = "success", required = false) Boolean success) {
        var user = getUserUseCase.execute(subject(jwt));
        return platform.listActivity(user.username(), "LOGIN", success, null, page, size);
    }

    @GetMapping("/activity")
    public PageResult<ActivityRecord> activity(@AuthenticationPrincipal Jwt jwt,
                                               @RequestParam(name = "page", defaultValue = "0") int page,
                                               @RequestParam(name = "size", defaultValue = "20") int size) {
        var user = getUserUseCase.execute(subject(jwt));
        return platform.listActivity(user.username(), "SECURITY", null, null, page, size);
    }

    @GetMapping("/deactivation-request")
    public ResponseEntity<DeactivationRequestResult> getDeactivation(@AuthenticationPrincipal Jwt jwt) {
        return platform.findDeactivationRequest(subject(jwt))
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/deactivation-request")
    @ResponseStatus(HttpStatus.CREATED)
    public DeactivationRequestResult requestDeactivation(@AuthenticationPrincipal Jwt jwt,
                                                         @Valid @RequestBody DeactivationInput input,
                                                         HttpServletRequest http) {
        var user = getUserUseCase.execute(subject(jwt));
        var result = platform.submitDeactivationRequest(user.uuid(), input.reason());
        platform.recordActivity(user.username(), "DEACTIVATION_REQUESTED", true, ip(http), ua(http), user.uuid().toString());
        return result;
    }

    @DeleteMapping("/deactivation-request")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelDeactivation(@AuthenticationPrincipal Jwt jwt, HttpServletRequest http) {
        var user = getUserUseCase.execute(subject(jwt));
        platform.cancelDeactivationRequest(user.uuid());
        platform.recordActivity(user.username(), "DEACTIVATION_CANCELLED", true, ip(http), ua(http), user.uuid().toString());
    }

    private static String ip(HttpServletRequest request) {
        String fwd = request.getHeader("X-Forwarded-For");
        return fwd != null && !fwd.isBlank() ? fwd.split(",")[0].strip() : request.getRemoteAddr();
    }

    private static String ua(HttpServletRequest request) {
        return request.getHeader("User-Agent");
    }
}
