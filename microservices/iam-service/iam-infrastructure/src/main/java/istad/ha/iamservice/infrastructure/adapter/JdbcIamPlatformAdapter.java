package istad.ha.iamservice.infrastructure.adapter;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import istad.ha.iamservice.application.command.ResetUserPasswordCommand;
import istad.ha.iamservice.application.exception.ApplicationException;
import istad.ha.iamservice.application.port.IamPlatformPort;
import istad.ha.iamservice.application.port.UserRepository;
import istad.ha.iamservice.application.result.IamPlatformModels.*;
import istad.ha.iamservice.application.result.PageResult;
import istad.ha.iamservice.application.usecase.DisableUserUseCase;
import istad.ha.iamservice.application.usecase.ResetUserPasswordUseCase;
import istad.ha.iamservice.domain.rule.Checks;

@Component
@RequiredArgsConstructor
public class JdbcIamPlatformAdapter implements IamPlatformPort {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final JdbcOperations jdbc;
    private final RegisteredClientRepository clients;
    private final OAuth2AuthorizationService authorizations;
    private final PasswordEncoder encoder;
    private final UserRepository users;
    private final DisableUserUseCase disableUser;
    private final ResetUserPasswordUseCase resetUserPassword;
    private final Clock clock;

    @Override
    @Transactional
    public void recordActivity(String subject, String event, boolean success, String ip, String device, String target) {
        String safeSubject = trimTo(subject == null || subject.isBlank() ? "anonymous" : subject, 100);
        String safeEvent = trimTo(event == null || event.isBlank() ? "UNKNOWN" : event, 200);
        jdbc.update(
                "INSERT INTO iam_activity (subject, event, success, ip, device, occurred_at, target) VALUES (?, ?, ?, ?, ?, ?, ?)",
                safeSubject, safeEvent, success, trimTo(ip, 100), trimTo(device, 512),
                Timestamp.from(clock.instant()), trimTo(target, 200));
    }

