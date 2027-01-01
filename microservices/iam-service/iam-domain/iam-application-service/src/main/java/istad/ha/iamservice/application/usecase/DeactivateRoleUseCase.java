package istad.ha.iamservice.application.usecase;

import java.util.UUID;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.support.UseCaseContext;

@RequiredArgsConstructor
public final class DeactivateRoleUseCase {
    @NonNull
    private final UseCaseContext context;

    public void execute(UUID roleUuid) {
        context.transactions().write(() -> {
            var role = context.role(roleUuid);
            context.roles().save(role.setActive(false, context.actor(), context.now()));
        });
    }
}
