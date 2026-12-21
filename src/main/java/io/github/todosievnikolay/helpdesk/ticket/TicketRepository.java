package io.github.todosievnikolay.helpdesk.ticket;

import io.github.todosievnikolay.helpdesk.triage.TriageSource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {

    /** Interface-based projection: Spring Data maps the query aliases onto these getters. */
    interface TriageSourceStats {
        TriageSource getSource();

        long getTotal();

        long getOverridden();

        long getPendingReview();
    }

    @Query("""
            select t.triageSource as source,
                   count(t) as total,
                   sum(case when t.humanOverride = true then 1 else 0 end) as overridden,
                   sum(case when t.needsReview = true then 1 else 0 end) as pendingReview
            from Ticket t
            group by t.triageSource
            """)
    List<TriageSourceStats> triageStatsBySource();
}
