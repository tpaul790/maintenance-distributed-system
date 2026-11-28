package com.maintenance.utility.repository;

import com.maintenance.utility.entity.ApartmentRef;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApartmentRefRepository extends JpaRepository<ApartmentRef, UUID> {

    @Override
    @EntityGraph(attributePaths = {"scara", "user"})
    List<ApartmentRef> findAll(Sort sort);

    @Override
    @EntityGraph(attributePaths = {"scara", "user"})
    Optional<ApartmentRef> findById(UUID id);

    @EntityGraph(attributePaths = {"scara", "user"})
    List<ApartmentRef> findByUserId(UUID userId, Sort sort);
}
