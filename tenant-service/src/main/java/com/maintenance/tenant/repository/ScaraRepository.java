package com.maintenance.tenant.repository;

import com.maintenance.tenant.entity.Scara;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ScaraRepository extends JpaRepository<Scara, UUID> {
    boolean existsByDenumireIgnoreCase(String denumire);

    boolean existsByDenumireIgnoreCaseAndIdNot(String denumire, UUID id);
}
