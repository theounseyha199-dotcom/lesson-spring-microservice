
package istad.ha.iamservice.persistence.adapter;

import istad.ha.iamservice.application.port.RoleRepository;
import istad.ha.iamservice.application.query.RoleFilterQuery;
import istad.ha.iamservice.application.result.PageResult;
import istad.ha.iamservice.domain.exception.DomainException;
import istad.ha.iamservice.domain.model.Role;
import istad.ha.iamservice.persistence.entity.RoleEntity;
import istad.ha.iamservice.persistence.repository.RoleJpaRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.Predicate;

import lombok.RequiredArgsConstructor;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class JpaRoleAdapter implements RoleRepository {

    private final RoleJpaRepository repository;

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public PageResult<Role> search(RoleFilterQuery query) {

        Specification<RoleEntity> specification = (root, criteria, cb) -> {
            var filters = new ArrayList<Predicate>();

            filters.add(cb.isFalse(root.get("deleted")));

            SearchSupport.text(
                    filters,
                    root,
                    cb,
                    query.search(),
                    "name",
                    "description"
            );

            if (query.active() != null) {
                filters.add(cb.equal(root.get("active"), query.active()));
            }

            return cb.and(filters.toArray(Predicate[]::new));
        };

        var page = repository.findAll(
                specification,
                SearchSupport.page(
                        query.page(),
                        query.size(),
                        query.sort()
                )
        );

        return PageResult.of(
                page.getContent()
                        .stream()
                        .map(DomainMapper::role)
                        .toList(),
                query.page(),
                query.size(),
                page.getTotalElements()
        );
    }

    @Override
    @Transactional
    public Role save(Role value) {

        var entity = value.id() == null
                ? new RoleEntity()
                : repository.findById(value.id())
                .orElseThrow(() -> new DomainException(
                        "not_found",
                        "Role not found"
                ));

        if (entity.getId() != null
                && entity.isSystem()
                && !DomainMapper.role(entity).equals(value)) {

            throw new DomainException(
                    "system_protected",
                    "System record cannot be changed"
            );
        }

        DomainMapper.apply(value, entity);

        repository.saveAndFlush(entity);
        entityManager.refresh(entity);

        return DomainMapper.role(entity);
    }

    @Override
    public Optional<Role> findByUuid(UUID uuid) {

        return repository.findByUuid(uuid)
                .filter(entity -> !entity.isDeleted())
                .map(DomainMapper::role);
    }

    @Override
    public Optional<Role> findById(long id) {

        return repository.findById(id)
                .filter(entity -> !entity.isDeleted())
                .map(DomainMapper::role);
    }

    @Override
    public List<Role> findByIds(Set<Long> ids) {

        return repository.findAllById(ids)
                .stream()
                .filter(entity -> !entity.isDeleted())
                .map(DomainMapper::role)
                .toList();
    }

    @Override
    public List<Role> findAll() {

        return repository.findAll()
                .stream()
                .filter(entity -> !entity.isDeleted())
                .map(DomainMapper::role)
                .toList();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Role> findByUuidForUpdate(UUID uuid) {

        return repository.lockByUuid(uuid)
                .filter(entity -> !entity.isDeleted())
                .map(entity -> {
                    entityManager.refresh(
                            entity,
                            LockModeType.PESSIMISTIC_WRITE
                    );

                    return DomainMapper.role(entity);
                });
    }

    @Override
    public Optional<Role> findByName(String name) {

        return repository.findByName(name)
                .map(DomainMapper::role);
    }
}
