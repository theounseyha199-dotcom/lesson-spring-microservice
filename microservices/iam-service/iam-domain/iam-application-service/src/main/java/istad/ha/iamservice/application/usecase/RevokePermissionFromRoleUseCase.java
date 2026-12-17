package istad.ha.iamservice.application.usecase;

import java.util.Set;
import java.util.UUID;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.support.UseCaseContext;
import istad.ha.iamservice.domain.rule.Checks;

@RequiredArgsConstructor
public final class RevokePermissionFromRoleUseCase {
    @NonNull
    private final UseCaseContext context;

    public void execute(UUID roleUuid, UUID permissionUuid, String reason) {
        context.transactions().write(() -> {
            Checks.text(reason, "reason", 255);
            var role = context.lockedRole(roleUuid);
            var permission = context.permission(permissionUuid);
            var rows = context.assignments().findRolePermissions(Set.of(role.id())).stream().filter(a -> a.permissionId() == permission.id() && a.metadata().revokedAt() == null).toList();
            if (rows.isEmpty()) throw UseCaseContext.missing("Permission assignment");
            rows.forEach(row -> context.assignments().save(row.revoke(context.actor(), context.now(), reason)));
        });
    }
}
