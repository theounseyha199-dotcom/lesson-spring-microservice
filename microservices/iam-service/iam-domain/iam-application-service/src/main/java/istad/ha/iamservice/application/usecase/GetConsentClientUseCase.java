package istad.ha.iamservice.application.usecase;

import java.util.Set;

import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.port.ConnectedApplications;
import istad.ha.iamservice.application.result.ConnectedAppResult;

@RequiredArgsConstructor
public final class GetConsentClientUseCase {
    private final ConnectedApplications applications;

    public ConnectedAppResult execute(String clientId, Set<String> scopes) {
        return applications.describe(clientId, scopes);
    }
}
