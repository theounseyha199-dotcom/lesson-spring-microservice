package istad.ha.iamservice.application.usecase;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.command.ChangePasswordCommand;
import istad.ha.iamservice.application.exception.ApplicationException;
import istad.ha.iamservice.application.support.Passwords;
import istad.ha.iamservice.application.support.UseCaseContext;
import istad.ha.iamservice.domain.rule.Checks;

@RequiredArgsConstructor
public final class ChangePasswordUseCase {
    @NonNull
    private final UseCaseContext context;

    public void execute(ChangePasswordCommand command) {
        context.transactions().write(() -> {
            Checks.required(command, "command");
            Passwords.confirm(command.newPassword(), command.confirmPassword());
            var user = context.lockedUser(command.userUuid());
            if (user.passwordHash() == null || !context.passwords().matches(command.currentPassword(), user.passwordHash())) {
                throw new ApplicationException("invalid_current_password", "Current password is incorrect");
            }
            context.users().save(user.changePasswordHash(context.passwords().hash(command.newPassword()), context.actor(), context.now()));
        });
    }
}
