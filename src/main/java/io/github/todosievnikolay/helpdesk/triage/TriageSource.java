package io.github.todosievnikolay.helpdesk.triage;

public enum TriageSource {
    /** Classified by Claude. */
    LLM,
    /** Classified by keyword rules because the LLM is turned off. */
    RULES,
    /** The LLM was on but failed (timeout, refusal, invalid answer), so the rules took over. */
    RULES_FALLBACK
}
