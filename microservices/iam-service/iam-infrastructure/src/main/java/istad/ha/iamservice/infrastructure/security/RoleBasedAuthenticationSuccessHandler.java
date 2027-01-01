package istad.ha.iamservice.infrastructure.security;

import java.io.IOException;
import java.net.URI;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.stereotype.Component;

/**
 * Preserves non-root saved requests (such as OAuth2 authorization flows) and routes
 * direct sign-ins by role: ADMIN to /admin, standard users to /.
 */
@Component
public final class RoleBasedAuthenticationSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {
    private final RequestCache requestCache = new HttpSessionRequestCache();

    public RoleBasedAuthenticationSuccessHandler() {
        setRequestCache(requestCache);
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        var saved = requestCache.getRequest(request, response);
        if (saved != null && !isRootRequest(request, saved.getRedirectUrl())) {
            super.onAuthenticationSuccess(request, response, authentication);
            return;
        }
        if (saved != null) {
            requestCache.removeRequest(request, response);
        }
        clearAuthenticationAttributes(request);
        String target = isAdmin(authentication) ? "/admin/overview" : "/account/profile";
        getRedirectStrategy().sendRedirect(request, response, target);
    }

    public static boolean isAdmin(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }

    private static boolean isRootRequest(HttpServletRequest request, String redirectUrl) {
        if (redirectUrl == null) return false;
        try {
            String path = URI.create(redirectUrl).getPath();
            String context = request.getContextPath();
            if (context != null && !context.isEmpty() && path != null && path.startsWith(context)) {
                path = path.substring(context.length());
            }
            return path == null || path.isEmpty() || "/".equals(path);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
