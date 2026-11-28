package com.maintenance.tenant.repository;

import com.maintenance.tenant.entity.Role;
import com.maintenance.tenant.entity.TenantUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TenantUserRepository extends JpaRepository<TenantUser, UUID> {
    List<TenantUser> findByRoleOrderByEmailAsc(Role role);

    Optional<TenantUser> findByIdAndRole(UUID id, Role role);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);
}
