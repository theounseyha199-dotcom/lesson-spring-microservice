package istad.ha.iamservice.persistence.repository;

import java.util.*;

import org.springframework.data.jpa.repository.JpaRepository;

import istad.ha.iamservice.persistence.entity.PermissionEntity;

public interface PermissionJpaRepository extends JpaRepository<PermissionEntity, Long>, org.springframework.data.jpa.repository.JpaSpecificationExecutor<PermissionEntity> {
    Optional<PermissionEntity> findByUuid(UUID uuid);

    Optional<PermissionEntity> findByName(String name);
}
