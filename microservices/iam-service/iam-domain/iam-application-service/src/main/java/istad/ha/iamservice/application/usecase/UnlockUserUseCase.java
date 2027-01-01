package istad.ha.iamservice.application.usecase;

import java.util.UUID;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.support.UseCaseContext;

@RequiredArgsConstructor
public final class UnlockUserUseCase {
    @NonNull
    private final UseCaseContext context;

    public void execute(UUID userUuid) {
        context.transactions().write(() -> {
            var user = context.lockedUser(userUuid);
            context.users().save(user.setLocked(false, context.actor(), context.now()));
        });
    }
}
