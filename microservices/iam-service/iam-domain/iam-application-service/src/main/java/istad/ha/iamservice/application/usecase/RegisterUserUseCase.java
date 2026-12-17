package istad.ha.iamservice.application.usecase;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.command.RegisterUserCommand;
import istad.ha.iamservice.application.result.UserResult;
import istad.ha.iamservice.application.support.Passwords;
import istad.ha.iamservice.application.support.UseCaseContext;
import istad.ha.iamservice.domain.model.User;
import istad.ha.iamservice.domain.model.UserProfile;
import istad.ha.iamservice.domain.model.UserRole;
import istad.ha.iamservice.domain.rule.Checks;

@RequiredArgsConstructor
public final class RegisterUserUseCase {
    @NonNull
    private final UseCaseContext context;

    public UserResult execute(RegisterUserCommand command) {
        return context.transactions().write(() -> {
            Checks.required(command, "command");
            Passwords.confirm(command.password(), command.confirmPassword());
            var profile = UserProfile.basic(command.givenName(), command.familyName(), command.locale() == null ? "en" : command.locale());
            var candidate = User.create(command.username(), command.email(), context.passwords().hash(command.password()), profile, context.actor(), context.now());
            context.uniqueUser(candidate.username(), candidate.email());
            var role = context.defaultRole();
            var user = context.users().save(candidate);
            context.assignments().save(UserRole.assign(user, role, context.actor(), context.now(), null, "Self registration"));
            return context.userResult(user);
        });
    }
}
