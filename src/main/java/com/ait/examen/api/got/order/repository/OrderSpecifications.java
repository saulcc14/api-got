package com.ait.examen.api.got.order.repository;

import com.ait.examen.api.got.order.dto.OrderFilter;
import com.ait.examen.api.got.order.entity.TransportOrder;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Traduce {@link OrderFilter} a una consulta JPA. */
public final class OrderSpecifications {

    private static final char ESCAPE = '\\';

    private OrderSpecifications() {
    }

    public static Specification<TransportOrder> matching(OrderFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.status() != null) {
                predicates.add(cb.equal(root.get("status"), filter.status()));
            }
            if (StringUtils.hasText(filter.origin())) {
                predicates.add(containsIgnoreCase(cb, root, "origin", filter.origin()));
            }
            if (StringUtils.hasText(filter.destination())) {
                predicates.add(containsIgnoreCase(cb, root, "destination", filter.destination()));
            }
            if (filter.createdFrom() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<Instant>get("createdAt"), filter.createdFrom().toInstant()));
            }
            if (filter.createdTo() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.<Instant>get("createdAt"), filter.createdTo().toInstant()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static Predicate containsIgnoreCase(CriteriaBuilder cb, Root<TransportOrder> root, String field, String text) {
        String pattern = "%" + escapeLike(text.strip().toLowerCase(Locale.ROOT)) + "%";
        return cb.like(cb.lower(root.<String>get(field)), pattern, ESCAPE);
    }

    static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
