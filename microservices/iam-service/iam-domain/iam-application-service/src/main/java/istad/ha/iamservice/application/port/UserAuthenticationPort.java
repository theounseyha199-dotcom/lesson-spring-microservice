package istad.ha.iamservice.application.port;

import java.util.Optional;

import istad.ha.iamservice.application.AuthUserResult;

public interface UserAuthenticationPort {
    Optional<AuthUserResult> findByUsername(String username);
}
