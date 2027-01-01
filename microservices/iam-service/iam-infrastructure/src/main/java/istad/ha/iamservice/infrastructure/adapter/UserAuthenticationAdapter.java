package istad.ha.iamservice.infrastructure.adapter;

import java.util.Optional;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import istad.ha.iamservice.application.AuthUserResult;
import istad.ha.iamservice.application.exception.ApplicationException;
import istad.ha.iamservice.application.port.UserAuthenticationPort;
import istad.ha.iamservice.application.usecase.LoadUserForAuthenticationUseCase;

@Component
@RequiredArgsConstructor
public final class UserAuthenticationAdapter implements UserAuthenticationPort {
    private final LoadUserForAuthenticationUseCase load;

    @Override
    public Optional<AuthUserResult> findByUsername(String value) {
        try {
            return Optional.of(load.execute(value));
        } catch (ApplicationException ex) {
            if ("not_found".equals(ex.code())) return Optional.empty();
            throw ex;
        }
    }
}
