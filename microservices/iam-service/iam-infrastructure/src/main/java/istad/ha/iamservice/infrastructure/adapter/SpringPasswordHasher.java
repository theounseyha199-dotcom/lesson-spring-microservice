package istad.ha.iamservice.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import istad.ha.iamservice.application.port.PasswordHasher;

@Component
@RequiredArgsConstructor
public final class SpringPasswordHasher implements PasswordHasher {
    private final PasswordEncoder encoder;

    @Override
    public String hash(String password) {
        return encoder.encode(password);
    }

    @Override
    public boolean matches(String password, String hash) {
        return password != null && hash != null && encoder.matches(password, hash);
    }
}
