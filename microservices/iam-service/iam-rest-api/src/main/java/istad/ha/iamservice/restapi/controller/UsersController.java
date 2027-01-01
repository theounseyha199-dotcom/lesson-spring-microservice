package istad.ha.iamservice.restapi.controller;

import java.util.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import istad.ha.iamservice.application.command.*;
import istad.ha.iamservice.application.port.IamPlatformPort;
import istad.ha.iamservice.application.query.*;
import istad.ha.iamservice.application.result.*;
import istad.ha.iamservice.application.result.IamPlatformModels.*;
import istad.ha.iamservice.application.usecase.*;
import istad.ha.iamservice.restapi.dto.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UsersController {
    private final CreateUserUseCase createUserUseCase;
    private final ListUsersUseCase listUsersUseCase;
    private final GetUserUseCase getUserUseCase;
    private final UpdateUserProfileUseCase updateUserProfileUseCase;
    private final DeleteUserUseCase deleteUserUseCase;
    private final EnableUserUseCase enableUserUseCase;
    private final DisableUserUseCase disableUserUseCase;
    private final LockUserUseCase lockUserUseCase;
    private final UnlockUserUseCase unlockUserUseCase;
    private final ResetUserPasswordUseCase resetUserPasswordUseCase;
    private final GetUserAuthoritiesUseCase getUserAuthoritiesUseCase;
    private final AssignRolesToUserUseCase assignRolesToUserUseCase;
    private final GrantPermissionsToUserUseCase grantPermissionsToUserUseCase;
    private final RevokeRoleFromUserUseCase revokeRoleFromUserUseCase;
    private final RevokePermissionFromUserUseCase revokePermissionFromUserUseCase;
    private final ListUserIdentitiesUseCase listUserIdentitiesUseCase;
    private final UnlinkIdentityUseCase unlinkIdentityUseCase;
    private final IamPlatformPort platform;

    @PostMapping
    @PreAuthorize("hasAuthority('user:create')")
    @ResponseStatus(HttpStatus.CREATED)
    public Responses.User create(@Valid @RequestBody Requests.CreateUser request, Authentication auth, HttpServletRequest http) {
        var created = createUserUseCase.execute(request.command());
        audit(auth, http, "USER_CREATED", created.username());
        return Responses.user(created);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('user:read')")
    public PageResult<UserSummary> list(@RequestParam(name = "page", defaultValue = "0") int page,
                                        @RequestParam(name = "size", defaultValue = "20") int size,
                                        @RequestParam(name = "sort", defaultValue = "createdAt,desc") String sort,
                                        @RequestParam(name = "search", required = false) String search,
                                        @RequestParam(name = "enabled", required = false) Boolean enabled,
                                        @RequestParam(name = "locked", required = false) Boolean locked) {
        return listUsersUseCase.execute(new UserFilterQuery(page, size, sort, search, enabled, locked));
    }

    @GetMapping("/{uuid}")
    @PreAuthorize("hasAuthority('user:read')")
    public Responses.UserDetail get(@PathVariable("uuid") UUID uuid) {
        return Responses.userDetail(getUserUseCase.execute(uuid));
    }

    @PatchMapping("/{uuid}")
    @PreAuthorize("hasAuthority('user:update')")
    public Responses.UserDetail update(@PathVariable("uuid") UUID uuid, @Valid @RequestBody ProfileRequest request,
                                       Authentication auth, HttpServletRequest http) {
        var updated = updateUserProfileUseCase.execute(request.command(uuid));
        audit(auth, http, "USER_UPDATED", updated.username());
        return Responses.userDetail(updated);
    }

    @DeleteMapping("/{uuid}")
    @PreAuthorize("hasAuthority('user:delete')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("uuid") UUID uuid, Authentication auth, HttpServletRequest http) {
        deleteUserUseCase.execute(uuid);
        audit(auth, http, "USER_DELETED", uuid.toString());
    }

    @PostMapping("/{uuid}/enable")
    @PreAuthorize("hasAuthority('user:update')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void enable(@PathVariable("uuid") UUID uuid, Authentication auth, HttpServletRequest http) {
        enableUserUseCase.execute(uuid);
        audit(auth, http, "USER_ENABLED", uuid.toString());
    }

    @PostMapping("/{uuid}/disable")
    @PreAuthorize("hasAuthority('user:update')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disable(@PathVariable("uuid") UUID uuid, Authentication auth, HttpServletRequest http) {
        disableUserUseCase.execute(uuid);
        audit(auth, http, "USER_DISABLED", uuid.toString());
    }

    @PostMapping("/{uuid}/lock")
    @PreAuthorize("hasAuthority('user:update')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void lock(@PathVariable("uuid") UUID uuid, Authentication auth, HttpServletRequest http) {
        lockUserUseCase.execute(uuid);
        audit(auth, http, "USER_LOCKED", uuid.toString());
    }

    @PostMapping("/{uuid}/unlock")
    @PreAuthorize("hasAuthority('user:update')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlock(@PathVariable("uuid") UUID uuid, Authentication auth, HttpServletRequest http) {
        unlockUserUseCase.execute(uuid);
        audit(auth, http, "USER_UNLOCKED", uuid.toString());
    }

    @PutMapping("/{uuid}/password")
    @PreAuthorize("hasAuthority('user:update')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@PathVariable("uuid") UUID uuid, @Valid @RequestBody Requests.ResetPassword request,
                              Authentication auth, HttpServletRequest http) {
        resetUserPasswordUseCase.execute(request.command(uuid));
        audit(auth, http, "USER_PASSWORD_RESET", uuid.toString());
    }

    @GetMapping("/{uuid}/authorities")
    @PreAuthorize("hasAuthority('user:read')")
    public Responses.Authorities authorities(@PathVariable("uuid") UUID uuid) {
        return Responses.authorities(getUserAuthoritiesUseCase.execute(uuid));
    }

    @PostMapping("/{uuid}/roles")
    @PreAuthorize("hasAuthority('user:assign')")
    public List<RoleAssignmentResult> assignRoles(@PathVariable("uuid") UUID uuid, @Valid @RequestBody Requests.AssignRoles request,
                                                  Authentication auth, HttpServletRequest http) {
        var result = assignRolesToUserUseCase.execute(new AssignRolesToUserCommand(uuid, request.roleUuids(), request.expiresAt(), request.reason()));
        audit(auth, http, "ROLE_ASSIGNED", uuid.toString());
        return result;
    }

    @PostMapping("/{uuid}/permissions")
    @PreAuthorize("hasAuthority('user:assign')")
    public List<PermissionGrantResult> grantPermissions(@PathVariable("uuid") UUID uuid, @Valid @RequestBody Requests.GrantPermissions request,
                                                        Authentication auth, HttpServletRequest http) {
        var result = grantPermissionsToUserUseCase.execute(new GrantPermissionsToUserCommand(uuid, request.permissionUuids(), request.effect(), request.expiresAt(), request.reason()));
        audit(auth, http, "PERMISSION_GRANTED", uuid.toString());
        return result;
    }

    @DeleteMapping("/{uuid}/roles/{roleUuid}")
    @PreAuthorize("hasAuthority('user:assign')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeRoles(@PathVariable("uuid") UUID uuid, @PathVariable("roleUuid") UUID roleUuid,
                            @Valid @RequestBody Requests.Revoke request, Authentication auth, HttpServletRequest http) {
        revokeRoleFromUserUseCase.execute(uuid, roleUuid, request.reason());
        audit(auth, http, "ROLE_REVOKED", uuid + ":" + roleUuid);
    }

    @DeleteMapping("/{uuid}/permissions/{permissionUuid}")
    @PreAuthorize("hasAuthority('user:assign')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokePermissions(@PathVariable("uuid") UUID uuid,
                                  @PathVariable("permissionUuid") UUID permissionUuid,
                                  @Valid @RequestBody Requests.Revoke request, Authentication auth, HttpServletRequest http) {
        revokePermissionFromUserUseCase.execute(uuid, permissionUuid, request.reason());
        audit(auth, http, "PERMISSION_REVOKED", uuid + ":" + permissionUuid);
    }

    @GetMapping("/{uuid}/identities")
    @PreAuthorize("hasAuthority('user:read')")
    public List<Responses.Identity> identities(@PathVariable("uuid") UUID uuid) {
        return listUserIdentitiesUseCase.execute(uuid).stream().map(Responses::identity).toList();
    }

    @DeleteMapping("/{uuid}/identities/{identityUuid}")
    @PreAuthorize("hasAuthority('user:update')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlink(@PathVariable("uuid") UUID uuid, @PathVariable("identityUuid") UUID identityUuid,
                       Authentication auth, HttpServletRequest http) {
        unlinkIdentityUseCase.execute(uuid, identityUuid);
        audit(auth, http, "IDENTITY_UNLINKED", uuid + ":" + identityUuid);
    }

    @GetMapping("/{uuid}/sessions")
    @PreAuthorize("hasAuthority('user:read')")
    public List<SessionInfo> sessions(@PathVariable("uuid") UUID uuid) {
        var user = getUserUseCase.execute(uuid);
        return platform.listUserSessions(user.username(), null);
    }

    @DeleteMapping("/{uuid}/sessions/{sessionId}")
    @PreAuthorize("hasAuthority('user:update')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeSession(@PathVariable("uuid") UUID uuid, @PathVariable("sessionId") String sessionId,
                              Authentication auth, HttpServletRequest http) {
        var user = getUserUseCase.execute(uuid);
        platform.revokeUserSession(user.username(), sessionId);
        audit(auth, http, "ADMIN_SESSION_REVOKED", user.username() + ":" + sessionId);
    }

    @DeleteMapping("/{uuid}/sessions")
    @PreAuthorize("hasAuthority('user:update')")
    public Map<String, Integer> revokeAllSessions(@PathVariable("uuid") UUID uuid, Authentication auth, HttpServletRequest http) {
        var user = getUserUseCase.execute(uuid);
        int count = platform.revokeAllUserSessions(user.username());
        audit(auth, http, "ADMIN_ALL_SESSIONS_REVOKED", user.username() + ":count=" + count);
        return Map.of("revoked", count);
    }

    @GetMapping("/{uuid}/login-history")
    @PreAuthorize("hasAuthority('user:read')")
    public PageResult<ActivityRecord> loginHistory(@PathVariable("uuid") UUID uuid,
                                                   @RequestParam(name = "page", defaultValue = "0") int page,
                                                   @RequestParam(name = "size", defaultValue = "20") int size,
                                                   @RequestParam(name = "success", required = false) Boolean success) {
        var user = getUserUseCase.execute(uuid);
        return platform.listActivity(user.username(), "LOGIN", success, null, page, size);
    }

    private void audit(Authentication auth, HttpServletRequest request, String event, String target) {
        String actor = auth == null ? "system" : auth.getName();
        String fwd = request.getHeader("X-Forwarded-For");
        String ip = fwd != null && !fwd.isBlank() ? fwd.split(",")[0].strip() : request.getRemoteAddr();
        platform.recordActivity(actor, event, true, ip, request.getHeader("User-Agent"), target);
    }
}
