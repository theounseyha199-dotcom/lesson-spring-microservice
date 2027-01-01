package istad.ha.iamservice.infrastructure.init;

import java.time.Duration;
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
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.stereotype.Component;

@Component
public class InitWebClient implements ApplicationRunner {
    private final RegisteredClientRepository clients;
    private final PasswordEncoder encoder;
    private final String redirectUri;
    private final String logoutRedirectUri;
    private final String issuer;
    private final String webClientSecret;

    public InitWebClient(
            RegisteredClientRepository clients,
            PasswordEncoder encoder,
            @Value("${WEB_CLIENT_REDIRECT_URI:http://localhost:3000/auth/callback}") String redirectUri,
            @Value("${WEB_CLIENT_LOGOUT_URI:http://localhost:3000}") String logoutRedirectUri,
            @Value("${app.iam.issuer:http://localhost:9000}") String issuer,
            @Value("${IAM_WEB_CLIENT_SECRET:dev-ecommerce-web-secret}") String webClientSecret) {
        this.clients = clients;
        this.encoder = encoder;
        this.redirectUri = redirectUri;
        this.logoutRedirectUri = logoutRedirectUri;
        this.issuer = issuer.endsWith("/") ? issuer.substring(0, issuer.length() - 1) : issuer;
        this.webClientSecret = webClientSecret;
    }

    @Override
    public void run(ApplicationArguments args) {
        var existingEcommerceWeb = clients.findByClientId("ecommerce-web");
        if (existingEcommerceWeb == null) {
            clients.save(RegisteredClient.withId(UUID.randomUUID().toString())
                    .clientId("ecommerce-web")
                    .clientName("Ecommerce Web")
                    .clientSecret(encoder.encode(webClientSecret))
                    .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
                    .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                    .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                    .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
                    .redirectUri(redirectUri)
                    .postLogoutRedirectUri(logoutRedirectUri)
                    .scope(OidcScopes.OPENID)
                    .scope(OidcScopes.PROFILE)
                    .scope(OidcScopes.EMAIL)
                    .scope("api.read")
                    .scope("api.write")
                    .scope("customer.read")
                    .scope("customer.write")
                    .clientSettings(ClientSettings.builder()
                            .requireProofKey(true)
                            .requireAuthorizationConsent(false)
                            .build())
                    .tokenSettings(TokenSettings.builder()
                            .accessTokenTimeToLive(Duration.ofMinutes(15))
                            .refreshTokenTimeToLive(Duration.ofHours(24))
                            .reuseRefreshTokens(false)
                            .build())
                    .build());
        } else if (existingEcommerceWeb.getClientAuthenticationMethods().contains(ClientAuthenticationMethod.NONE)) {
            clients.save(RegisteredClient.from(existingEcommerceWeb)
                    .clientSecret(encoder.encode(webClientSecret))
                    .clientAuthenticationMethods(methods -> {
                        methods.remove(ClientAuthenticationMethod.NONE);
                        methods.add(ClientAuthenticationMethod.CLIENT_SECRET_POST);
                        methods.add(ClientAuthenticationMethod.CLIENT_SECRET_BASIC);
                    })
                    .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
                    .tokenSettings(TokenSettings.builder()
                            .accessTokenTimeToLive(Duration.ofMinutes(15))
                            .refreshTokenTimeToLive(Duration.ofHours(24))
                            .reuseRefreshTokens(false)
                            .build())
                    .build());
        }
        String sameOriginCallback = issuer + "/auth/callback";
        var existingIamWeb = clients.findByClientId("iam-web");
        if (existingIamWeb == null) {
            clients.save(RegisteredClient.withId(UUID.randomUUID().toString())
                    .clientId("iam-web")
                    .clientName("ISTAD IAM Web Console")
                    .clientAuthenticationMethod(ClientAuthenticationMethod.NONE)
                    .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                    .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
                    .redirectUri(sameOriginCallback)
                    .redirectUri("http://127.0.0.1:9000/auth/callback")
                    .redirectUri(redirectUri)
                    .redirectUri("http://127.0.0.1:3000/auth/callback")
                    .postLogoutRedirectUri(issuer + "/")
                    .postLogoutRedirectUri(issuer + "/login")
                    .postLogoutRedirectUri("http://127.0.0.1:9000/")
                    .postLogoutRedirectUri(logoutRedirectUri)
                    .postLogoutRedirectUri("http://localhost:3000/")
                    .scope(OidcScopes.OPENID)
                    .scope(OidcScopes.PROFILE)
                    .scope(OidcScopes.EMAIL)
                    .scope(OidcScopes.PHONE)
                    .scope(OidcScopes.ADDRESS)
                    .scope("api.read")
                    .scope("api.write")
                    .clientSettings(ClientSettings.builder()
                            .requireProofKey(true)
                            .requireAuthorizationConsent(false)
                            .build())
                    .tokenSettings(TokenSettings.builder()
                            .accessTokenTimeToLive(Duration.ofMinutes(30))
                            .refreshTokenTimeToLive(Duration.ofHours(24))
                            .reuseRefreshTokens(false)
                            .build())
                    .build());
        } else if (!existingIamWeb.getRedirectUris().contains(sameOriginCallback)) {
            clients.save(RegisteredClient.from(existingIamWeb)
                    .redirectUri(sameOriginCallback)
                    .redirectUri("http://127.0.0.1:9000/auth/callback")
                    .postLogoutRedirectUri(issuer + "/")
                    .postLogoutRedirectUri(issuer + "/login")
                    .build());
        }
    }
}
