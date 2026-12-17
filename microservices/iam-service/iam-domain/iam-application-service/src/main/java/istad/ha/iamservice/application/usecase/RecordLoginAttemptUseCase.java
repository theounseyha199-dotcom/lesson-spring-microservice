package istad.ha.iamservice.application.usecase;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.support.UseCaseContext;

@RequiredArgsConstructor
public final class RecordLoginAttemptUseCase {
    @NonNull
    private final UseCaseContext context;

    public void execute(String usernameOrEmail, boolean success) {
        context.transactions().write(() -> {
            if (usernameOrEmail == null || usernameOrEmail.isBlank()) return;
            var found = context.users().findByUsernameOrEmail(usernameOrEmail);
            if (found.isEmpty()) return;
            var user = context.lockedUser(found.get().uuid());
            context.users().save(user.recordLogin(success, success ? user.uuid().toString() : context.actor(), context.now()));
        });
    }
}
