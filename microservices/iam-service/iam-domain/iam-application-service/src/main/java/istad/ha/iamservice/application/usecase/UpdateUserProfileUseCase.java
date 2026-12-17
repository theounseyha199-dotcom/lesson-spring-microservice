package istad.ha.iamservice.application.usecase;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.command.UpdateUserProfileCommand;
import istad.ha.iamservice.application.exception.ApplicationException;
import istad.ha.iamservice.application.result.UserResult;
import istad.ha.iamservice.application.support.UseCaseContext;
import istad.ha.iamservice.domain.rule.Checks;

@RequiredArgsConstructor
public final class UpdateUserProfileUseCase {
    @NonNull
    private final UseCaseContext context;

    public UserResult execute(UpdateUserProfileCommand command) {
        return context.transactions().write(() -> {
            Checks.required(command, "command");
            Checks.required(command.patch(), "patch");
            var user = context.user(command.userUuid());
            if (command.expectedVersion() != null && command.expectedVersion() != user.audit().version())
                throw new ApplicationException("concurrent_update", "Profile changed; reload before saving");
            return context.userResult(context.users().save(command.patch().apply(user, context.actor(), context.now())));
        });
    }
}
