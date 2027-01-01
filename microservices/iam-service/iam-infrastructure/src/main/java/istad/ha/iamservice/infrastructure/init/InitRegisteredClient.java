package istad.ha.iamservice.infrastructure.init;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.stereotype.Component;

import istad.ha.iamservice.infrastructure.properties.ClientSeedProperties;

@Component
@RequiredArgsConstructor
public class InitRegisteredClient implements ApplicationRunner {
    private final RegisteredClientRepository clients;
    private final PasswordEncoder encoder;
    private final ClientSeedProperties properties;

    @Override
    public void run(ApplicationArguments args) {
        var oidc = properties.oidc();
        if (clients.findByClientId(oidc.id()) == null) {
            var builder = RegisteredClient.withId(UUID.randomUUID().toString())
                    .clientId(oidc.id()).clientSecret(encoder.encode(oidc.secret()))
                    .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                    .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                    .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
                    .clientSettings(ClientSettings.builder().requireProofKey(true)
                            .requireAuthorizationConsent(true).build());
            oidc.scopes().forEach(builder::scope);
            oidc.redirectUris().forEach(uri -> builder.redirectUri(uri.toString()));
            oidc.logoutRedirectUris().forEach(uri -> builder.postLogoutRedirectUri(uri.toString()));
            clients.save(builder.build());
        }
        for (var service : properties.services()) {
            if (clients.findByClientId(service.id()) != null) continue;
            var builder = RegisteredClient.withId(UUID.randomUUID().toString())
                    .clientId(service.id()).clientSecret(encoder.encode(service.secret()))
                    .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                    .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS);
            service.scopes().forEach(builder::scope);
            clients.save(builder.build());
        }
    }
}