    @Override
    @Transactional
    public void recordSessionMetadata(String sessionKey, String ip, String device) {
        if (sessionKey == null || sessionKey.isBlank()) return;
        String key = sha256(sessionKey);
        int updated = jdbc.update("UPDATE iam_session_metadata SET ip = ?, device = ? WHERE session_key = ?",
                trimTo(ip, 100), trimTo(device, 512), key);
        if (updated == 0) {
            jdbc.update("INSERT INTO iam_session_metadata (session_key, ip, device, created_at) VALUES (?, ?, ?, ?)",
                    key, trimTo(ip, 100), trimTo(device, 512), Timestamp.from(clock.instant()));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<ActivityRecord> listActivity(String subject, String eventCategory, Boolean success, String search, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        var where = new StringBuilder(" WHERE 1=1");
        var args = new ArrayList<Object>();
        if (subject != null && !subject.isBlank()) {
            where.append(" AND (LOWER(subject) = LOWER(?) OR LOWER(target) = LOWER(?))");
            args.add(subject.strip());
            args.add(subject.strip());
        }
        if ("LOGIN".equalsIgnoreCase(eventCategory)) {
            where.append(" AND event IN ('LOGIN', 'SOCIAL_LOGIN', 'LOGIN_FAILED')");
        } else if ("SECURITY".equalsIgnoreCase(eventCategory)) {
            where.append(" AND event NOT IN ('LOGIN', 'SOCIAL_LOGIN', 'LOGIN_FAILED')");
        } else if (eventCategory != null && !eventCategory.isBlank()) {
            where.append(" AND LOWER(event) LIKE LOWER(?)");
            args.add("%" + eventCategory.strip() + "%");
        }
        if (success != null) {
            where.append(" AND success = ?");
            args.add(success);
        }
        if (search != null && !search.isBlank()) {
            String pattern = "%" + search.strip() + "%";
            where.append(" AND (LOWER(subject) LIKE LOWER(?) OR LOWER(event) LIKE LOWER(?) OR LOWER(COALESCE(target, '')) LIKE LOWER(?) OR LOWER(COALESCE(ip, '')) LIKE LOWER(?))");
            args.add(pattern);
            args.add(pattern);
            args.add(pattern);
            args.add(pattern);
        }

        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM iam_activity" + where, Long.class, args.toArray());
        long totalCount = total == null ? 0L : total;

        var pageArgs = new ArrayList<Object>(args);
        pageArgs.add(safeSize);
        pageArgs.add(safePage * safeSize);

        var rows = jdbc.query(
                "SELECT id, subject, event, success, ip, device, occurred_at, target FROM iam_activity"
                        + where + " ORDER BY occurred_at DESC, id DESC LIMIT ? OFFSET ?",
                (rs, rowNum) -> {
                    boolean ok = rs.getBoolean("success");
                    String ev = rs.getString("event");
                    boolean suspicious = !ok && (ev.startsWith("LOGIN") || ev.contains("DENIED"));
                    return new ActivityRecord(
                            rs.getLong("id"),
                            rs.getString("subject"),
                            ev,
                            ok,
                            rs.getString("ip"),
                            rs.getString("device"),
                            toInstant(rs.getTimestamp("occurred_at")),
                            rs.getString("target"),
                            suspicious);
                },
                pageArgs.toArray());

        return PageResult.of(rows, safePage, safeSize, totalCount);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SessionInfo> listUserSessions(String username, String currentTokenValue) {
        if (username == null || username.isBlank()) return List.of();
        Instant now = clock.instant();
        // Pull latest login metadata for this user as fallback device/ip when per-auth metadata is absent.
        var lastLogin = jdbc.query(
                "SELECT ip, device FROM iam_activity WHERE LOWER(subject) = LOWER(?) AND success = true ORDER BY occurred_at DESC LIMIT 1",
                (rs, rowNum) -> new String[]{rs.getString("ip"), rs.getString("device")},
                username);
        String fallbackIp = lastLogin.isEmpty() ? "127.0.0.1" : nonEmpty(lastLogin.get(0)[0], "127.0.0.1");
        String fallbackDevice = lastLogin.isEmpty() ? "Browser session" : nonEmpty(lastLogin.get(0)[1], "Browser session");

        return jdbc.query(
                "SELECT a.id, a.registered_client_id, a.access_token_value, a.access_token_issued_at, "
                        + "a.access_token_expires_at, a.refresh_token_issued_at, a.refresh_token_expires_at, "
                        + "m.ip, m.device, m.created_at "
                        + "FROM oauth2_authorization a "
                        + "LEFT JOIN iam_session_metadata m ON m.session_key = a.id "
                        + "WHERE a.principal_name = ? "
                        + "ORDER BY COALESCE(a.access_token_issued_at, a.refresh_token_issued_at) DESC",
                (rs, rowNum) -> {
                    String id = rs.getString("id");
                    String clientDbId = rs.getString("registered_client_id");
                    var client = clients.findById(clientDbId);
                    String clientId = client != null ? client.getClientId() : clientDbId;
                    String clientName = client != null ? client.getClientName() : clientId;
                    Instant accessIssued = toInstant(rs.getTimestamp("access_token_issued_at"));
                    Instant refreshIssued = toInstant(rs.getTimestamp("refresh_token_issued_at"));
                    Instant accessExpires = toInstant(rs.getTimestamp("access_token_expires_at"));
                    Instant refreshExpires = toInstant(rs.getTimestamp("refresh_token_expires_at"));
                    Instant issuedAt = accessIssued != null ? accessIssued : (refreshIssued != null ? refreshIssued : now);
                    Instant expiresAt = refreshExpires != null ? refreshExpires : accessExpires;
                    Instant lastActivity = accessIssued != null ? accessIssued : issuedAt;
                    String ip = nonEmpty(rs.getString("ip"), fallbackIp);
                    String device = nonEmpty(rs.getString("device"), fallbackDevice);
                    String tokenVal = rs.getString("access_token_value");
                    boolean isCurrent = currentTokenValue != null && !currentTokenValue.isBlank() && currentTokenValue.equals(tokenVal);
                    return new SessionInfo(id, clientId, clientName, ip, device, deriveLocation(ip),
                            issuedAt, expiresAt, lastActivity, isCurrent);
                },
                username);
    }

    @Override
    @Transactional
    public void revokeUserSession(String username, String sessionId) {
        var auth = authorizations.findById(sessionId);
        if (auth == null || !username.equals(auth.getPrincipalName())) {
            throw new ApplicationException("not_found", "Session not found");
        }
        authorizations.remove(auth);
        jdbc.update("DELETE FROM iam_session_metadata WHERE session_key = ?", sessionId);
    }

    @Override
    @Transactional
    public int revokeAllUserSessions(String username) {
        var ids = jdbc.queryForList("SELECT id FROM oauth2_authorization WHERE principal_name = ?", String.class, username);
        int count = 0;
        for (String id : ids) {
            var auth = authorizations.findById(id);
            if (auth != null) {
                authorizations.remove(auth);
                jdbc.update("DELETE FROM iam_session_metadata WHERE session_key = ?", id);
                count++;
            }
        }
        return count;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DeactivationRequestResult> findDeactivationRequest(UUID subject) {
        var rows = jdbc.query(
                "SELECT d.subject, u.username, u.email, d.reason, d.requested_at, d.status, d.reviewed_by, d.reviewed_at, d.review_note, d.version "
                        + "FROM iam_deactivation_request d LEFT JOIN users u ON u.uuid = d.subject WHERE d.subject = ?",
                (rs, rowNum) -> mapDeactivation(rs),
                subject);
        return rows.stream().findFirst();
    }

    @Override
    @Transactional
    public DeactivationRequestResult submitDeactivationRequest(UUID subject, String reason) {
        String cleanReason = Checks.text(reason, "reason", 500);
        Instant now = clock.instant();
        var existing = findDeactivationRequest(subject);
        if (existing.isPresent()) {
            jdbc.update(
                    "UPDATE iam_deactivation_request SET reason = ?, requested_at = ?, status = 'PENDING', reviewed_by = NULL, reviewed_at = NULL, review_note = NULL, version = version + 1 WHERE subject = ?",
                    cleanReason, Timestamp.from(now), subject);
        } else {
            jdbc.update(
                    "INSERT INTO iam_deactivation_request (subject, reason, requested_at, status, version) VALUES (?, ?, ?, 'PENDING', 0)",
                    subject, cleanReason, Timestamp.from(now));
        }
        return findDeactivationRequest(subject).orElseThrow();
    }

    @Override
    @Transactional
    public void cancelDeactivationRequest(UUID subject) {
        int removed = jdbc.update("DELETE FROM iam_deactivation_request WHERE subject = ? AND status = 'PENDING'", subject);
        if (removed == 0) throw new ApplicationException("not_found", "No pending deactivation request found");
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeactivationRequestResult> listDeactivationRequests(String status) {
        if (status != null && !status.isBlank()) {
            return jdbc.query(
                    "SELECT d.subject, u.username, u.email, d.reason, d.requested_at, d.status, d.reviewed_by, d.reviewed_at, d.review_note, d.version "
                            + "FROM iam_deactivation_request d LEFT JOIN users u ON u.uuid = d.subject WHERE d.status = ? ORDER BY d.requested_at DESC",
                    (rs, rowNum) -> mapDeactivation(rs),
                    status.strip().toUpperCase(Locale.ROOT));
        }
        return jdbc.query(
                "SELECT d.subject, u.username, u.email, d.reason, d.requested_at, d.status, d.reviewed_by, d.reviewed_at, d.review_note, d.version "
                        + "FROM iam_deactivation_request d LEFT JOIN users u ON u.uuid = d.subject ORDER BY d.requested_at DESC",
                (rs, rowNum) -> mapDeactivation(rs));
    }

    @Override
    @Transactional
    public DeactivationRequestResult reviewDeactivationRequest(UUID subject, UUID reviewer, boolean approve, String reviewNote) {
        var existing = findDeactivationRequest(subject)
                .orElseThrow(() -> new ApplicationException("not_found", "Deactivation request not found"));
        if (!"PENDING".equals(existing.status())) {
            throw new ApplicationException("conflict", "Deactivation request has already been reviewed");
        }
        String newStatus = approve ? "APPROVED" : "REJECTED";
        jdbc.update(
                "UPDATE iam_deactivation_request SET status = ?, reviewed_by = ?, reviewed_at = ?, review_note = ?, version = version + 1 WHERE subject = ?",
                newStatus, reviewer, Timestamp.from(clock.instant()), trimTo(reviewNote, 500), subject);
        if (approve) {
            disableUser.execute(subject);
            users.findByUuid(subject).ifPresent(u -> revokeAllUserSessions(u.username()));
        }
        return findDeactivationRequest(subject).orElseThrow();
    }

    @Override
    @Transactional
    public WorkspacePolicyResult getWorkspacePolicy() {
        var rows = jdbc.query(
                "SELECT session_minutes, access_minutes, refresh_minutes, password_minimum, require_number, require_uppercase, require_consent, version "
                        + "FROM iam_workspace_policy WHERE id = 1",
                (rs, rowNum) -> new WorkspacePolicyResult(
                        rs.getInt("session_minutes"),
                        rs.getInt("access_minutes"),
                        rs.getInt("refresh_minutes"),
                        rs.getInt("password_minimum"),
                        rs.getBoolean("require_number"),
                        rs.getBoolean("require_uppercase"),
                        rs.getBoolean("require_consent"),
                        rs.getLong("version")));
        if (!rows.isEmpty()) return rows.get(0);
        jdbc.update("INSERT INTO iam_workspace_policy (id) VALUES (1)");
        return new WorkspacePolicyResult(30, 5, 1440, 8, false, false, true, 0L);
    }

    @Override
    @Transactional
    public WorkspacePolicyResult updateWorkspacePolicy(WorkspacePolicyResult policy) {
        Checks.require(policy.sessionMinutes() >= 5 && policy.sessionMinutes() <= 1440, "validation", "Session minutes must be between 5 and 1440");
        Checks.require(policy.accessMinutes() >= 1 && policy.accessMinutes() <= 60, "validation", "Access token minutes must be between 1 and 60");
        Checks.require(policy.refreshMinutes() >= 5 && policy.refreshMinutes() <= 43200, "validation", "Refresh token minutes must be between 5 and 43200");
        Checks.require(policy.passwordMinimum() >= 8 && policy.passwordMinimum() <= 64, "validation", "Minimum password length must be between 8 and 64");
        getWorkspacePolicy();
        jdbc.update(
                "UPDATE iam_workspace_policy SET session_minutes = ?, access_minutes = ?, refresh_minutes = ?, "
                        + "password_minimum = ?, require_number = ?, require_uppercase = ?, require_consent = ?, version = version + 1 WHERE id = 1",
                policy.sessionMinutes(), policy.accessMinutes(), policy.refreshMinutes(),
                policy.passwordMinimum(), policy.requireNumber(), policy.requireUppercase(), policy.requireConsent());
        return getWorkspacePolicy();
    }

    @Override
    @Transactional(readOnly = true)
    public List<OAuthClientResult> listClients(String search) {
        var ids = jdbc.queryForList("SELECT id FROM oauth2_registered_client ORDER BY client_id ASC", String.class);
        String filter = search == null ? "" : search.strip().toLowerCase(Locale.ROOT);
        var result = new ArrayList<OAuthClientResult>();
        for (String id : ids) {
            var rc = clients.findById(id);
            if (rc == null) continue;
            if (!filter.isEmpty() && !rc.getClientId().toLowerCase(Locale.ROOT).contains(filter)
                    && !rc.getClientName().toLowerCase(Locale.ROOT).contains(filter)) continue;
            result.add(mapClient(rc));
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public OAuthClientResult getClient(String id) {
        var rc = clients.findById(id);
        if (rc == null) rc = clients.findByClientId(id);
        if (rc == null) throw new ApplicationException("not_found", "OAuth2 client not found");
        return mapClient(rc);
    }

    @Override
    @Transactional
    public OAuthClientCreatedResult createClient(OAuthClientCommand command) {
        String clientId = Checks.text(command.clientId(), "clientId", 100);
        if (clients.findByClientId(clientId) != null) {
            throw new ApplicationException("conflict", "Client ID already exists");
        }
        String clientName = command.clientName() == null || command.clientName().isBlank()
                ? clientId : Checks.text(command.clientName(), "clientName", 200);
        String plainSecret = null;
        if (command.confidential()) {
            plainSecret = (command.clientSecret() != null && !command.clientSecret().isBlank())
                    ? command.clientSecret().strip()
                    : generateSecret();
        }
        String id = UUID.randomUUID().toString();
        var rc = buildRegisteredClient(id, clientId, clientName, plainSecret == null ? null : encoder.encode(plainSecret),
                clock.instant(), command);
        clients.save(rc);
        return new OAuthClientCreatedResult(mapClient(clients.findById(id)), plainSecret);
    }

    @Override
    @Transactional
    public OAuthClientResult updateClient(String id, OAuthClientCommand command) {
        var existing = clients.findById(id);
        if (existing == null) throw new ApplicationException("not_found", "OAuth2 client not found");
        String clientId = command.clientId() == null || command.clientId().isBlank()
                ? existing.getClientId() : Checks.text(command.clientId(), "clientId", 100);
        if (!clientId.equals(existing.getClientId()) && clients.findByClientId(clientId) != null) {
            throw new ApplicationException("conflict", "Client ID already exists");
        }
        String clientName = command.clientName() == null || command.clientName().isBlank()
                ? existing.getClientName() : Checks.text(command.clientName(), "clientName", 200);
        String encodedSecret = existing.getClientSecret();
        if (!command.confidential()) {
            encodedSecret = null;
        } else if (command.clientSecret() != null && !command.clientSecret().isBlank()) {
            encodedSecret = encoder.encode(command.clientSecret().strip());
        } else if (encodedSecret == null) {
            encodedSecret = encoder.encode(generateSecret());
        }
        var updated = buildRegisteredClient(existing.getId(), clientId, clientName, encodedSecret,
                existing.getClientIdIssuedAt() == null ? clock.instant() : existing.getClientIdIssuedAt(), command);
        clients.save(updated);
        return mapClient(clients.findById(existing.getId()));
    }

    @Override
    @Transactional
    public OAuthClientCreatedResult rotateClientSecret(String id) {
        var existing = clients.findById(id);
        if (existing == null) throw new ApplicationException("not_found", "OAuth2 client not found");
        String newSecret = generateSecret();
        var updated = RegisteredClient.from(existing)
                .clientSecret(encoder.encode(newSecret))
                .build();
        clients.save(updated);
        return new OAuthClientCreatedResult(mapClient(clients.findById(id)), newSecret);
    }

    @Override
    @Transactional
    public void deleteClient(String id) {
        var existing = clients.findById(id);
        if (existing == null) throw new ApplicationException("not_found", "OAuth2 client not found");
        jdbc.update("DELETE FROM oauth2_authorization WHERE registered_client_id = ?", id);
        jdbc.update("DELETE FROM oauth2_authorization_consent WHERE registered_client_id = ?", id);
        jdbc.update("DELETE FROM oauth2_registered_client WHERE id = ?", id);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminOverviewResult getAdminOverview() {
        long totalUsers = scalarLong("SELECT COUNT(*) FROM users WHERE deleted_at IS NULL");
        long activeUsers = scalarLong("SELECT COUNT(*) FROM users WHERE deleted_at IS NULL AND enabled = true");
        long lockedUsers = scalarLong("SELECT COUNT(*) FROM users WHERE deleted_at IS NULL AND account_non_locked = false");
        long totalRoles = scalarLong("SELECT COUNT(*) FROM roles WHERE deleted_at IS NULL");
        long totalPermissions = scalarLong("SELECT COUNT(*) FROM permissions WHERE deleted_at IS NULL");
        long totalClients = scalarLong("SELECT COUNT(*) FROM oauth2_registered_client");
        long pendingDeactivations = scalarLong("SELECT COUNT(*) FROM iam_deactivation_request WHERE status = 'PENDING'");
        long recentFailedLogins = scalarLong("SELECT COUNT(*) FROM iam_activity WHERE success = false AND event IN ('LOGIN', 'SOCIAL_LOGIN', 'LOGIN_FAILED')");
        var recent = listActivity(null, null, null, null, 0, 10).content();
        return new AdminOverviewResult(totalUsers, activeUsers, lockedUsers, totalRoles, totalPermissions,
                totalClients, pendingDeactivations, recentFailedLogins, recent);
    }

    @Override
    @Transactional
    public PasswordResetRequestResult requestPasswordReset(String identifier) {
        String clean = Checks.text(identifier, "identifier", 255);
        var user = users.findByUsernameOrEmail(clean)
                .orElseThrow(() -> new ApplicationException("not_found", "No active account matched that username or email"));
        String rawToken = generateSecret();
        Instant now = clock.instant();
        Instant expiresAt = now.plus(Duration.ofMinutes(30));
        jdbc.update("DELETE FROM password_reset_tokens WHERE user_uuid = ?", user.uuid());
        jdbc.update(
                "INSERT INTO password_reset_tokens (user_uuid, token_hash, email, expires_at, requested_at) VALUES (?, ?, ?, ?, ?)",
                user.uuid(), sha256(rawToken), user.email(), Timestamp.from(expiresAt), Timestamp.from(now));
        recordActivity(user.username(), "PASSWORD_RESET_REQUESTED", true, null, null, user.email());
        return new PasswordResetRequestResult(rawToken, expiresAt);
    }

    @Override
    @Transactional
    public void confirmPasswordReset(String token, String newPassword, String confirmPassword) {
        String cleanToken = Checks.text(token, "token", 255);
        var rows = jdbc.query(
                "SELECT user_uuid, expires_at FROM password_reset_tokens WHERE token_hash = ?",
                (rs, rowNum) -> Map.entry(UUID.fromString(rs.getString("user_uuid")), toInstant(rs.getTimestamp("expires_at"))),
                sha256(cleanToken));
        if (rows.isEmpty()) {
            throw new ApplicationException("validation", "Invalid or already used reset token");
        }
        var entry = rows.get(0);
        if (entry.getValue() == null || entry.getValue().isBefore(clock.instant())) {
            jdbc.update("DELETE FROM password_reset_tokens WHERE user_uuid = ?", entry.getKey());
            throw new ApplicationException("validation", "Reset token has expired");
        }
        validatePasswordAgainstPolicy(newPassword);
        resetUserPassword.execute(new ResetUserPasswordCommand(entry.getKey(), newPassword, confirmPassword));
        jdbc.update("DELETE FROM password_reset_tokens WHERE user_uuid = ?", entry.getKey());
        users.findByUuid(entry.getKey()).ifPresent(u -> recordActivity(u.username(), "PASSWORD_RESET", true, null, null, u.email()));
    }

    private void validatePasswordAgainstPolicy(String password) {
        var policy = getWorkspacePolicy();
        if (password == null || password.length() < policy.passwordMinimum()) {
            throw new ApplicationException("validation", "Password must be at least " + policy.passwordMinimum() + " characters");
        }
        if (policy.requireNumber() && password.chars().noneMatch(Character::isDigit)) {
            throw new ApplicationException("validation", "Password must contain at least one number");
        }
        if (policy.requireUppercase() && password.chars().noneMatch(Character::isUpperCase)) {
            throw new ApplicationException("validation", "Password must contain at least one uppercase letter");
        }
    }

    private RegisteredClient buildRegisteredClient(String id, String clientId, String clientName, String encodedSecret,
                                                   Instant issuedAt, OAuthClientCommand command) {
        var builder = RegisteredClient.withId(id)
                .clientId(clientId)
                .clientName(clientName)
                .clientIdIssuedAt(issuedAt);
        if (encodedSecret != null) {
            builder.clientSecret(encodedSecret);
        }
        Set<String> methods = command.authenticationMethods() == null || command.authenticationMethods().isEmpty()
                ? (command.confidential() ? Set.of("client_secret_basic") : Set.of("none"))
                : command.authenticationMethods();
        for (String method : methods) {
            builder.clientAuthenticationMethod(new ClientAuthenticationMethod(method));
        }
        Set<String> grants = command.grantTypes() == null || command.grantTypes().isEmpty()
                ? Set.of("authorization_code", "refresh_token")
                : command.grantTypes();
        for (String grant : grants) {
            builder.authorizationGrantType(new AuthorizationGrantType(grant));
        }
        if (command.redirectUris() != null) {
            command.redirectUris().stream().filter(s -> s != null && !s.isBlank()).map(String::strip).forEach(builder::redirectUri);
        }
        if (command.postLogoutRedirectUris() != null) {
            command.postLogoutRedirectUris().stream().filter(s -> s != null && !s.isBlank()).map(String::strip).forEach(builder::postLogoutRedirectUri);
        }
        Set<String> scopes = command.scopes() == null || command.scopes().isEmpty()
                ? Set.of("openid", "profile", "email")
                : command.scopes();
        scopes.stream().filter(s -> s != null && !s.isBlank()).map(String::strip).forEach(builder::scope);
        builder.clientSettings(ClientSettings.builder()
                .requireProofKey(command.requireProofKey())
                .requireAuthorizationConsent(command.requireAuthorizationConsent())
                .build());
        int accessMin = command.accessTokenMinutes() != null && command.accessTokenMinutes() >= 1 ? command.accessTokenMinutes() : 15;
        int refreshMin = command.refreshTokenMinutes() != null && command.refreshTokenMinutes() >= 5 ? command.refreshTokenMinutes() : 1440;
        builder.tokenSettings(TokenSettings.builder()
                .accessTokenTimeToLive(Duration.ofMinutes(accessMin))
                .refreshTokenTimeToLive(Duration.ofMinutes(refreshMin))
                .reuseRefreshTokens(false)
                .build());
        return builder.build();
    }

    private static OAuthClientResult mapClient(RegisteredClient rc) {
        var authMethods = new TreeSet<String>();
        rc.getClientAuthenticationMethods().forEach(m -> authMethods.add(m.getValue()));
        var grantTypes = new TreeSet<String>();
        rc.getAuthorizationGrantTypes().forEach(g -> grantTypes.add(g.getValue()));
        var tokenSettings = rc.getTokenSettings();
        long accessMinutes = tokenSettings != null && tokenSettings.getAccessTokenTimeToLive() != null
                ? tokenSettings.getAccessTokenTimeToLive().toMinutes() : 5;
        long refreshMinutes = tokenSettings != null && tokenSettings.getRefreshTokenTimeToLive() != null
                ? tokenSettings.getRefreshTokenTimeToLive().toMinutes() : 60;
        return new OAuthClientResult(
                rc.getId(),
                rc.getClientId(),
                rc.getClientName(),
                rc.getClientIdIssuedAt(),
                rc.getClientSecret() != null && !rc.getClientSecret().isBlank(),
                authMethods,
                grantTypes,
                new TreeSet<>(rc.getRedirectUris()),
                new TreeSet<>(rc.getPostLogoutRedirectUris()),
                new TreeSet<>(rc.getScopes()),
                rc.getClientSettings() != null && rc.getClientSettings().isRequireProofKey(),
                rc.getClientSettings() != null && rc.getClientSettings().isRequireAuthorizationConsent(),
                accessMinutes,
                refreshMinutes);
    }

    private static DeactivationRequestResult mapDeactivation(java.sql.ResultSet rs) throws java.sql.SQLException {
        String reviewedByRaw = rs.getString("reviewed_by");
        return new DeactivationRequestResult(
                UUID.fromString(rs.getString("subject")),
                rs.getString("username"),
                rs.getString("email"),
                rs.getString("reason"),
                toInstant(rs.getTimestamp("requested_at")),
                rs.getString("status"),
                reviewedByRaw == null ? null : UUID.fromString(reviewedByRaw),
                toInstant(rs.getTimestamp("reviewed_at")),
                rs.getString("review_note"),
                rs.getLong("version"));
    }

    private long scalarLong(String sql) {
        Long v = jdbc.queryForObject(sql, Long.class);
        return v == null ? 0L : v;
    }

    private static Instant toInstant(Timestamp ts) {
        return ts == null ? null : ts.toInstant();
    }

    private static String nonEmpty(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String trimTo(String value, int max) {
        if (value == null) return null;
        String s = value.strip();
        if (s.isEmpty()) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static String deriveLocation(String ip) {
        if (ip == null || ip.isBlank() || ip.startsWith("127.") || ip.equals("::1") || ip.equals("0:0:0:0:0:0:0:1")
                || ip.startsWith("10.") || ip.startsWith("192.168.")) {
            return "Local network";
        }
        return "External network";
    }

    private static String generateSecret() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String sha256(String input) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
            var sb = new StringBuilder(64);
            for (byte b : digest) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}
