package istad.ha.iamservice.application.usecase;

import java.util.UUID;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.result.PermissionResult;
import istad.ha.iamservice.application.support.UseCaseContext;

@RequiredArgsConstructor
public final class GetPermissionUseCase {
    @NonNull
    private final UseCaseContext context;

    public PermissionResult execute(UUID permissionUuid) {
        return context.transactions().read(() -> context.permissionResult(context.permission(permissionUuid)));
    }
}
