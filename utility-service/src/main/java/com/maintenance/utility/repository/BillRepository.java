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
    @EntityGraph(attributePaths = {"apartment", "apartment.entrance", "apartment.entrance.building", "apartment.user"})
    Optional<Bill> findById(UUID id);

    @Override
    @EntityGraph(attributePaths = {"apartment", "apartment.entrance", "apartment.entrance.building", "apartment.user"})
    List<Bill> findAll(Specification<Bill> filter, Sort sort);

    /** The bill of one apartment for a month ({@code month} is the 1st day of that month). */
    @Query("select b from Bill b where b.apartment.id = :apartmentId and b.billingMonth = :month")
    Optional<Bill> findForMonth(UUID apartmentId, LocalDate month);

    /** Unpublished bills of a month ({@code month} is the 1st day of that month) in the buildings of one admin. */
    @EntityGraph(attributePaths = {"apartment", "apartment.entrance", "apartment.entrance.building", "apartment.user"})
    @Query("""
            select b from Bill b
            where b.billingMonth = :month and b.published = false
              and b.apartment.entrance.building.adminId = :adminId
            """)
    List<Bill> findDrafts(LocalDate month, UUID adminId);
}
