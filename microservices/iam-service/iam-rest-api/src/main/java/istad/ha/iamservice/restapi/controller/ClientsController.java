package istad.ha.iamservice.restapi.controller;

import java.util.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import istad.ha.iamservice.application.port.IamPlatformPort;
import istad.ha.iamservice.application.result.IamPlatformModels.*;
import istad.ha.iamservice.restapi.dto.Requests;

@RestController
@RequestMapping("/api/clients")
@RequiredArgsConstructor
public class ClientsController {
    private final IamPlatformPort platform;

    public record ClientInput(@NotBlank @Size(max = 100) String clientId,
                              @Size(max = 200) String clientName,
                              @Size(max = 200) String clientSecret,
                              boolean confidential,
                              Set<String> authenticationMethods,
                              @NotEmpty Set<String> grantTypes,
                              Set<String> redirectUris,
                              Set<String> postLogoutRedirectUris,
                              @NotEmpty Set<String> scopes,
                              boolean requireProofKey,
                              boolean requireAuthorizationConsent,
                              @Min(1) @Max(1440) Integer accessTokenMinutes,
                              @Min(5) @Max(43200) Integer refreshTokenMinutes) implements Requests.Strict {
        OAuthClientCommand command() {
            return new OAuthClientCommand(clientId, clientName, clientSecret, confidential, authenticationMethods,
                    grantTypes, redirectUris, postLogoutRedirectUris, scopes, requireProofKey,
                    requireAuthorizationConsent, accessTokenMinutes, refreshTokenMinutes);
        }

        @Override
        public String toString() {
            return "ClientInput[redacted]";
        }
    }

    @GetMapping
    @PreAuthorize("hasAuthority('client:read')")
    public List<OAuthClientResult> list(@RequestParam(name = "search", required = false) String search) {
        return platform.listClients(search);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('client:read')")
    public OAuthClientResult get(@PathVariable("id") String id) {
        return platform.getClient(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('client:create')")
    @ResponseStatus(HttpStatus.CREATED)
    public OAuthClientCreatedResult create(@Valid @RequestBody ClientInput input, Authentication auth, HttpServletRequest http) {
        var created = platform.createClient(input.command());
        audit(auth, http, "CLIENT_CREATED", created.client().clientId());
        return created;
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('client:update')")
    public OAuthClientResult update(@PathVariable("id") String id, @Valid @RequestBody ClientInput input,
                                    Authentication auth, HttpServletRequest http) {
        var updated = platform.updateClient(id, input.command());
        audit(auth, http, "CLIENT_UPDATED", updated.clientId());
        return updated;
    }

    @PostMapping("/{id}/rotate-secret")
    @PreAuthorize("hasAuthority('client:update')")
    public OAuthClientCreatedResult rotateSecret(@PathVariable("id") String id, Authentication auth, HttpServletRequest http) {
        var rotated = platform.rotateClientSecret(id);
        audit(auth, http, "CLIENT_SECRET_ROTATED", rotated.client().clientId());
        return rotated;
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('client:delete')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") String id, Authentication auth, HttpServletRequest http) {
        platform.deleteClient(id);
        audit(auth, http, "CLIENT_DELETED", id);
    }

    private void audit(Authentication auth, HttpServletRequest request, String event, String target) {
        String actor = auth == null ? "system" : auth.getName();
        String fwd = request.getHeader("X-Forwarded-For");
        String ip = fwd != null && !fwd.isBlank() ? fwd.split(",")[0].strip() : request.getRemoteAddr();
        platform.recordActivity(actor, event, true, ip, request.getHeader("User-Agent"), target);
    }
}
