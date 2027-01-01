package istad.ha.iamservice.application.usecase;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.command.AssignPermissionsToRoleCommand;
import istad.ha.iamservice.application.exception.ApplicationException;
import istad.ha.iamservice.application.result.PermissionAssignmentResult;
import istad.ha.iamservice.application.support.UseCaseContext;
import istad.ha.iamservice.domain.model.RolePermission;
import istad.ha.iamservice.domain.rule.Checks;

@RequiredArgsConstructor
public final class AssignPermissionsToRoleUseCase {
    @NonNull
    private final UseCaseContext context;

    public List<PermissionAssignmentResult> execute(AssignPermissionsToRoleCommand command) {
        return context.transactions().write(() -> {
            Checks.required(command, "command");
            context.ids(command.permissionUuids(), true);
            var role = context.lockedRole(command.roleUuid());
            role.ensureAssignable();
            var existing = context.assignments().findRolePermissions(Set.of(role.id()));
            var result = new ArrayList<PermissionAssignmentResult>();
            for (UUID uuid : command.permissionUuids()) {
                var permission = context.permission(uuid);
                permission.ensureAssignable();
                if (existing.stream().anyMatch(a -> a.permissionId() == permission.id() && a.metadata().activeAt(context.now())))
                    throw new ApplicationException("already_assigned", "Permission is already assigned");
                var saved = context.assignments().save(RolePermission.assign(role, permission, context.actor(), context.now(), command.expiresAt(), command.reason()));
                result.add(context.permissionAssignment(saved, permission));
            }
            return List.copyOf(result);
        });
    }
}
