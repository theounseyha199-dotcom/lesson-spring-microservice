package istad.ha.iamservice.application.usecase;

import java.util.UUID;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.result.RoleResult;
import istad.ha.iamservice.application.support.UseCaseContext;

@RequiredArgsConstructor
public final class GetRoleUseCase {
    @NonNull
    private final UseCaseContext context;

    public RoleResult execute(UUID roleUuid) {
        return context.transactions().read(() -> context.roleResult(context.role(roleUuid)));
    }
}
