package istad.ha.iamservice.infrastructure.config;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import istad.ha.iamservice.config.BootstrapProperties;
import istad.ha.iamservice.infrastructure.properties.ClientSeedProperties;
import istad.ha.iamservice.infrastructure.properties.TokenAudienceProperties;

import static org.assertj.core.api.Assertions.assertThat;

class ExternalConfigurationTests {
    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(BootstrapProperties.class)
    static class BootstrapConfiguration {
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(ClientSeedProperties.class)
    static class ClientConfiguration {
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(TokenAudienceProperties.class)
    static class AudienceConfiguration {
    }

    @Test
    void bootstrapBindsExternalValuesAndRejectsMissingSecret() {
        var runner = new ApplicationContextRunner().withUserConfiguration(BootstrapConfiguration.class)
                .withPropertyValues("app.iam.bootstrap.actor=deployment",
                        "app.iam.bootstrap.users[0].username=operator", "app.iam.bootstrap.users[0].email=operator@example.com",
                        "app.iam.bootstrap.users[0].given-name=Service", "app.iam.bootstrap.users[0].family-name=Operator",
                        "app.iam.bootstrap.users[0].roles[0]=ADMIN");
        runner.run(context -> assertThat(context).hasFailed());
        runner.withPropertyValues("app.iam.bootstrap.users[0].password=external-secret").run(context -> {
            assertThat(context).hasNotFailed();
            var properties = context.getBean(BootstrapProperties.class);
            assertThat(properties.users().get(0).username()).isEqualTo("operator");
            assertThat(properties.toString()).doesNotContain("external-secret");
            assertThat(properties.users().get(0).toString()).doesNotContain("external-secret");
        });
    }

    @Test
    void clientConfigurationRejectsRelativeCallbacks() {
        var runner = new ApplicationContextRunner().withUserConfiguration(ClientConfiguration.class)
                .withPropertyValues("app.iam.clients.oidc.id=custom-browser", "app.iam.clients.oidc.secret=external-secret",
                        "app.iam.clients.oidc.scopes[0]=openid", "app.iam.clients.oidc.logout-redirect-uris[0]=https://app.example/logout",
                        "app.iam.clients.services[0].id=custom-service", "app.iam.clients.services[0].secret=service-secret",
                        "app.iam.clients.services[0].scopes[0]=catalog.read");
        runner.withPropertyValues("app.iam.clients.oidc.redirect-uris[0]=/callback")
                .run(context -> assertThat(context).hasFailed());
        runner.withPropertyValues("app.iam.clients.oidc.redirect-uris[0]=https://app.example/callback").run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(ClientSeedProperties.class).oidc().id()).isEqualTo("custom-browser");
        });
    }

    @Test
    void audienceRulesBindCustomServicesAndRejectAmbiguousSelectors() {
        var runner = new ApplicationContextRunner().withUserConfiguration(AudienceConfiguration.class)
                .withPropertyValues("app.iam.token.audience-rules[0].client-id=catalog-client",
                        "app.iam.token.audience-rules[0].audiences[0]=inventory-api");
        runner.run(context -> {
            assertThat(context).hasNotFailed();
            var rule = context.getBean(TokenAudienceProperties.class).audienceRules().get(0);
            assertThat(rule.matches("catalog-client", Set.of())).isTrue();
            assertThat(rule.matches("other-client", Set.of())).isFalse();
            assertThat(rule.audiences()).containsExactly("inventory-api");
        });
        runner.withPropertyValues("app.iam.token.audience-rules[0].any-scopes[0]=catalog.read")
                .run(context -> assertThat(context).hasFailed());
    }
}
