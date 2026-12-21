package io.github.todosievnikolay.helpdesk.ticket;

import io.github.todosievnikolay.helpdesk.auth.AppUserRepository;
import io.github.todosievnikolay.helpdesk.auth.Role;
import io.github.todosievnikolay.helpdesk.ticket.dto.CreateTicketRequest;
import io.github.todosievnikolay.helpdesk.ticket.dto.PageResponse;
import io.github.todosievnikolay.helpdesk.ticket.dto.TicketResponse;
import io.github.todosievnikolay.helpdesk.ticket.dto.TriageStats;
import io.github.todosievnikolay.helpdesk.ticket.dto.UpdateTicketRequest;
import io.github.todosievnikolay.helpdesk.triage.TriageDecision;
import io.github.todosievnikolay.helpdesk.triage.TriageService;
import io.github.todosievnikolay.helpdesk.triage.TriageSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TicketService {

    private static final Logger log = LoggerFactory.getLogger(TicketService.class);

    private final TicketRepository tickets;
    private final TriageService triageService;
    private final AppUserRepository users;

    public TicketService(TicketRepository tickets, TriageService triageService, AppUserRepository users) {
        this.tickets = tickets;
        this.triageService = triageService;
        this.users = users;
    }

    /**
     * Deliberately NOT {@code @Transactional}: the LLM call can take seconds, and holding a database
     * connection (and transaction) open while waiting for a remote API would exhaust the connection pool
     * under load. Triage runs first; only the short save is transactional ({@code save()} has its own transaction).
     */
    public TicketResponse create(CreateTicketRequest request, String username) {
        TriageDecision triage = triageService.triage(request.subject(), request.description());
        Ticket ticket = tickets.save(Ticket.open(request.subject(), request.description(), username, triage));
        log.info("Ticket {} created by {}: {} / {} via {} (confidence {}, review: {})", ticket.getId(), username,
                triage.category(), triage.priority(), triage.source(), triage.confidence(), triage.needsReview());
        return TicketResponse.from(ticket);
    }

    @Transactional(readOnly = true)
    public PageResponse<TicketResponse> list(TicketFilter filter, Pageable pageable, CurrentUser user) {
        String onlyCreatedBy = user.staff() ? null : user.username();
        return PageResponse.from(tickets.findAll(filter.toSpecification(onlyCreatedBy), pageable).map(TicketResponse::from));
    }

    @Transactional(readOnly = true)
    public TicketResponse get(Long id, CurrentUser user) {
        return TicketResponse.from(findVisible(id, user));
    }

    @Transactional
    public TicketResponse update(Long id, UpdateTicketRequest request) {
        Ticket ticket = tickets.findById(id).orElseThrow(() -> new TicketNotFoundException(id));
        if (request.category() != null || request.priority() != null) {
            ticket.reclassify(request.category(), request.priority());
        }
        if (request.status() != null) {
            ticket.changeStatus(request.status());
        }
        if (request.assignee() != null) {
            boolean staff = users.findByUsername(request.assignee())
                    .map(user -> user.getRole() == Role.AGENT || user.getRole() == Role.ADMIN)
                    .orElse(false);
            if (!staff) {
                throw new InvalidAssigneeException(request.assignee());
            }
            ticket.assignTo(request.assignee());
        }
        return TicketResponse.from(ticket);
    }

    /** How good is the automatic triage? The share of LLM decisions that agents had to correct. */
    @Transactional(readOnly = true)
    public TriageStats triageStats() {
        List<TicketRepository.TriageSourceStats> rows = tickets.triageStatsBySource();
        List<TriageStats.SourceStats> bySource = rows.stream()
                .map(row -> new TriageStats.SourceStats(row.getSource(), row.getTotal(), row.getOverridden()))
                .toList();
        long total = rows.stream().mapToLong(TicketRepository.TriageSourceStats::getTotal).sum();
        long pendingReview = rows.stream().mapToLong(TicketRepository.TriageSourceStats::getPendingReview).sum();
        double llmOverrideRate = rows.stream()
                .filter(row -> row.getSource() == TriageSource.LLM && row.getTotal() > 0)
                .mapToDouble(row -> (double) row.getOverridden() / row.getTotal())
                .findFirst()
                .orElse(0.0);
        return new TriageStats(total, pendingReview, llmOverrideRate, bySource);
    }

    /**
     * A customer asking for someone else's ticket gets 404, not 403: a 403 would confirm that the id
     * exists, which lets an attacker enumerate tickets.
     */
    private Ticket findVisible(Long id, CurrentUser user) {
        Ticket ticket = tickets.findById(id).orElseThrow(() -> new TicketNotFoundException(id));
        if (!user.staff() && !ticket.getCreatedBy().equals(user.username())) {
            throw new TicketNotFoundException(id);
        }
        return ticket;
    }
}
