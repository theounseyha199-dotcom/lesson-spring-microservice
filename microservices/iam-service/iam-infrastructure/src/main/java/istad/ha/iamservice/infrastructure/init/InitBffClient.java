package istad.ha.iamservice.infrastructure.init;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.oidc.OidcScopes;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.stereotype.Component;

@Component
public class InitBffClient implements ApplicationRunner {
    private final RegisteredClientRepository clients;
    private final PasswordEncoder encoder;
    private final String secret;

    public InitBffClient(RegisteredClientRepository clients, PasswordEncoder encoder,
            @Value("${BFF_CLIENT_SECRET:dev-bff-secret-change-me}") String secret) {
        this.clients = clients;
        this.encoder = encoder;
        this.secret = secret;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (clients.findByClientId("front-bff-client") != null) return;
        clients.save(RegisteredClient.withId(UUID.randomUUID().toString())
                .clientId("front-bff-client")
                .clientSecret(encoder.encode(secret))
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
                .redirectUri("http://localhost:9999/login/oauth2/code/front-bff-client")
                .postLogoutRedirectUri("http://localhost:9999")
                .scope(OidcScopes.OPENID).scope(OidcScopes.PROFILE)
                .scope("api.read").scope("api.write")
                .clientSettings(ClientSettings.builder().requireProofKey(true)
                        .requireAuthorizationConsent(true).build())
                .build());
    }
}
