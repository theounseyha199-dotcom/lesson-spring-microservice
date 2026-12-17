package istad.ha.iamservice.infrastructure.config;

import java.util.EnumSet;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import istad.ha.iamservice.application.AuthUserResult;
import istad.ha.iamservice.application.port.CurrentActorProvider;
import istad.ha.iamservice.domain.model.Provider;
import istad.ha.iamservice.infrastructure.federation.FederationAuthorizationRequests;
import istad.ha.iamservice.infrastructure.federation.FederationLoginHandler;

@Configuration(proxyBeanMethods = false)
public class FederationConfig {
    @Bean
    public AuthenticationSuccessHandler federationCompletionHandler(
            FederationLoginHandler handler) {
        return (request, response, authentication) -> handler.authenticate(request, response,
                (AuthUserResult) authentication.getPrincipal());
    }

    @Bean
    public FederationAuthorizationRequests federationAuthorizationRequests(CurrentActorProvider actors) {
        return new FederationAuthorizationRequests(actors);
    }

    @Bean
    public OAuth2AuthorizationRequestResolver federationAuthorizationRequestResolver(ClientRegistrationRepository registrations) {
        var resolver = new DefaultOAuth2AuthorizationRequestResolver(registrations, "/oauth2/authorization");
        resolver.setAuthorizationRequestCustomizer(builder -> {
            String registration = builder.build().getAttribute("registration_id");
            if (EnumSet.of(Provider.GOOGLE, Provider.GITHUB, Provider.TELEGRAM).stream()
                    .anyMatch(provider -> provider.name().equalsIgnoreCase(registration)))
                OAuth2AuthorizationRequestCustomizers.withPkce().accept(builder);
        });
        return resolver;
    }
}
