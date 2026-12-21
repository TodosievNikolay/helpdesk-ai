package io.github.todosievnikolay.helpdesk.triage;

import org.springframework.stereotype.Component;

import java.util.regex.MatchResult;
import java.util.regex.Pattern;

/**
 * Replaces personal data with placeholders before ticket text leaves our system for a third-party API.
 * The classifier does not need an email address or a card number to pick a category (data minimisation, GDPR).
 *
 * <p>Order matters: e-mails and IBANs first (they contain digits), then card numbers (checked with the Luhn
 * algorithm to avoid masking any long number), and phone numbers last.
 * Regexes catch the common formats, not every possible one; this lowers the risk, it does not remove it.
 */
@Component
public class PiiMasker {

    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private static final Pattern IBAN = Pattern.compile("\\b[A-Z]{2}\\d{2}(?: ?[A-Z0-9]{4}){2,7}(?: ?[A-Z0-9]{1,4})?\\b");
    private static final Pattern CARD_CANDIDATE = Pattern.compile("\\b(?:\\d[ -]?){12,18}\\d\\b");
    private static final Pattern PHONE_CANDIDATE = Pattern.compile("(?<![\\w+])\\+?\\(?\\d[\\d ().-]{7,}\\d(?!\\w)");

    public String mask(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        String masked = EMAIL.matcher(text).replaceAll("[EMAIL]");
        masked = IBAN.matcher(masked).replaceAll("[IBAN]");
        masked = CARD_CANDIDATE.matcher(masked).replaceAll(PiiMasker::maskIfCard);
        masked = PHONE_CANDIDATE.matcher(masked).replaceAll(PiiMasker::maskIfPhone);
        return masked;
    }

    private static String maskIfCard(MatchResult match) {
        String digits = match.group().replaceAll("\\D", "");
        return passesLuhn(digits) ? "[CARD]" : quote(match.group());
    }

    private static String maskIfPhone(MatchResult match) {
        int digits = match.group().replaceAll("\\D", "").length();
        return digits >= 9 && digits <= 15 ? "[PHONE]" : quote(match.group());
    }

    /** Luhn checksum, used by all payment card numbers. */
    static boolean passesLuhn(String digits) {
        int sum = 0;
        boolean doubleIt = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (doubleIt) {
                d *= 2;
                if (d > 9) {
                    d -= 9;
                }
            }
            sum += d;
            doubleIt = !doubleIt;
        }
        return sum % 10 == 0;
    }

    /** replaceAll treats '$' and '\' in the replacement specially; returning the original text must escape them. */
    private static String quote(String original) {
        return java.util.regex.Matcher.quoteReplacement(original);
    }
}
