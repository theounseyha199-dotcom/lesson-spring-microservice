package istad.ha.iamservice.infrastructure.config;

import java.net.URI;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.authorization.client.*;

import istad.ha.iamservice.infrastructure.init.InitRegisteredClient;
import istad.ha.iamservice.infrastructure.properties.ClientSeedProperties;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ClientSeedConfigTests {
    @Test
    void freshSeedsHonorExternallyConfiguredIdentityCallbacksAndSecrets() {
        var clients = mock(RegisteredClientRepository.class);
        var encoder = mock(PasswordEncoder.class);
        when(encoder.encode(anyString())).thenAnswer(call -> "encoded:" + call.getArgument(0));
        var properties = new ClientSeedProperties(new ClientSeedProperties.Oidc("configured-client", "test-oidc",
                Set.of("openid", "profile"), List.of(URI.create("http://localhost/callback"), URI.create("http://localhost/postman")),
                List.of(URI.create("http://localhost/logout"))), List.of(
                new ClientSeedProperties.ServiceClient("configured-registrar", "test-registrar", Set.of("client.create")),
                new ClientSeedProperties.ServiceClient("configured-order", "test-order", Set.of("customer.read")),
                new ClientSeedProperties.ServiceClient("configured-postman", "test-postman", Set.of("api.read"))));
        new InitRegisteredClient(clients, encoder, properties).run(null);
        var saved = ArgumentCaptor.forClass(RegisteredClient.class);
        verify(clients, times(4)).save(saved.capture());
        var oidc = saved.getAllValues().stream().filter(c -> c.getClientId().equals("configured-client")).findFirst().orElseThrow();
        assertEquals(java.util.Set.of("http://localhost/callback", "http://localhost/postman"), oidc.getRedirectUris());
        assertEquals(java.util.Set.of("http://localhost/logout"), oidc.getPostLogoutRedirectUris());
        assertEquals("encoded:test-oidc", oidc.getClientSecret());
        assertEquals("encoded:test-postman", saved.getAllValues().stream().filter(c -> c.getClientId().equals("configured-postman")).findFirst().orElseThrow().getClientSecret());
    }
}
