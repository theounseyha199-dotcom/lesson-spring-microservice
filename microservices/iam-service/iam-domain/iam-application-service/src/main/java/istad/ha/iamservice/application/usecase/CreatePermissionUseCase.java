package istad.ha.iamservice.application.usecase;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.command.CreatePermissionCommand;
import istad.ha.iamservice.application.exception.ApplicationException;
import istad.ha.iamservice.application.result.PermissionResult;
import istad.ha.iamservice.application.support.UseCaseContext;
import istad.ha.iamservice.domain.model.Permission;
import istad.ha.iamservice.domain.rule.Checks;

@RequiredArgsConstructor
public final class CreatePermissionUseCase {
    @NonNull
    private final UseCaseContext context;

    public PermissionResult execute(CreatePermissionCommand command) {
        return context.transactions().write(() -> {
            Checks.required(command, "command");
            var candidate = Permission.create(command.resource(), command.action(), command.description(), false, context.actor(), context.now());
            if (context.permissions().findByName(candidate.name()).isPresent())
                throw new ApplicationException("conflict", "Permission name is already registered");
            return context.permissionResult(context.permissions().save(candidate));
        });
    }
}
