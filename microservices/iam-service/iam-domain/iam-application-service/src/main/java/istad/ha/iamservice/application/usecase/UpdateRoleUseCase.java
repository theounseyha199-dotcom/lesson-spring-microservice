package istad.ha.iamservice.application.usecase;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.command.UpdateRoleCommand;
import istad.ha.iamservice.application.result.RoleResult;
import istad.ha.iamservice.application.support.UseCaseContext;
import istad.ha.iamservice.domain.rule.Checks;

@RequiredArgsConstructor
public final class UpdateRoleUseCase {
    @NonNull
    private final UseCaseContext context;

    public RoleResult execute(UpdateRoleCommand command) {
        return context.transactions().write(() -> {
            Checks.required(command, "command");
            var role = context.role(command.roleUuid());
            var updated = role.update(command.name().orElse(role.name()), command.description().orElse(role.description()), context.actor(), context.now());
            return context.roleResult(context.roles().save(updated));
        });
    }
}
