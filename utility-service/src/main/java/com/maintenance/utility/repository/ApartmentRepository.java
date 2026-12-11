package com.maintenance.utility.repository;

import com.maintenance.utility.entity.ApartmentRef;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApartmentRepository extends JpaRepository<ApartmentRef, UUID> {

    @Override
    @EntityGraph(attributePaths = {"entrance", "entrance.building", "user"})
    Optional<ApartmentRef> findById(UUID id);

    @EntityGraph(attributePaths = {"entrance", "entrance.building", "user"})
    List<ApartmentRef> findByUserId(UUID userId, Sort sort);

    @EntityGraph(attributePaths = {"entrance", "entrance.building", "user"})
    List<ApartmentRef> findByEntranceBuildingAdminId(UUID adminId, Sort sort);
}
