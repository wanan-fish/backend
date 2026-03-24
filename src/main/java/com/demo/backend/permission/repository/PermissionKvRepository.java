package com.demo.backend.permission.repository;

import com.demo.backend.permission.persistence.PermissionKvEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PermissionKvRepository extends JpaRepository<PermissionKvEntity, Long> {

    Optional<PermissionKvEntity> findByBizKey(String bizKey);
}
