package istad.ha.iamservice.application.usecase;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.AuthUserResult;
import istad.ha.iamservice.application.support.UseCaseContext;
import istad.ha.iamservice.domain.rule.Checks;

@RequiredArgsConstructor
public final class LoadUserForAuthenticationUseCase {
    @NonNull
    private final UseCaseContext context;

    public AuthUserResult execute(String usernameOrEmail) {
        return context.transactions().read(() -> {
            String value = Checks.text(usernameOrEmail, "usernameOrEmail", 255);
            return context.auth(context.users().findByUsernameOrEmail(value).orElseThrow(() -> UseCaseContext.missing("User")));
        });
    }
}
