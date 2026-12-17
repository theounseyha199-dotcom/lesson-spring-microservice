package istad.ha.iamservice.application.usecase;

import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.port.ConnectedApplications;

@RequiredArgsConstructor
public final class RevokeConnectedAppUseCase {
    private final ConnectedApplications applications;

    public void execute(String username, String applicationId) {
        applications.revoke(username, applicationId);
    }
}
