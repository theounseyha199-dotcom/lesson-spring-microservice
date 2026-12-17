package istad.ha.iamservice.application.usecase;

import java.util.UUID;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.support.UseCaseContext;
import istad.ha.iamservice.domain.rule.Checks;

@RequiredArgsConstructor
public final class RevokePermissionFromUserUseCase {
    @NonNull
    private final UseCaseContext context;

    public void execute(UUID userUuid, UUID permissionUuid, String reason) {
        context.transactions().write(() -> {
            Checks.text(reason, "reason", 255);
            var user = context.lockedUser(userUuid);
            var permission = context.permission(permissionUuid);
            var rows = context.assignments().findUserPermissions(user.id()).stream().filter(a -> a.permissionId() == permission.id() && a.metadata().revokedAt() == null).toList();
            if (rows.isEmpty()) throw UseCaseContext.missing("Permission grant");
            rows.forEach(row -> context.assignments().save(row.revoke(context.actor(), context.now(), reason)));
        });
    }
}
