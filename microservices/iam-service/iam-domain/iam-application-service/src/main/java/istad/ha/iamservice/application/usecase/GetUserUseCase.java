package istad.ha.iamservice.application.usecase;

import java.util.UUID;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.result.UserResult;
import istad.ha.iamservice.application.support.UseCaseContext;

@RequiredArgsConstructor
public final class GetUserUseCase {
    @NonNull
    private final UseCaseContext context;

    public UserResult execute(UUID userUuid) {
        return context.transactions().read(() -> context.userResult(context.user(userUuid)));
    }
}
