package io.github.todosievnikolay.helpdesk.ticket;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/** Optional filters from the query string, turned into one dynamic WHERE clause (Criteria API). */
public record TicketFilter(TicketStatus status, Category category, Priority priority, Boolean needsReview) {

    public Specification<Ticket> toSpecification(String onlyCreatedBy) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (onlyCreatedBy != null) {
                predicates.add(cb.equal(root.get("createdBy"), onlyCreatedBy));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (needsReview != null) {
                predicates.add(cb.equal(root.get("needsReview"), needsReview));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
