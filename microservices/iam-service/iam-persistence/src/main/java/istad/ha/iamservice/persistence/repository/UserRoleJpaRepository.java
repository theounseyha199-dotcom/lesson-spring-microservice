package istad.ha.iamservice.persistence.repository;

import java.util.*;

import org.springframework.data.jpa.repository.JpaRepository;

import istad.ha.iamservice.persistence.entity.UserRoleEntity;

public interface UserRoleJpaRepository extends JpaRepository<UserRoleEntity, Long> {
    List<UserRoleEntity> findByUserId(long userId);
}
