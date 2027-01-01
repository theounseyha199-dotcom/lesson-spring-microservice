package istad.ha.iamservice.application.usecase;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.command.AssignRolesToUserCommand;
import istad.ha.iamservice.application.exception.ApplicationException;
import istad.ha.iamservice.application.result.RoleAssignmentResult;
import istad.ha.iamservice.application.support.UseCaseContext;
import istad.ha.iamservice.domain.model.UserRole;
import istad.ha.iamservice.domain.rule.Checks;

@RequiredArgsConstructor
public final class AssignRolesToUserUseCase {
    @NonNull
    private final UseCaseContext context;

    public List<RoleAssignmentResult> execute(AssignRolesToUserCommand command) {
        return context.transactions().write(() -> {
            Checks.required(command, "command");
            context.ids(command.roleUuids(), true);
            var user = context.lockedUser(command.userUuid());
            var existing = context.assignments().findUserRoles(user.id());
            var result = new ArrayList<RoleAssignmentResult>();
            for (UUID uuid : command.roleUuids()) {
                var role = context.role(uuid);
                role.ensureAssignable();
                if (existing.stream().anyMatch(a -> a.roleId() == role.id() && a.metadata().activeAt(context.now())))
                    throw new ApplicationException("already_assigned", "Role is already assigned");
                var saved = context.assignments().save(UserRole.assign(user, role, context.actor(), context.now(), command.expiresAt(), command.reason()));
                result.add(context.roleAssignment(saved, role));
            }
            return List.copyOf(result);
        });
    }
}
