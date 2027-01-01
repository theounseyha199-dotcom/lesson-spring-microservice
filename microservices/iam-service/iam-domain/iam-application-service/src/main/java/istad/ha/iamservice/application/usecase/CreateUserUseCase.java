package istad.ha.iamservice.application.usecase;

import java.util.List;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.command.CreateUserCommand;
import istad.ha.iamservice.application.result.UserResult;
import istad.ha.iamservice.application.support.Passwords;
import istad.ha.iamservice.application.support.UseCaseContext;
import istad.ha.iamservice.domain.model.Role;
import istad.ha.iamservice.domain.model.User;
import istad.ha.iamservice.domain.model.UserRole;
import istad.ha.iamservice.domain.rule.Checks;

@RequiredArgsConstructor
public final class CreateUserUseCase {
    @NonNull
    private final UseCaseContext context;

    public UserResult execute(CreateUserCommand command) {
        return context.transactions().write(() -> {
            Checks.required(command, "command");
            Passwords.confirm(command.password(), command.password());
            context.ids(command.roleUuids(), false);
            var candidate = User.create(command.username(), command.email(), context.passwords().hash(command.password()), command.profile(), context.actor(), context.now());
            context.uniqueUser(candidate.username(), candidate.email());
            var roles = command.roleUuids().isEmpty() ? List.of(context.defaultRole()) : command.roleUuids().stream().map(context::role).toList();
            roles.forEach(Role::ensureAssignable);
            var user = context.users().save(candidate);
            roles.forEach(role -> context.assignments().save(UserRole.assign(user, role, context.actor(), context.now(), null, "Administrator creation")));
            return context.userResult(user);
        });
    }
}
