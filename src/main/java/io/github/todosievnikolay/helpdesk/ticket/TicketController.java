package io.github.todosievnikolay.helpdesk.ticket;

import io.github.todosievnikolay.helpdesk.ticket.dto.CreateTicketRequest;
import io.github.todosievnikolay.helpdesk.ticket.dto.PageResponse;
import io.github.todosievnikolay.helpdesk.ticket.dto.TicketResponse;
import io.github.todosievnikolay.helpdesk.ticket.dto.UpdateTicketRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/tickets")
@Tag(name = "Tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping
    @Operation(summary = "Create a ticket", description = "The ticket is classified automatically before it is saved.")
    public ResponseEntity<TicketResponse> create(@Valid @RequestBody CreateTicketRequest request, Authentication authentication) {
        TicketResponse created = ticketService.create(request, authentication.getName());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "List tickets", description = "Customers see their own tickets, agents and admins see all.")
    public PageResponse<TicketResponse> list(
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) Category category,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) Boolean needsReview,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            Authentication authentication) {
        return ticketService.list(new TicketFilter(status, category, priority, needsReview), pageable,
                CurrentUser.from(authentication));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a ticket")
    public TicketResponse get(@PathVariable Long id, Authentication authentication) {
        return ticketService.get(id, CurrentUser.from(authentication));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('AGENT', 'ADMIN')")
    @Operation(summary = "Update status, assignee or correct the classification (agents only)")
    public TicketResponse update(@PathVariable Long id, @Valid @RequestBody UpdateTicketRequest request) {
        return ticketService.update(id, request);
    }
}
