package com.maintenance.tenant.repository;

import com.maintenance.tenant.entity.Apartment;
import com.maintenance.tenant.entity.UserRef;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApartmentRepository extends JpaRepository<Apartment, UUID> {

    boolean existsByEntranceIdAndNumber(UUID entranceId, String number);

    boolean existsByEntranceIdAndNumberAndIdNot(UUID entranceId, String number, UUID id);

    boolean existsByEntranceId(UUID entranceId);

    @Query("""
            select a from Apartment a left join fetch a.user
            where a.entranceId = :entranceId
              and ((:includeAssigned = true and a.user is not null)
                or (:includeUnassigned = true and a.user is null))
            order by length(a.number), a.number
            """)
    List<Apartment> findByEntranceId(UUID entranceId, boolean includeAssigned, boolean includeUnassigned);

    @Query("""
            select a from Apartment a left join fetch a.user
            where a.id = :id
              and a.entranceId in (select e.id from Entrance e where e.buildingId = :buildingId)
            """)
    Optional<Apartment> findByIdAndBuildingId(UUID id, UUID buildingId);

    @Query("select u from UserRef u where u.id = :userId")
    Optional<UserRef> findUserById(UUID userId);
}
