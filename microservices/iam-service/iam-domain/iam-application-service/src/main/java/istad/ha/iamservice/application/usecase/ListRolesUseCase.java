package istad.ha.iamservice.application.usecase;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.query.RoleFilterQuery;
import istad.ha.iamservice.application.result.PageResult;
import istad.ha.iamservice.application.result.RoleSummary;
import istad.ha.iamservice.application.support.UseCaseContext;
import istad.ha.iamservice.domain.rule.Checks;

@RequiredArgsConstructor
public final class ListRolesUseCase {
    @NonNull
    private final UseCaseContext context;

    public PageResult<RoleSummary> execute(RoleFilterQuery query) {
        return context.transactions().read(() -> {
            Checks.required(query, "query");
            return context.roles().search(query).map(role -> new RoleSummary(role.uuid(), role.name(), role.active()));
        });
    }
}
