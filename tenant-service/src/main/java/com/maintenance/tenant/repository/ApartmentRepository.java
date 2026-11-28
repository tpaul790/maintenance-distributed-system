package com.maintenance.tenant.repository;

import com.maintenance.tenant.entity.Apartment;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApartmentRepository extends JpaRepository<Apartment, UUID> {

    @Override
    @EntityGraph(attributePaths = {"scara", "user"})
    List<Apartment> findAll(Sort sort);

    @Override
    @EntityGraph(attributePaths = {"scara", "user"})
    Optional<Apartment> findById(UUID id);

    @EntityGraph(attributePaths = {"scara", "user"})
    List<Apartment> findByScaraId(UUID scaraId, Sort sort);

    @EntityGraph(attributePaths = {"scara", "user"})
    List<Apartment> findByUserId(UUID userId, Sort sort);

    @EntityGraph(attributePaths = {"scara", "user"})
    List<Apartment> findByScaraIdAndUserId(UUID scaraId, UUID userId, Sort sort);

    @EntityGraph(attributePaths = {"scara"})
    List<Apartment> findByUserIdIn(Collection<UUID> userIds, Sort sort);

    boolean existsByScaraId(UUID scaraId);

    boolean existsByUserId(UUID userId);

    long countByScaraId(UUID scaraId);

    boolean existsByScaraIdAndNumarApartamentIgnoreCase(UUID scaraId, String numarApartament);

    boolean existsByScaraIdAndNumarApartamentIgnoreCaseAndIdNot(UUID scaraId, String numarApartament, UUID id);

    @Query("select a.scara.id as scaraId, count(a) as apartmentCount from Apartment a group by a.scara.id")
    List<ScaraApartmentCount> countGroupedByScaraId();
}
