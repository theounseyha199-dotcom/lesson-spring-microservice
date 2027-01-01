package istad.ha.iamservice.infrastructure.security;

import jakarta.servlet.http.HttpServletRequest;

import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.event.*;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import istad.ha.iamservice.application.port.IamPlatformPort;
import istad.ha.iamservice.application.usecase.RecordLoginAttemptUseCase;

@Component
@RequiredArgsConstructor
public final class LoginAttemptListener {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(LoginAttemptListener.class);
    private final RecordLoginAttemptUseCase attempts;
    private final IamPlatformPort platform;

    @EventListener
    public void success(AuthenticationSuccessEvent event) {
        if (event.getAuthentication().getPrincipal() instanceof IamUserPrincipal principal) {
            record(principal.getUsername(), true, "LOGIN");
        }
    }

    @EventListener
    public void failure(AbstractAuthenticationFailureEvent event) {
        if (event.getAuthentication() instanceof UsernamePasswordAuthenticationToken) {
            record(event.getAuthentication().getName(), false, "LOGIN_FAILED");
        }
    }

    private void record(String username, boolean success, String eventName) {
        try {
            attempts.execute(username, success);
        } catch (RuntimeException ex) {
            LOG.warn("Unable to persist a login attempt ({})", ex.getClass().getSimpleName());
        }
        try {
            HttpServletRequest request = currentRequest();
            String ip = request == null ? null : extractIp(request);
            String device = request == null ? null : request.getHeader("User-Agent");
            platform.recordActivity(username, eventName, success, ip, device, null);
        } catch (RuntimeException ex) {
            LOG.warn("Unable to persist login activity ({})", ex.getClass().getSimpleName());
        }
    }

    private static HttpServletRequest currentRequest() {
        var attrs = RequestContextHolder.getRequestAttributes();
        return attrs instanceof ServletRequestAttributes servlet ? servlet.getRequest() : null;
    }

    private static String extractIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].strip();
        }
        return request.getRemoteAddr();
    }
}
