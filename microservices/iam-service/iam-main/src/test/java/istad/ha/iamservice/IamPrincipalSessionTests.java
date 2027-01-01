package istad.ha.iamservice;

import java.util.Set;
import java.util.UUID;

import istad.ha.iamservice.infrastructure.security.IamUserPrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.session.SessionRegistryImpl;

import static org.junit.jupiter.api.Assertions.*;

class IamPrincipalSessionTests {
    @Test
    void reloadedPrincipalFindsTheLoginSession() {
        var uuid = UUID.randomUUID();
        var loginPrincipal = principal(uuid, "admin");
        var reloadedPrincipal = principal(uuid, "admin");
        var sessions = new SessionRegistryImpl();
        sessions.registerNewSession("login-session", loginPrincipal);

        var found = sessions.getAllSessions(reloadedPrincipal, false);

        assertEquals(1, found.size());
        assertEquals("login-session", found.get(0).getSessionId());
        assertTrue(sessions.getAllSessions(principal(UUID.randomUUID(), "admin"), false).isEmpty());
    }

    private static IamUserPrincipal principal(UUID uuid, String username) {
        return new IamUserPrincipal(uuid, username, Set.of("ROLE_USER"), true, true, true, true);
    }
}
