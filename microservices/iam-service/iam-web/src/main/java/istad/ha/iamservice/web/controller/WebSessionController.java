package istad.ha.iamservice.web.controller;

import java.io.IOException;
import java.time.Instant;
import java.util.*;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import istad.ha.iamservice.application.command.FederatedIdentityCommand;
import istad.ha.iamservice.application.exception.ApplicationException;
import istad.ha.iamservice.application.result.PendingFederation;
import istad.ha.iamservice.application.usecase.FindOrProvisionFederatedUserUseCase;
import istad.ha.iamservice.application.usecase.GetConsentClientUseCase;
import istad.ha.iamservice.domain.model.Provider;
import istad.ha.iamservice.web.view.BrowserUser;

/**
 * Session-backed JSON endpoints used by the React SPA for login CSRF, OAuth2 consent,
 * and federated profile completion (separate from stateless Bearer /api/** routes).
 */
@RestController
@RequestMapping("/web-api")
public class WebSessionController {
    private final BrowserUser current;
    private final GetConsentClientUseCase consentClients;
    private final FindOrProvisionFederatedUserUseCase provision;
    private final AuthenticationSuccessHandler completionHandler;

    public WebSessionController(BrowserUser current,
                                GetConsentClientUseCase consentClients,
                                FindOrProvisionFederatedUserUseCase provision,
                                @Qualifier("federationCompletionHandler") AuthenticationSuccessHandler completionHandler) {
        this.current = current;
        this.consentClients = consentClients;
        this.provision = provision;
        this.completionHandler = completionHandler;
    }

    @GetMapping("/session")
    public Map<String, Object> session(HttpServletRequest request) {
        CsrfToken csrf = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        boolean signedIn = current.isSignedIn();
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean admin = signedIn && auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        var result = new LinkedHashMap<String, Object>();
        result.put("authenticated", signedIn);
        result.put("isAdmin", admin);
        result.put("csrfHeaderName", csrf == null ? "X-CSRF-TOKEN" : csrf.getHeaderName());
        result.put("csrfParameterName", csrf == null ? "_csrf" : csrf.getParameterName());
        result.put("csrfToken", csrf == null ? "" : csrf.getToken());
        result.put("providers", Arrays.stream(Provider.values()).map(p -> p.name().toLowerCase(Locale.ROOT)).toList());
        return result;
    }

    @GetMapping("/consent")
    public Map<String, Object> consent(@RequestParam("client_id") String clientId,
                                       @RequestParam("scope") String scope,
                                       @RequestParam("state") String state,
                                       HttpServletRequest request) {
        current.current();
        if (state.isBlank() || state.length() > 2000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        try {
            var scopes = new TreeSet<>(Arrays.asList(scope.split(" +")));
            var client = consentClients.execute(clientId, scopes);
            CsrfToken csrf = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
            var result = new LinkedHashMap<String, Object>();
            result.put("clientId", clientId);
            result.put("clientName", client.name());
            result.put("state", state);
            result.put("scopes", client.scopes());
            result.put("csrfParameterName", csrf == null ? "_csrf" : csrf.getParameterName());
            result.put("csrfToken", csrf == null ? "" : csrf.getToken());
            return result;
        } catch (ApplicationException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }

    @GetMapping("/federation/pending")
    public Map<String, Object> pendingFederation(HttpServletRequest request) {
        CsrfToken csrf = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        var pending = readPending(request);
        var result = new LinkedHashMap<String, Object>();
        result.put("csrfHeaderName", csrf == null ? "X-CSRF-TOKEN" : csrf.getHeaderName());
        result.put("csrfParameterName", csrf == null ? "_csrf" : csrf.getParameterName());
        result.put("csrfToken", csrf == null ? "" : csrf.getToken());
        if (pending == null) {
            result.put("pending", false);
            return result;
        }
        var id = pending.identity();
        result.put("pending", true);
        result.put("flow", pending.flow());
        result.put("provider", id.provider().name());
        result.put("email", id.email() == null ? "" : id.email());
        result.put("givenName", id.givenName() == null ? "" : id.givenName());
        result.put("familyName", id.familyName() == null ? "" : id.familyName());
        result.put("needEmail", id.email() == null);
        result.put("needGivenName", id.givenName() == null);
        result.put("needFamilyName", id.familyName() == null);
        return result;
    }

    @PostMapping("/federation/complete")
    public ResponseEntity<Map<String, Object>> completeFederation(
            @RequestBody Map<String, String> input,
            HttpServletRequest request,
            HttpServletResponse response) throws IOException, ServletException {
        var session = request.getSession(false);
        if (session == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "expired"));
        }
        synchronized (session) {
            var pending = readPending(request);
            String flow = input.getOrDefault("flow", "");
            if (pending == null || !pending.flow().equals(flow)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "expired"));
            }
            String email = input.getOrDefault("email", "");
            String givenName = input.getOrDefault("givenName", "");
            String familyName = input.getOrDefault("familyName", "");
            var original = pending.identity();
            try {
                var command = new FederatedIdentityCommand(
                        original.provider(), original.providerSubject(),
                        original.email() == null ? blank(email) : original.email(), original.emailVerified(),
                        original.displayName(), original.username(), original.pictureUrl(), original.attributes(),
                        original.givenName() == null ? blank(givenName) : original.givenName(),
                        original.familyName() == null ? blank(familyName) : original.familyName(), original.locale());
                var user = provision.execute(command);
                session.removeAttribute(PendingFederation.SESSION_ATTRIBUTE);
                request.changeSessionId();
                completionHandler.onAuthenticationSuccess(request, response,
                        UsernamePasswordAuthenticationToken.unauthenticated(user, null));
                return null;
            } catch (RuntimeException ex) {
                String code = ex instanceof ApplicationException app ? app.code() : "validation";
                return ResponseEntity.badRequest().body(Map.of("error", code, "message", ex.getMessage() == null ? "Validation failed" : ex.getMessage()));
            }
        }
    }

    private PendingFederation readPending(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session == null) return null;
        if (current.isSignedIn()) {
            session.removeAttribute(PendingFederation.SESSION_ATTRIBUTE);
            return null;
        }
        var value = (PendingFederation) session.getAttribute(PendingFederation.SESSION_ATTRIBUTE);
        if (value == null || !value.expiresAt().isAfter(Instant.now())) {
            session.removeAttribute(PendingFederation.SESSION_ATTRIBUTE);
            return null;
        }
        return value;
    }

    private static String blank(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
