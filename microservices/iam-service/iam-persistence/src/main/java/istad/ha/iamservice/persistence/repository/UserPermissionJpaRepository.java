package istad.ha.iamservice.persistence.repository;

import java.util.*;

import org.springframework.data.jpa.repository.JpaRepository;

import istad.ha.iamservice.persistence.entity.UserPermissionEntity;

public interface UserPermissionJpaRepository extends JpaRepository<UserPermissionEntity, Long> {
    List<UserPermissionEntity> findByUserId(long userId);
}
