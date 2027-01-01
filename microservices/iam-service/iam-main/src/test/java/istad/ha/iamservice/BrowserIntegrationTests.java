package istad.ha.iamservice;

import java.nio.charset.StandardCharsets;
import java.util.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.server.authorization.client.*;
import org.springframework.security.oauth2.server.authorization.settings.*;
import org.springframework.test.web.servlet.MockMvc;

import istad.ha.iamservice.application.command.RegisterUserCommand;
import istad.ha.iamservice.application.result.UserResult;
import istad.ha.iamservice.application.usecase.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests verifying the React SPA serving, role-based routing, CSRF-protected
 * session endpoints, and OAuth2 consent JSON APIs after replacing JTE with React.
 */
class BrowserIntegrationTests extends IamIntegrationTestSupport {
    static final String PASSWORD = "Str0ng!Pass2026";
    @Autowired
    MockMvc mvc;
    @Autowired
    ApplicationContext beans;

    <T> T use(Class<T> type) {
        return beans.getBean(type);
    }

    String unique() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    UserResult user() {
        String id = unique();
        return use(RegisterUserUseCase.class).execute(new RegisterUserCommand("u" + id, id + "@example.com", PASSWORD, PASSWORD, "Dara", "Sok", "en"));
    }

    MockHttpSession loginUser(UserResult user) throws Exception {
        return (MockHttpSession) mvc.perform(post("/login").with(csrf()).param("username", user.username()).param("password", PASSWORD))
                .andExpect(redirectedUrl("/account/profile")).andReturn().getRequest().getSession(false);
    }

    @Test
    void protectedRoutesRequireAuthAndReactSpaServesBuiltBundle() throws Exception {
        mvc.perform(get("/index.html")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("<div id=\"root\"></div>")));
        for (String publicRoute : List.of("/", "/login", "/register", "/forgot-password", "/auth/callback")) {
            mvc.perform(get(publicRoute)).andExpect(status().isOk()).andExpect(forwardedUrl("/index.html"));
        }
        for (String protectedRoute : List.of("/account/profile", "/admin/overview")) {
            mvc.perform(get(protectedRoute)).andExpect(status().is3xxRedirection());
        }
    }

    @Test
    void loginRoutesAdminToAdminOverviewAndUserToAccountProfileAndProtectsAdminRoute() throws Exception {
        var standard = user();
        var userSession = loginUser(standard);
        mvc.perform(get("/account/profile").session(userSession)).andExpect(status().isOk()).andExpect(forwardedUrl("/index.html"));
        mvc.perform(get("/admin/overview").session(userSession)).andExpect(status().isForbidden());
        mvc.perform(get("/web-api/session").session(userSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.isAdmin").value(false));

        // Background Chromium DevTools request must not become the post-login redirect target.
        var loginPage = mvc.perform(get("/web-api/session")).andExpect(status().isOk()).andReturn();
        var preSession = (MockHttpSession) loginPage.getRequest().getSession();
        mvc.perform(get("/.well-known/appspecific/com.chrome.devtools.json").session(preSession))
                .andExpect(status().isNotFound());
        var adminSession = (MockHttpSession) mvc.perform(post("/login").session(preSession).with(csrf())
                        .param("username", "admin").param("password", "test-admin-only"))
                .andExpect(redirectedUrl("/admin/overview")).andReturn().getRequest().getSession(false);

        mvc.perform(get("/admin/overview").session(adminSession)).andExpect(status().isOk()).andExpect(forwardedUrl("/index.html"));
        mvc.perform(get("/web-api/session").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.isAdmin").value(true));
    }

    @Test
    void iamWebOAuthClientIsSeededWithSameOriginPkceCallback() {
        var repo = use(RegisteredClientRepository.class);
        var iamWeb = repo.findByClientId("iam-web");
        assertNotNull(iamWeb);
        assertTrue(iamWeb.getClientSettings().isRequireProofKey());
        assertFalse(iamWeb.getClientSettings().isRequireAuthorizationConsent());
        assertTrue(iamWeb.getRedirectUris().contains("http://localhost:9000/auth/callback"));
        assertTrue(iamWeb.getScopes().containsAll(Set.of("openid", "profile", "email", "api.read", "api.write")));
    }

    @Test
    void consentApiReturnsClientMetadataAndRequiresValidSession() throws Exception {
        var standard = user();
        var session = loginUser(standard);
        var client = RegisteredClient.withId(UUID.randomUUID().toString())
                .clientId("consent-" + unique()).clientName("Demo App")
                .clientAuthenticationMethod(ClientAuthenticationMethod.NONE)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("http://127.0.0.1:8080/callback")
                .scope("openid").scope("profile").scope("email")
                .clientSettings(ClientSettings.builder().requireProofKey(true).requireAuthorizationConsent(true).build())
                .build();
        use(RegisteredClientRepository.class).save(client);

        mvc.perform(get("/web-api/consent").session(session)
                        .param("client_id", client.getClientId()).param("scope", "openid profile").param("state", "st-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clientId").value(client.getClientId()))
                .andExpect(jsonPath("$.clientName").value("Demo App"))
                .andExpect(jsonPath("$.state").value("st-123"))
                .andExpect(jsonPath("$.csrfToken").isNotEmpty());
    }

    @Test
    void passwordResetFlowWorksEndToEnd() throws Exception {
        var standard = user();
        var res = mvc.perform(post("/api/auth/password-reset/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"" + standard.username() + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resetToken").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String token = new tools.jackson.databind.ObjectMapper().readTree(res).get("resetToken").asText();

        mvc.perform(post("/api/auth/password-reset/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + token + "\",\"newPassword\":\"Reset!Pass2026\",\"confirmPassword\":\"Reset!Pass2026\"}"))
                .andExpect(status().isNoContent());

        mvc.perform(post("/login").with(csrf()).param("username", standard.username()).param("password", "Reset!Pass2026"))
                .andExpect(redirectedUrl("/account/profile"));
    }

    @Test
    void englishAndKhmerMessageBundlesStayInParity() throws Exception {
        var english = new Properties();
        var khmer = new Properties();
        try (var en = getClass().getResourceAsStream("/messages.properties"); var km = getClass().getResourceAsStream("/messages_km.properties")) {
            english.load(new java.io.InputStreamReader(en, StandardCharsets.UTF_8));
            khmer.load(new java.io.InputStreamReader(km, StandardCharsets.UTF_8));
        }
        assertEquals(english.keySet(), khmer.keySet());
    }
}
