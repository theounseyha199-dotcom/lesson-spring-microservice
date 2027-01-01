package istad.ha.iamservice.application.command;

import java.util.UUID;

public record UpdatePermissionCommand(
        UUID permissionUuid,
        FieldUpdate<String> resource,
        FieldUpdate<String> action,
        FieldUpdate<String> description
) {

    public UpdatePermissionCommand {
        resource = FieldUpdate.normalize(resource);
        action = FieldUpdate.normalize(action);
        description = FieldUpdate.normalize(description);
    }
}
