package istad.ha.iamservice.application.usecase;

import java.util.UUID;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.support.UseCaseContext;
import istad.ha.iamservice.domain.rule.Checks;

@RequiredArgsConstructor
public final class RevokeRoleFromUserUseCase {
    @NonNull
    private final UseCaseContext context;

    public void execute(UUID userUuid, UUID roleUuid, String reason) {
        context.transactions().write(() -> {
            Checks.text(reason, "reason", 255);
            var user = context.lockedUser(userUuid);
            var role = context.role(roleUuid);
            var rows = context.assignments().findUserRoles(user.id()).stream().filter(a -> a.roleId() == role.id() && a.metadata().revokedAt() == null).toList();
            if (rows.isEmpty()) throw UseCaseContext.missing("Role assignment");
            rows.forEach(row -> context.assignments().save(row.revoke(context.actor(), context.now(), reason)));
        });
    }
}
