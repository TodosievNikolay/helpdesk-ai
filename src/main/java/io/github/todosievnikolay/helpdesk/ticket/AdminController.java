package io.github.todosievnikolay.helpdesk.ticket;

import io.github.todosievnikolay.helpdesk.ticket.dto.TriageStats;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Access is restricted to ROLE_ADMIN by the URL rule in SecurityConfig ("/api/admin/**"). */
@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin")
public class AdminController {

    private final TicketService ticketService;

    public AdminController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping("/triage-stats")
    @Operation(summary = "Quality of automatic triage", description = "How many AI decisions agents had to correct.")
    public TriageStats triageStats() {
        return ticketService.triageStats();
    }
}
