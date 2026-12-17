package istad.ha.iamservice.application.usecase;

import java.util.UUID;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.support.UseCaseContext;

@RequiredArgsConstructor
public final class ActivatePermissionUseCase {
    @NonNull
    private final UseCaseContext context;

    public void execute(UUID permissionUuid) {
        context.transactions().write(() -> {
            var permission = context.permission(permissionUuid);
            context.permissions().save(permission.setActive(true, context.actor(), context.now()));
        });
    }
}
