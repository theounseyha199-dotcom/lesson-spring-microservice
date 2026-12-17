package istad.ha.iamservice.application.usecase;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.command.ResetUserPasswordCommand;
import istad.ha.iamservice.application.support.Passwords;
import istad.ha.iamservice.application.support.UseCaseContext;
import istad.ha.iamservice.domain.rule.Checks;

@RequiredArgsConstructor
public final class ResetUserPasswordUseCase {
    @NonNull
    private final UseCaseContext context;

    public void execute(ResetUserPasswordCommand command) {
        context.transactions().write(() -> {
            Checks.required(command, "command");
            Passwords.confirm(command.newPassword(), command.confirmPassword());
            var user = context.lockedUser(command.userUuid());
            context.users().save(user.changePasswordHash(context.passwords().hash(command.newPassword()), context.actor(), context.now()));
        });
    }
}
