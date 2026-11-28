package com.maintenance.utility.repository;

import com.maintenance.utility.entity.Bill;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BillRepository extends JpaRepository<Bill, UUID>, JpaSpecificationExecutor<Bill> {

    @Override
    @EntityGraph(attributePaths = {"apartment", "apartment.scara", "apartment.user"})
    Optional<Bill> findById(UUID id);

    /** Lists bills matching a {@link BillFilter}, with apartment details loaded. */
    @Override
    @EntityGraph(attributePaths = {"apartment", "apartment.scara", "apartment.user"})
    List<Bill> findAll(Specification<Bill> filter, Sort sort);

    /** The bill of one apartment for a month ({@code month} is the 1st day of that month). */
    @Query("select b from Bill b where b.apartment.id = :apartmentId and b.lunaFacturare = :month")
    Optional<Bill> findForMonth(UUID apartmentId, LocalDate month);

    /** Unpublished bills of a month ({@code month} is the 1st day of that month). */
    @EntityGraph(attributePaths = {"apartment", "apartment.scara", "apartment.user"})
    @Query("select b from Bill b where b.lunaFacturare = :month and b.statusTrimisa = false")
    List<Bill> findDrafts(LocalDate month);
}
