package istad.ha.iamservice.application.usecase;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.command.UpdatePermissionCommand;
import istad.ha.iamservice.application.result.PermissionResult;
import istad.ha.iamservice.application.support.UseCaseContext;
import istad.ha.iamservice.domain.rule.Checks;

@RequiredArgsConstructor
public final class UpdatePermissionUseCase {
    @NonNull
    private final UseCaseContext context;

    public PermissionResult execute(UpdatePermissionCommand command) {
        return context.transactions().write(() -> {
            Checks.required(command, "command");
            var permission = context.permission(command.permissionUuid());
            var updated = permission.update(command.resource().orElse(permission.resource()), command.action().orElse(permission.action()),
                    command.description().orElse(permission.description()), context.actor(), context.now());
            return context.permissionResult(context.permissions().save(updated));
        });
    }
}
