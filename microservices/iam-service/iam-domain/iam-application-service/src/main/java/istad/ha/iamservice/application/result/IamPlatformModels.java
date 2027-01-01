package istad.ha.iamservice.application.result;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class IamPlatformModels {
    private IamPlatformModels() {
    }

    public record SessionInfo(String id, String clientId, String clientName, String ip, String device, String location,
                              Instant issuedAt, Instant expiresAt, Instant lastActivityAt, boolean current) {
    }

    public record ActivityRecord(long id, String subject, String event, boolean success, String ip, String device,
                                 Instant occurredAt, String target, boolean suspicious) {
    }

    public record DeactivationRequestResult(UUID subject, String username, String email, String reason,
                                            Instant requestedAt, String status, UUID reviewedBy, Instant reviewedAt,
                                            String reviewNote, long version) {
    }

    public record WorkspacePolicyResult(int sessionMinutes, int accessMinutes, int refreshMinutes,
                                        int passwordMinimum, boolean requireNumber, boolean requireUppercase,
                                        boolean requireConsent, long version) {
    }

    public record OAuthClientResult(String id, String clientId, String clientName, Instant clientIdIssuedAt,
                                    boolean confidential, Set<String> authenticationMethods, Set<String> grantTypes,
                                    Set<String> redirectUris, Set<String> postLogoutRedirectUris, Set<String> scopes,
                                    boolean requireProofKey, boolean requireAuthorizationConsent,
                                    long accessTokenMinutes, long refreshTokenMinutes) {
    }

    public record OAuthClientCreatedResult(OAuthClientResult client, String plainSecret) {
    }

    public record OAuthClientCommand(String clientId, String clientName, String clientSecret, boolean confidential,
                                     Set<String> authenticationMethods, Set<String> grantTypes,
                                     Set<String> redirectUris, Set<String> postLogoutRedirectUris, Set<String> scopes,
                                     boolean requireProofKey, boolean requireAuthorizationConsent,
                                     Integer accessTokenMinutes, Integer refreshTokenMinutes) {
    }

    public record AdminOverviewResult(long totalUsers, long activeUsers, long lockedUsers, long totalRoles,
                                      long totalPermissions, long totalClients, long pendingDeactivations,
                                      long recentFailedLogins, List<ActivityRecord> recentActivities) {
    }

    public record PasswordResetRequestResult(String resetToken, Instant expiresAt) {
    }
}
