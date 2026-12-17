package istad.ha.iamservice.application.usecase;

import java.util.UUID;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.support.UseCaseContext;
import istad.ha.iamservice.domain.rule.IdentityRules;

@RequiredArgsConstructor
public final class UnlinkIdentityUseCase {
    @NonNull
    private final UseCaseContext context;

    public void execute(UUID userUuid, UUID identityUuid) {
        context.transactions().write(() -> {
            var user = context.lockedUser(userUuid);
            var identities = context.identities().findByUserId(user.id());
            context.identities().save(IdentityRules.unlink(user, identityUuid, identities, context.actor(), context.now()));
        });
    }
}
