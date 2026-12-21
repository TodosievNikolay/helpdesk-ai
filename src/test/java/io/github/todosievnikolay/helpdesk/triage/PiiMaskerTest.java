package io.github.todosievnikolay.helpdesk.triage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class PiiMaskerTest {

    private final PiiMasker masker = new PiiMasker();

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Write to jan.kowalski@example.com please | Write to [EMAIL] please",
            "Refund to PL61 1090 1014 0000 0712 1981 2874 | Refund to [IBAN]",
            "Card 4111 1111 1111 1111 was charged twice | Card [CARD] was charged twice",
            "Card 4111-1111-1111-1111 | Card [CARD]",
            "Call me at +48 600 123 456 | Call me at [PHONE]",
            "Call me at (555) 123-4567 ext | Call me at [PHONE] ext",
    })
    void masksPersonalData(String input, String expected) {
        assertThat(masker.mask(input)).isEqualTo(expected);
    }

    @Test
    void longNumberThatFailsLuhnIsNotTreatedAsCard() {
        // 16 digits, invalid checksum: an order id, not a card. Too long for a phone number as well.
        assertThat(masker.mask("Order 1234 5678 9012 3456 is missing")).isEqualTo("Order 1234 5678 9012 3456 is missing");
    }

    @Test
    void keepsDatesVersionsAndShortNumbers() {
        String text = "Since 2026-12-20 version 3.5.16 fails with error 500 on 3 servers";
        assertThat(masker.mask(text)).isEqualTo(text);
    }

    @Test
    void keepsSpecialReplacementCharactersIntact() {
        // '$' and '\' are special in Matcher replacement strings; unmasked text must come back unchanged
        String text = "Paid $120 for order 1234567890123456 \\ path";
        assertThat(masker.mask(text)).isEqualTo(text);
    }

    @Test
    void luhnCheck() {
        assertThat(PiiMasker.passesLuhn("4111111111111111")).isTrue();
        assertThat(PiiMasker.passesLuhn("4111111111111112")).isFalse();
    }
}
