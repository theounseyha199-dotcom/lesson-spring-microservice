package istad.ha.iamservice.application.usecase;

import java.util.List;
import java.util.UUID;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.result.IdentityResult;
import istad.ha.iamservice.application.support.UseCaseContext;
import istad.ha.iamservice.domain.model.Identity;

@RequiredArgsConstructor
public final class ListUserIdentitiesUseCase {
    @NonNull
    private final UseCaseContext context;

    public List<IdentityResult> execute(UUID userUuid) {
        return context.transactions().read(() -> {
            var user = context.user(userUuid);
            return context.identities().findByUserId(user.id()).stream()
                    .filter(Identity::active).map(context::identityResult).toList();
        });
    }
}
