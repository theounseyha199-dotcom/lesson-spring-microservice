package istad.ha.iamservice.application.usecase;

import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.port.ConnectedApplications;

@RequiredArgsConstructor
public final class ListConnectedAppsUseCase {
    private final ConnectedApplications applications;

    public java.util.List<istad.ha.iamservice.application.result.ConnectedAppResult> execute(String username) {
        return applications.list(username);
    }
}
