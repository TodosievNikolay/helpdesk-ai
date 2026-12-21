package io.github.todosievnikolay.helpdesk.ticket;

import io.github.todosievnikolay.helpdesk.triage.TriageDecision;
import io.github.todosievnikolay.helpdesk.triage.TriageSource;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

@Entity
@Table(name = "tickets")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String subject;

    @Column(nullable = false, columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TicketStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Priority priority;

    @Column(length = 300)
    private String summary;

    @Enumerated(EnumType.STRING)
    @Column(name = "triage_source", nullable = false, length = 20)
    private TriageSource triageSource;

    @Column(name = "triage_confidence", nullable = false)
    private double triageConfidence;

    /** Set when the classification is uncertain or was changed by a guardrail: an agent should look at it. */
    @Column(name = "needs_review", nullable = false)
    private boolean needsReview;

    /** Set when an agent corrected the automatic classification. Used to measure how often the AI is wrong. */
    @Column(name = "human_override", nullable = false)
    private boolean humanOverride;

    @Column(name = "created_by", nullable = false, length = 50)
    private String createdBy;

    @Column(length = 50)
    private String assignee;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    protected Ticket() {
        // required by JPA
    }

    public static Ticket open(String subject, String description, String createdBy, TriageDecision triage) {
        Ticket ticket = new Ticket();
        ticket.subject = subject;
        ticket.description = description;
        ticket.createdBy = createdBy;
        ticket.status = TicketStatus.OPEN;
        ticket.category = triage.category();
        ticket.priority = triage.priority();
        ticket.summary = triage.summary();
        ticket.triageSource = triage.source();
        ticket.triageConfidence = triage.confidence();
        ticket.needsReview = triage.needsReview();
        ticket.createdAt = Instant.now();
        ticket.updatedAt = ticket.createdAt;
        return ticket;
    }

    public void changeStatus(TicketStatus next) {
        if (next == status) {
            return;
        }
        if (!status.canMoveTo(next)) {
            throw new InvalidStatusTransitionException(status, next);
        }
        status = next;
        touch();
    }

    /** An agent corrects the category and/or priority. A real change is recorded as a human override. */
    public void reclassify(Category newCategory, Priority newPriority) {
        boolean changed = (newCategory != null && newCategory != category)
                || (newPriority != null && newPriority != priority);
        if (newCategory != null) {
            category = newCategory;
        }
        if (newPriority != null) {
            priority = newPriority;
        }
        if (changed) {
            humanOverride = true;
        }
        needsReview = false; // a human has looked at it
        touch();
    }

    public void assignTo(String agent) {
        assignee = agent;
        touch();
    }

    private void touch() {
        updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getSubject() {
        return subject;
    }

    public String getDescription() {
        return description;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public Category getCategory() {
        return category;
    }

    public Priority getPriority() {
        return priority;
    }

    public String getSummary() {
        return summary;
    }

    public TriageSource getTriageSource() {
        return triageSource;
    }

    public double getTriageConfidence() {
        return triageConfidence;
    }

    public boolean isNeedsReview() {
        return needsReview;
    }

    public boolean isHumanOverride() {
        return humanOverride;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public String getAssignee() {
        return assignee;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
