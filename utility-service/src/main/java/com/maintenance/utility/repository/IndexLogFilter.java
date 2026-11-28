package com.maintenance.utility.repository;

import com.maintenance.utility.entity.ApartmentRef;
import com.maintenance.utility.entity.IndexLog;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Optional criteria for listing meter readings. A null field means "do not filter on it". */
public record IndexLogFilter(UUID apartmentId, UUID ownerId, YearMonth month) {

    public Specification<IndexLog> toSpecification() {
        return (root, query, cb) -> {
            Path<ApartmentRef> apartment = root.get("apartment");
            List<Predicate> conditions = new ArrayList<>();

            if (apartmentId != null) {
                conditions.add(cb.equal(apartment.get("id"), apartmentId));
            }
            if (ownerId != null) {
                conditions.add(cb.equal(apartment.get("user").get("id"), ownerId));
            }
            if (month != null) {
                conditions.add(cb.between(root.get("dataTransmisiei"), month.atDay(1), month.atEndOfMonth()));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }
}
