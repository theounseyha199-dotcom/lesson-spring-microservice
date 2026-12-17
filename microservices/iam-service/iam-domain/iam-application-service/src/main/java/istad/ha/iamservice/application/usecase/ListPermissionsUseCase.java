package istad.ha.iamservice.application.usecase;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import istad.ha.iamservice.application.query.PermissionFilterQuery;
import istad.ha.iamservice.application.result.PageResult;
import istad.ha.iamservice.application.result.PermissionResult;
import istad.ha.iamservice.application.support.UseCaseContext;
import istad.ha.iamservice.domain.rule.Checks;

@RequiredArgsConstructor
public final class ListPermissionsUseCase {
    @NonNull
    private final UseCaseContext context;

    public PageResult<PermissionResult> execute(PermissionFilterQuery query) {
        return context.transactions().read(() -> {
            Checks.required(query, "query");
            return context.permissions().search(query).map(context::permissionResult);
        });
    }
}
