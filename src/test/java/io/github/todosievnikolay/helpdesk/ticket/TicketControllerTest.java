package io.github.todosievnikolay.helpdesk.ticket;

import io.github.todosievnikolay.helpdesk.config.SecurityConfig;
import io.github.todosievnikolay.helpdesk.ticket.dto.CreateTicketRequest;
import io.github.todosievnikolay.helpdesk.ticket.dto.TicketResponse;
import io.github.todosievnikolay.helpdesk.ticket.dto.TriageStats;
import io.github.todosievnikolay.helpdesk.triage.TriageSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Web layer and security rules, with the real SecurityConfig and a mocked service. */
@WebMvcTest(controllers = {TicketController.class, AdminController.class})
@Import(SecurityConfig.class)
class TicketControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private TicketService ticketService;

    @MockitoBean
    private UserDetailsService userDetailsService; // needed by the AuthenticationManager in SecurityConfig

    @Test
    void requestWithoutTokenIsRejected() throws Exception {
        mvc.perform(get("/api/tickets")).andExpect(status().isUnauthorized());
    }

    @Test
    void customerCreatesTicket() throws Exception {
        when(ticketService.create(any(), eq("anna"))).thenReturn(sampleTicket());

        mvc.perform(post("/api/tickets").with(user("anna", "CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"subject": "Export broken", "description": "CSV export returns an empty file"}"""))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/tickets/42")))
                .andExpect(jsonPath("$.category").value("TECHNICAL"))
                .andExpect(jsonPath("$.triage.source").value("LLM"));

        verify(ticketService).create(new CreateTicketRequest("Export broken", "CSV export returns an empty file"), "anna");
    }

    @Test
    void invalidTicketIsRejectedWithFieldErrors() throws Exception {
        mvc.perform(post("/api/tickets").with(user("anna", "CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"subject": "", "description": "something"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.subject").exists());

        verify(ticketService, never()).create(any(), any());
    }

    @Test
    void customerCannotUpdateTickets() throws Exception {
        mvc.perform(patch("/api/tickets/42").with(user("anna", "CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"priority": "CRITICAL"}"""))
                .andExpect(status().isForbidden());

        verify(ticketService, never()).update(any(), any());
    }

    @Test
    void agentUpdatesTicket() throws Exception {
        when(ticketService.update(eq(42L), any())).thenReturn(sampleTicket());

        mvc.perform(patch("/api/tickets/42").with(user("bob", "AGENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "IN_PROGRESS", "assignee": "bob"}"""))
                .andExpect(status().isOk());
    }

    @Test
    void invalidTransitionIsConflict() throws Exception {
        when(ticketService.update(eq(42L), any()))
                .thenThrow(new InvalidStatusTransitionException(TicketStatus.OPEN, TicketStatus.RESOLVED));

        mvc.perform(patch("/api/tickets/42").with(user("bob", "AGENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "RESOLVED"}"""))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("A ticket cannot go from OPEN to RESOLVED"));
    }

    @Test
    void missingTicketIsProblemDetail404() throws Exception {
        when(ticketService.get(eq(99L), any())).thenThrow(new TicketNotFoundException(99L));

        mvc.perform(get("/api/tickets/99").with(user("anna", "CUSTOMER")))
                .andExpect(status().isNotFound())
                .andExpect(header().string("Content-Type", "application/problem+json"))
                .andExpect(jsonPath("$.title").value("Ticket not found"));
    }

    @Test
    void triageStatsAreForAdminsOnly() throws Exception {
        when(ticketService.triageStats()).thenReturn(new TriageStats(10, 2, 0.1,
                List.of(new TriageStats.SourceStats(TriageSource.LLM, 10, 1))));

        mvc.perform(get("/api/admin/triage-stats").with(user("bob", "AGENT"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/triage-stats").with(user("root", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.llmOverrideRate").value(0.1));
    }

    private static RequestPostProcessor user(String username, String role) {
        return jwt().jwt(token -> token.subject(username)).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private static TicketResponse sampleTicket() {
        Instant now = Instant.parse("2026-12-20T10:00:00Z");
        return new TicketResponse(42L, "Export broken", "CSV export returns an empty file", TicketStatus.OPEN,
                Category.TECHNICAL, Priority.MEDIUM, "CSV export is empty",
                new TicketResponse.Triage(TriageSource.LLM, 0.92, false, false),
                "anna", null, now, now);
    }
}
