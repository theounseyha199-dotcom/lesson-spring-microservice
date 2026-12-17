package istad.ha.iamservice.application.usecase;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.query.UserFilterQuery;
import istad.ha.iamservice.application.result.PageResult;
import istad.ha.iamservice.application.result.UserSummary;
import istad.ha.iamservice.application.support.UseCaseContext;
import istad.ha.iamservice.domain.rule.Checks;

@RequiredArgsConstructor
public final class ListUsersUseCase {
    @NonNull
    private final UseCaseContext context;

    public PageResult<UserSummary> execute(UserFilterQuery query) {
        return context.transactions().read(() -> {
            Checks.required(query, "query");
            return context.users().search(query).map(context::summary);
        });
    }
}
