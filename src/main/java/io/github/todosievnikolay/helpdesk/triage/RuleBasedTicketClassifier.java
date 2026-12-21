package io.github.todosievnikolay.helpdesk.triage;

import io.github.todosievnikolay.helpdesk.ticket.Category;
import io.github.todosievnikolay.helpdesk.ticket.Priority;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Keyword baseline. Cheap, deterministic, works offline and never fails, so it is used when the LLM is turned
 * off or unavailable. It is also the bar the LLM has to beat in the evaluation test.
 */
@Component
public class RuleBasedTicketClassifier implements TicketClassifier {

    private static final Map<Category, List<Pattern>> CATEGORY_KEYWORDS = new EnumMap<>(Category.class);
    private static final List<Pattern> HIGH_PRIORITY = keywords("urgent", "asap", "immediately", "blocked", "cannot work",
            "can't work", "charged twice", "double charged", "lost data", "data loss", "deadline");
    private static final List<Pattern> LOW_PRIORITY = keywords("question", "how do i", "how can i", "is it possible",
            "would be nice", "suggestion", "typo", "cosmetic", "just wondering", "feedback");

    static {
        CATEGORY_KEYWORDS.put(Category.BILLING, keywords("invoice", "payment", "refund", "charged", "charge", "billing",
                "subscription", "price", "pricing", "receipt", "vat", "paid", "plan upgrade", "credit card"));
        CATEGORY_KEYWORDS.put(Category.TECHNICAL, keywords("error", "bug", "crash", "crashes", "exception", "not working",
                "doesn't work", "broken", "slow", "timeout", "timed out", "500", "api", "integration", "sync",
                "fails", "failed", "freezes", "outage", "down", "blank page", "loading"));
        CATEGORY_KEYWORDS.put(Category.ACCOUNT, keywords("login", "log in", "password", "2fa", "two-factor", "locked",
                "sign in", "sign-in", "username", "reset link", "permission", "access rights", "my account",
                "verification code", "email address change"));
        CATEGORY_KEYWORDS.put(Category.FEATURE_REQUEST, keywords("feature", "would be nice", "please add", "suggestion",
                "could you add", "would be great", "would love", "dark mode", "it would help", "wish", "idea"));
    }

    @Override
    public TriageResult classify(TicketContent ticket) {
        String text = ticket.fullText().toLowerCase(Locale.ROOT);

        Category best = Category.OTHER;
        int bestScore = 0;
        int runnerUpScore = 0;
        for (var entry : CATEGORY_KEYWORDS.entrySet()) {
            int score = countMatches(entry.getValue(), text);
            if (score > bestScore) {
                runnerUpScore = bestScore;
                bestScore = score;
                best = entry.getKey();
            } else if (score > runnerUpScore) {
                runnerUpScore = score;
            }
        }

        return new TriageResult(best, priority(text), summary(ticket), confidence(bestScore, runnerUpScore));
    }

    private static Priority priority(String text) {
        if (countMatches(HIGH_PRIORITY, text) > 0) {
            return Priority.HIGH;
        }
        if (countMatches(LOW_PRIORITY, text) > 0) {
            return Priority.LOW;
        }
        return Priority.MEDIUM;
    }

    /** Clear winner: 0.6 - 0.8, tie: 0.4, nothing matched: 0.3. Low values send the ticket to human review. */
    private static double confidence(int best, int runnerUp) {
        if (best == 0) {
            return 0.3;
        }
        if (best == runnerUp) {
            return 0.4;
        }
        return 0.5 + 0.1 * Math.min(best - runnerUp, 3);
    }

    private static String summary(TicketContent ticket) {
        String subject = ticket.subject().strip();
        return subject.length() <= 200 ? subject : subject.substring(0, 197) + "...";
    }

    private static int countMatches(List<Pattern> patterns, String text) {
        int count = 0;
        for (Pattern pattern : patterns) {
            if (pattern.matcher(text).find()) {
                count++;
            }
        }
        return count;
    }

    /** Whole-word match, so "api" does not match "capital". */
    private static List<Pattern> keywords(String... words) {
        return java.util.Arrays.stream(words)
                .map(word -> Pattern.compile("(?<![a-z0-9])" + Pattern.quote(word) + "(?![a-z0-9])"))
                .toList();
    }
}
