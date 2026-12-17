package istad.ha.iamservice.application.result;

import java.time.Instant;

import istad.ha.iamservice.application.command.FederatedIdentityCommand;

/**
 * Validated provider identity awaiting the missing profile fields.
 */
public record PendingFederation(FederatedIdentityCommand identity, Instant expiresAt, String flow) {
    public static final String SESSION_ATTRIBUTE = "iam.federation.pending";

    @Override
    public String toString() {
        return "PendingFederation[identity=redacted]";
    }
}
