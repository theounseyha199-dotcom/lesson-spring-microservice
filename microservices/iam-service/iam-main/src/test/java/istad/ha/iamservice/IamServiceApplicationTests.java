package istad.ha.iamservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.test.web.servlet.MockMvc;

import istad.ha.iamservice.infrastructure.init.InitRegisteredClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class IamServiceApplicationTests extends IamIntegrationTestSupport {
    @Autowired
    RegisteredClientRepository clients;
    @Autowired
    InitRegisteredClient initializer;
    @Autowired
    PasswordEncoder encoder;
    @Autowired
    MockMvc mvc;
    @org.springframework.boot.test.web.server.LocalServerPort
    int port;

    @Test
    void loginRendersReactSpaThroughEmbeddedServerWithoutForwardingToItself() throws Exception {
        var response = java.net.http.HttpClient.newHttpClient().send(
                java.net.http.HttpRequest.newBuilder(java.net.URI.create("http://localhost:" + port + "/login"))
                        .GET().build(), java.net.http.HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("<div id=\"root\"></div>"));
        assertTrue(response.body().contains("ISTAD IAM Console"));
    }

    @Test
    void migrationAndSeedingWorkAndRepeatedStartupPreservesClient() {
        var client = clients.findByClientId("oidc-client");
        assertNotNull(client);
        assertTrue(encoder.matches("test-secret", client.getClientSecret()));
        assertTrue(client.getClientSettings().isRequireProofKey());
        initializer.run(new DefaultApplicationArguments());
        var existing = clients.findByClientId("oidc-client");
        assertEquals(client.getId(), existing.getId());
        assertEquals(client.getClientSecret(), existing.getClientSecret());
    }

    @Test
    void serviceClientsAreSeededWithSeparateScopesAndPreservedSecrets() {
        var order = clients.findByClientId("order-service");
        assertNotNull(order);
        assertTrue(encoder.matches("test-order-secret", order.getClientSecret()));
        assertEquals(java.util.Set.of("customer.read", "customer.write"), order.getScopes());
        assertTrue(order.getAuthorizationGrantTypes().contains(
                org.springframework.security.oauth2.core.AuthorizationGrantType.CLIENT_CREDENTIALS));
        var postman = clients.findByClientId("postman-client");
        assertEquals(java.util.Set.of("api.read", "api.write"), postman.getScopes());
        initializer.run(new DefaultApplicationArguments());
        assertEquals(order.getId(), clients.findByClientId("order-service").getId());
        assertEquals(order.getClientSecret(), clients.findByClientId("order-service").getClientSecret());
    }

    @Test
    void discoveryAndLoginAreAvailable() throws Exception {
        mvc.perform(get("/.well-known/openid-configuration"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.issuer").value("http://localhost:9000"));
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/oauth2/authorize").with(request -> {
                            request.setServerPort(9000);
                            return request;
                        })
                        .queryParam("response_type", "code").queryParam("client_id", "oidc-client")
                        .queryParam("redirect_uri", "https://oauth.pstmn.io/v1/browser-callback")
                        .queryParam("scope", "openid profile").queryParam("state", "test-state")
                        .queryParam("code_challenge", "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM")
                        .queryParam("code_challenge_method", "S256")
                        .accept(org.springframework.http.MediaType.TEXT_HTML))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void unprovisionedProviderPrincipalsCannotOpenProtectedConsentApi() throws Exception {
        mvc.perform(get("/web-api/consent")
                        .param("client_id", "oidc-client").param("scope", "openid").param("state", "s1")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("facebook-user")))
                .andExpect(status().isForbidden());
    }

    @Test
    void reactSpaLoginAndWebSessionExposeCsrfAndProviders() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"));
        mvc.perform(get("/web-api/session"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(false))
                .andExpect(jsonPath("$.csrfParameterName").value("_csrf"))
                .andExpect(jsonPath("$.csrfToken").isNotEmpty())
                .andExpect(jsonPath("$.providers", org.hamcrest.Matchers.hasItems("google", "github", "facebook", "telegram")));
    }

    @Test
    void loginAuthenticatesAndRejectsBadCredentialsAndMissingCsrf() throws Exception {
        var page = mvc.perform(get("/web-api/session")).andReturn();
        var session = (org.springframework.mock.web.MockHttpSession) page.getRequest().getSession();
        var csrf = (org.springframework.security.web.csrf.CsrfToken) page.getRequest().getAttribute("_csrf");
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/login")
                        .session(session).param(csrf.getParameterName(), csrf.getToken())
                        .param("username", "user").param("password", "wrong"))
                .andExpect(redirectedUrl("/login?error"));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/login")
                        .session(session).param(csrf.getParameterName(), csrf.getToken())
                        .param("username", "user").param("password", "password"))
                .andExpect(redirectedUrl("/account/profile"));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/login")
                        .param("username", "user").param("password", "password"))
                .andExpect(status().isForbidden());
    }

    @Test
    void facebookLoginStartsAuthorizationAndHandlesCancellation() throws Exception {
        var response = mvc.perform(get("/oauth2/authorization/facebook"))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse();
        var location = org.springframework.web.util.UriComponentsBuilder
                .fromUriString(response.getHeader("Location")).build();
        var params = location.getQueryParams();
        assertEquals("www.facebook.com", location.getHost());
        assertEquals("/dialog/oauth", location.getPath());
        assertEquals("test-facebook", params.getFirst("client_id"));
        assertEquals("code", params.getFirst("response_type"));
        assertEquals("http://localhost/login/oauth2/code/facebook",
                params.getFirst("redirect_uri"));
        assertNotNull(params.getFirst("state"));
        assertTrue(params.getFirst("scope").contains("public_profile"));
        assertEquals("public_profile", params.getFirst("scope"));
        assertFalse(params.containsKey("client_secret"));
        mvc.perform(get("/login/oauth2/code/facebook").param("error", "access_denied"))
                .andExpect(redirectedUrl("/login?oauth2error"));
    }

    @Test
    void telegramLoginStartsOidcAuthorization() throws Exception {
        mvc.perform(get("/oauth2/authorization/telegram"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("https://oauth.telegram.org/auth?")))
                .andExpect(header().string("Location", org.hamcrest.Matchers.containsString("scope=openid%20profile")))
                .andExpect(header().string("Location", org.hamcrest.Matchers.containsString("client_id=test-telegram")))
                .andExpect(header().string("Location", org.hamcrest.Matchers.containsString("code_challenge=")))
                .andExpect(header().string("Location", org.hamcrest.Matchers.containsString("code_challenge_method=S256")))
                .andExpect(header().string("Location", org.hamcrest.Matchers.containsString("redirect_uri=http://localhost/login/oauth2/code/telegram")))
                .andExpect(header().string("Location", org.hamcrest.Matchers.containsString("state=")));
        mvc.perform(get("/login/oauth2/code/telegram").param("error", "access_denied"))
                .andExpect(redirectedUrl("/login?oauth2error"));
    }

    @Test
    void providerLoginStartsAuthorizationAndFailureReturnsToForm() throws Exception {
        for (String provider : java.util.List.of("github", "google")) {
            mvc.perform(get("/oauth2/authorization/" + provider))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(header().string("Location", org.hamcrest.Matchers.containsString(
                            provider.equals("github") ? "github.com/login/oauth/authorize" : "accounts.google.com")));
        }
        mvc.perform(get("/login/oauth2/code/github").param("error", "access_denied"))
                .andExpect(redirectedUrl("/login?oauth2error"));
        mvc.perform(get("/login?oauth2error"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"));
    }

    @Test
    void trustedProxyHttpsProducesHttpsProviderCallbacksAndLocalHttpStillWorks() throws Exception {
        var http = java.net.http.HttpClient.newBuilder().followRedirects(java.net.http.HttpClient.Redirect.NEVER).build();
        for (String provider : java.util.List.of("google", "github")) {
            var forwarded = java.net.http.HttpRequest.newBuilder(java.net.URI.create("http://localhost:" + port + "/oauth2/authorization/" + provider))
                    .header("X-Forwarded-Proto", "https").header("X-Forwarded-Host", "public-iam.example.com")
                    .header("X-Forwarded-Port", "443").header("X-Forwarded-For", "198.51.100.40").GET().build();
            var response = http.send(forwarded, java.net.http.HttpResponse.BodyHandlers.discarding());
            assertEquals(302, response.statusCode());
            String location = java.net.URLDecoder.decode(response.headers().firstValue("Location").orElseThrow(), java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(location.contains("redirect_uri=https://public-iam.example.com/login/oauth2/code/" + provider), location);
            var direct = http.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create("http://localhost:" + port + "/oauth2/authorization/" + provider)).GET().build(), java.net.http.HttpResponse.BodyHandlers.discarding());
            String directLocation = java.net.URLDecoder.decode(direct.headers().firstValue("Location").orElseThrow(), java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(directLocation.contains("redirect_uri=http://localhost:" + port + "/login/oauth2/code/" + provider), directLocation);
        }
    }

}
