package com.maintenance.tenant.repository;

import com.maintenance.tenant.entity.Entrance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface EntranceRepository extends JpaRepository<Entrance, UUID> {
    @Query("select e from Entrance e where e.buildingId = :buildingId order by e.name")
    List<Entrance> findByBuildingId(UUID buildingId);

    boolean existsByBuildingIdAndNameIgnoreCase(UUID buildingId, String name);

    boolean existsByBuildingIdAndNameIgnoreCaseAndIdNot(UUID buildingId, String name, UUID id);
}
