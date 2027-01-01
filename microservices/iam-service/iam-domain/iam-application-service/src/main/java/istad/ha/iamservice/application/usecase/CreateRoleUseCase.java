package istad.ha.iamservice.application.usecase;

import java.util.UUID;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.command.CreateRoleCommand;
import istad.ha.iamservice.application.exception.ApplicationException;
import istad.ha.iamservice.application.result.RoleResult;
import istad.ha.iamservice.application.support.UseCaseContext;
import istad.ha.iamservice.domain.model.Role;
import istad.ha.iamservice.domain.model.RolePermission;
import istad.ha.iamservice.domain.rule.Checks;

@RequiredArgsConstructor
public final class CreateRoleUseCase {
    @NonNull
    private final UseCaseContext context;

    public RoleResult execute(CreateRoleCommand command) {
        return context.transactions().write(() -> {
            Checks.required(command, "command");
            context.ids(command.permissionUuids(), false);
            var candidate = Role.create(command.name(), command.description(), false, context.actor(), context.now());
            if (context.roles().findByName(candidate.name()).isPresent())
                throw new ApplicationException("conflict", "Role name is already registered");
            var role = context.roles().save(candidate);
            for (UUID uuid : command.permissionUuids()) {
                var permission = context.permission(uuid);
                context.assignments().save(RolePermission.assign(role, permission, context.actor(), context.now(), null, "Role creation"));
            }
            return context.roleResult(role);
        });
    }
}
