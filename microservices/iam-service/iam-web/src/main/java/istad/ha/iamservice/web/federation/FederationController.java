package istad.ha.iamservice.web.federation;

import java.io.IOException;
import java.util.Locale;

import jakarta.servlet.http.*;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import istad.ha.iamservice.application.result.PendingFederation;
import istad.ha.iamservice.domain.model.Provider;
import istad.ha.iamservice.web.view.BrowserUser;

/**
 * Browser-only federation initiation and cancellation endpoints with Spring CSRF protection.
 */
@Controller
public final class FederationController {
    private final BrowserUser current;
    private final OAuth2AuthorizationRequestResolver resolver;
    private final AuthorizationRequestRepository<OAuth2AuthorizationRequest> requests;

    public FederationController(BrowserUser current,
                                OAuth2AuthorizationRequestResolver resolver,
                                AuthorizationRequestRepository<OAuth2AuthorizationRequest> requests) {
        this.current = current;
        this.resolver = resolver;
        this.requests = requests;
    }

    @PostMapping("/profile/accounts/link/{provider}")
    public void link(@PathVariable("provider") String provider, HttpServletRequest request,
                     HttpServletResponse response) throws IOException {
        var owner = current.current();
        try {
            Provider.valueOf(provider.toUpperCase(Locale.ROOT));
            if (!provider.equals(provider.toLowerCase(Locale.ROOT))) throw new IllegalArgumentException();
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        request.getSession().removeAttribute(PendingFederation.SESSION_ATTRIBUTE);
        var authorization = OAuth2AuthorizationRequest.from(resolver.resolve(request, provider))
                .attributes(attributes -> attributes.put("iam_link_owner", owner.uuid().toString())).build();
        requests.saveAuthorizationRequest(authorization, request, response);
        response.sendRedirect(authorization.getAuthorizationRequestUri());
    }

    @PostMapping("/federation/cancel")
    public String cancel(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session != null) session.removeAttribute(PendingFederation.SESSION_ATTRIBUTE);
        return "redirect:/login";
    }
}
