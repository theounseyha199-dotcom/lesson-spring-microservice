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
@RequestMapping("/api/permissions")
@RequiredArgsConstructor
public class PermissionsController {
    private final CreatePermissionUseCase createPermissionUseCase;
    private final ListPermissionsUseCase listPermissionsUseCase;
    private final GetPermissionUseCase getPermissionUseCase;
    private final UpdatePermissionUseCase updatePermissionUseCase;
    private final DeletePermissionUseCase deletePermissionUseCase;
    private final ActivatePermissionUseCase activatePermissionUseCase;
    private final DeactivatePermissionUseCase deactivatePermissionUseCase;
    private final IamPlatformPort platform;

    @PostMapping
    @PreAuthorize("hasAuthority('permission:create')")
    @ResponseStatus(HttpStatus.CREATED)
    public PermissionResult create(@Valid @RequestBody Requests.CreatePermission request, Authentication auth, HttpServletRequest http) {
        var created = createPermissionUseCase.execute(request.command());
        audit(auth, http, "PERMISSION_CREATED", created.name());
        return created;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('permission:read')")
    public PageResult<PermissionResult> list(@RequestParam(name = "page", defaultValue = "0") int page,
                                             @RequestParam(name = "size", defaultValue = "20") int size,
                                             @RequestParam(name = "sort", defaultValue = "createdAt,desc") String sort,
                                             @RequestParam(name = "search", required = false) String search,
                                             @RequestParam(name = "resource", required = false) String resource,
                                             @RequestParam(name = "action", required = false) String action,
                                             @RequestParam(name = "active", required = false) Boolean active) {
        return listPermissionsUseCase.execute(new PermissionFilterQuery(page, size, sort, search, resource, action, active));
    }

    @GetMapping("/{uuid}")
    @PreAuthorize("hasAuthority('permission:read')")
    public PermissionResult get(@PathVariable("uuid") UUID uuid) {
        return getPermissionUseCase.execute(uuid);
    }

    @PatchMapping("/{uuid}")
    @PreAuthorize("hasAuthority('permission:update')")
    public PermissionResult update(@PathVariable("uuid") UUID uuid, @Valid @RequestBody PermissionPatchRequest request, Authentication auth, HttpServletRequest http) {
        var updated = updatePermissionUseCase.execute(request.command(uuid));
        audit(auth, http, "PERMISSION_UPDATED", updated.name());
        return updated;
    }

    @DeleteMapping("/{uuid}")
    @PreAuthorize("hasAuthority('permission:delete')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("uuid") UUID uuid, Authentication auth, HttpServletRequest http) {
        deletePermissionUseCase.execute(uuid);
        audit(auth, http, "PERMISSION_DELETED", uuid.toString());
    }

    @PostMapping("/{uuid}/activate")
    @PreAuthorize("hasAuthority('permission:update')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activate(@PathVariable("uuid") UUID uuid, Authentication auth, HttpServletRequest http) {
        activatePermissionUseCase.execute(uuid);
        audit(auth, http, "PERMISSION_ACTIVATED", uuid.toString());
    }

    @PostMapping("/{uuid}/deactivate")
    @PreAuthorize("hasAuthority('permission:update')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@PathVariable("uuid") UUID uuid, Authentication auth, HttpServletRequest http) {
        deactivatePermissionUseCase.execute(uuid);
        audit(auth, http, "PERMISSION_DEACTIVATED", uuid.toString());
    }

    private void audit(Authentication auth, HttpServletRequest request, String event, String target) {
        String actor = auth == null ? "system" : auth.getName();
        String fwd = request.getHeader("X-Forwarded-For");
        String ip = fwd != null && !fwd.isBlank() ? fwd.split(",")[0].strip() : request.getRemoteAddr();
        platform.recordActivity(actor, event, true, ip, request.getHeader("User-Agent"), target);
    }

}
