package com.maintenance.utility.repository;

import com.maintenance.utility.entity.IndexLog;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IndexLogRepository extends JpaRepository<IndexLog, UUID>, JpaSpecificationExecutor<IndexLog> {

    @Override
    @EntityGraph(attributePaths = {"apartment", "apartment.scara", "apartment.user"})
    Optional<IndexLog> findById(UUID id);

    /** Lists readings matching an {@link IndexLogFilter}, with apartment details loaded. */
    @Override
    @EntityGraph(attributePaths = {"apartment", "apartment.scara", "apartment.user"})
    List<IndexLog> findAll(Specification<IndexLog> filter, Sort sort);

    /** Every reading of one apartment; wrap the result in a ReadingHistory to query it. */
    List<IndexLog> findByApartmentId(UUID apartmentId);
}
