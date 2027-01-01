package istad.ha.iamservice.application.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import istad.ha.iamservice.application.result.IamPlatformModels.*;
import istad.ha.iamservice.application.result.PageResult;

public interface IamPlatformPort {
    void recordActivity(String subject, String event, boolean success, String ip, String device, String target);

    void recordSessionMetadata(String sessionKey, String ip, String device);

    PageResult<ActivityRecord> listActivity(String subject, String eventCategory, Boolean success, String search, int page, int size);

    List<SessionInfo> listUserSessions(String username, String currentTokenValue);

    void revokeUserSession(String username, String sessionId);

    int revokeAllUserSessions(String username);

    Optional<DeactivationRequestResult> findDeactivationRequest(UUID subject);

    DeactivationRequestResult submitDeactivationRequest(UUID subject, String reason);

    void cancelDeactivationRequest(UUID subject);

    List<DeactivationRequestResult> listDeactivationRequests(String status);

    DeactivationRequestResult reviewDeactivationRequest(UUID subject, UUID reviewer, boolean approve, String reviewNote);

    WorkspacePolicyResult getWorkspacePolicy();

    WorkspacePolicyResult updateWorkspacePolicy(WorkspacePolicyResult policy);

    List<OAuthClientResult> listClients(String search);

    OAuthClientResult getClient(String id);

    OAuthClientCreatedResult createClient(OAuthClientCommand command);

    OAuthClientResult updateClient(String id, OAuthClientCommand command);

    OAuthClientCreatedResult rotateClientSecret(String id);

    void deleteClient(String id);

    AdminOverviewResult getAdminOverview();

    PasswordResetRequestResult requestPasswordReset(String identifier);

    void confirmPasswordReset(String token, String newPassword, String confirmPassword);
}
