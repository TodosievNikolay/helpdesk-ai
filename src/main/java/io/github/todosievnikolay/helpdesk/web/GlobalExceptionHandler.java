package io.github.todosievnikolay.helpdesk.web;

import io.github.todosievnikolay.helpdesk.auth.UsernameTakenException;
import io.github.todosievnikolay.helpdesk.ticket.InvalidAssigneeException;
import io.github.todosievnikolay.helpdesk.ticket.InvalidStatusTransitionException;
import io.github.todosievnikolay.helpdesk.ticket.TicketNotFoundException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.Map;

/** Every error is returned as RFC 9457 Problem Details ({@code application/problem+json}). */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(TicketNotFoundException.class)
    public ProblemDetail handleNotFound(TicketNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "Ticket not found", e.getMessage());
    }

    @ExceptionHandler({InvalidStatusTransitionException.class, UsernameTakenException.class})
    public ProblemDetail handleConflict(RuntimeException e) {
        return problem(HttpStatus.CONFLICT, "Conflict", e.getMessage());
    }

    @ExceptionHandler(InvalidAssigneeException.class)
    public ProblemDetail handleInvalidAssignee(InvalidAssigneeException e) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid assignee", e.getMessage());
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ProblemDetail handleOptimisticLock(ObjectOptimisticLockingFailureException e) {
        return problem(HttpStatus.CONFLICT, "Concurrent update",
                "The ticket was changed by someone else in the meantime. Reload it and try again.");
    }

    /** Wrong username or password at login. The message does not say which one was wrong. */
    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleBadCredentials(AuthenticationException e) {
        return problem(HttpStatus.UNAUTHORIZED, "Authentication failed", "Invalid username or password");
    }

    @ExceptionHandler(PropertyReferenceException.class)
    public ProblemDetail handleBadSort(PropertyReferenceException e) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid sort property", e.getMessage());
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Validation failed", "The request contains invalid fields");
        problem.setProperty("errors", errors);
        return ResponseEntity.badRequest().body(problem);
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
