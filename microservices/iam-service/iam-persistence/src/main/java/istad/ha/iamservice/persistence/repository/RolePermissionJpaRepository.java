package istad.ha.iamservice.persistence.repository;

import java.util.*;

import org.springframework.data.jpa.repository.JpaRepository;

import istad.ha.iamservice.persistence.entity.RolePermissionEntity;

public interface RolePermissionJpaRepository extends JpaRepository<RolePermissionEntity, Long> {
    List<RolePermissionEntity> findByRoleIdIn(Set<Long> roleIds);
}
