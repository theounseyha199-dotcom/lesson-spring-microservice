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
import istad.ha.iamservice.application.usecase.*;
import istad.ha.iamservice.restapi.dto.*;

@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
public class RolesController {
    private final CreateRoleUseCase createRoleUseCase;
    private final ListRolesUseCase listRolesUseCase;
    private final GetRoleUseCase getRoleUseCase;
    private final UpdateRoleUseCase updateRoleUseCase;
    private final DeleteRoleUseCase deleteRoleUseCase;
    private final ActivateRoleUseCase activateRoleUseCase;
    private final DeactivateRoleUseCase deactivateRoleUseCase;
    private final AssignPermissionsToRoleUseCase assignPermissionsToRoleUseCase;
    private final RevokePermissionFromRoleUseCase revokePermissionFromRoleUseCase;
    private final IamPlatformPort platform;

    @PostMapping
    @PreAuthorize("hasAuthority('role:create')")
    @ResponseStatus(HttpStatus.CREATED)
    public RoleResult create(@Valid @RequestBody Requests.CreateRole request, Authentication auth, HttpServletRequest http) {
        var created = createRoleUseCase.execute(request.command());
        audit(auth, http, "ROLE_CREATED", created.name());
        return created;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('role:read')")
    public PageResult<RoleSummary> list(@RequestParam(name = "page", defaultValue = "0") int page,
                                        @RequestParam(name = "size", defaultValue = "20") int size,
                                        @RequestParam(name = "sort", defaultValue = "createdAt,desc") String sort,
                                        @RequestParam(name = "search", required = false) String search,
                                        @RequestParam(name = "active", required = false) Boolean active) {
        return listRolesUseCase.execute(new RoleFilterQuery(page, size, sort, search, active));
    }

    @GetMapping("/{uuid}")
    @PreAuthorize("hasAuthority('role:read')")
    public RoleResult get(@PathVariable("uuid") UUID uuid) {
        return getRoleUseCase.execute(uuid);
    }

    @PatchMapping("/{uuid}")
    @PreAuthorize("hasAuthority('role:update')")
    public RoleResult update(@PathVariable("uuid") UUID uuid, @Valid @RequestBody RolePatchRequest request, Authentication auth, HttpServletRequest http) {
        var updated = updateRoleUseCase.execute(request.command(uuid));
        audit(auth, http, "ROLE_UPDATED", updated.name());
        return updated;
    }

    @DeleteMapping("/{uuid}")
    @PreAuthorize("hasAuthority('role:delete')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("uuid") UUID uuid, Authentication auth, HttpServletRequest http) {
        deleteRoleUseCase.execute(uuid);
        audit(auth, http, "ROLE_DELETED", uuid.toString());
    }

    @PostMapping("/{uuid}/activate")
    @PreAuthorize("hasAuthority('role:update')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activate(@PathVariable("uuid") UUID uuid, Authentication auth, HttpServletRequest http) {
        activateRoleUseCase.execute(uuid);
        audit(auth, http, "ROLE_ACTIVATED", uuid.toString());
    }

    @PostMapping("/{uuid}/deactivate")
    @PreAuthorize("hasAuthority('role:update')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@PathVariable("uuid") UUID uuid, Authentication auth, HttpServletRequest http) {
        deactivateRoleUseCase.execute(uuid);
        audit(auth, http, "ROLE_DEACTIVATED", uuid.toString());
    }

    @PostMapping("/{uuid}/permissions")
    @PreAuthorize("hasAuthority('role:assign')")
    public List<PermissionAssignmentResult> assignPermissions(@PathVariable("uuid") UUID uuid, @Valid @RequestBody Requests.AssignPermissions request, Authentication auth, HttpServletRequest http) {
        var result = assignPermissionsToRoleUseCase.execute(new AssignPermissionsToRoleCommand(uuid, request.permissionUuids(), request.expiresAt(), request.reason()));
        audit(auth, http, "ROLE_PERMISSIONS_ASSIGNED", uuid.toString());
        return result;
    }

    @DeleteMapping("/{uuid}/permissions/{permissionUuid}")
    @PreAuthorize("hasAuthority('role:assign')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokePermission(@PathVariable("uuid") UUID uuid,
                                 @PathVariable("permissionUuid") UUID permissionUuid,
                                 @Valid @RequestBody Requests.Revoke request, Authentication auth, HttpServletRequest http) {
        revokePermissionFromRoleUseCase.execute(uuid, permissionUuid, request.reason());
        audit(auth, http, "ROLE_PERMISSION_REVOKED", uuid + ":" + permissionUuid);
    }

    private void audit(Authentication auth, HttpServletRequest request, String event, String target) {
        String actor = auth == null ? "system" : auth.getName();
        String fwd = request.getHeader("X-Forwarded-For");
        String ip = fwd != null && !fwd.isBlank() ? fwd.split(",")[0].strip() : request.getRemoteAddr();
        platform.recordActivity(actor, event, true, ip, request.getHeader("User-Agent"), target);
    }

}
