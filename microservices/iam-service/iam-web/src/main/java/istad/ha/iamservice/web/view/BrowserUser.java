package istad.ha.iamservice.web.view;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import istad.ha.iamservice.application.port.CurrentActorProvider;
import istad.ha.iamservice.application.result.UserResult;
import istad.ha.iamservice.application.usecase.GetUserUseCase;

@Component
@RequiredArgsConstructor
public class BrowserUser {
    private final CurrentActorProvider actors;
    private final GetUserUseCase users;

    public boolean isSignedIn() {
        try {
            UUID.fromString(actors.currentActor());
            return true;
        } catch (IllegalArgumentException | NullPointerException ex) {
            return false;
        }
    }

    public UserResult current() {
        UUID id;
        try {
            id = UUID.fromString(actors.currentActor());
        } catch (IllegalArgumentException ex) {
            throw new AccessDeniedException("Internal browser user required");
        }
        var user = users.execute(id);
        if (!user.enabled() || !user.accountNonLocked() || !user.accountNonExpired() || !user.credentialsNonExpired())
            throw new AccessDeniedException("Account unavailable");
        return user;
    }
}
