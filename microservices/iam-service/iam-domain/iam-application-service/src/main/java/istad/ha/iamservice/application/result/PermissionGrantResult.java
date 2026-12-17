package istad.ha.iamservice.application.result;

import java.time.Instant;
import java.util.*;

import istad.ha.iamservice.domain.model.*;

public record PermissionGrantResult(long id, UUID permissionUuid, String name, PermissionEffect effect,
                                    Instant assignedAt, String assignedBy, Instant expiresAt, Instant revokedAt,
                                    String revokedBy, String reason, long version) {
}
