package istad.ha.iamservice.application.usecase;

import java.util.UUID;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.result.UserAuthoritiesResult;
import istad.ha.iamservice.application.support.UseCaseContext;

@RequiredArgsConstructor
public final class GetUserAuthoritiesUseCase {
    @NonNull
    private final UseCaseContext context;

    public UserAuthoritiesResult execute(UUID userUuid) {
        return context.transactions().read(() -> context.authorities(context.user(userUuid)));
    }
}
