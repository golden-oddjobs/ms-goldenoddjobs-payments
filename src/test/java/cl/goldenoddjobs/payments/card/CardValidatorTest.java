package cl.goldenoddjobs.payments.card;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class CardValidatorTest {

    // "Today" is November 2026 for every test
    private final CardValidator validator =
            new CardValidator(Clock.fixed(Instant.parse("2026-11-29T12:00:00Z"), ZoneOffset.UTC));

    private ResponseStatusException rejected(String number, String holder, String expiry, String cvv) {
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> validator.check(number, holder, expiry, cvv));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatusCode());
        return e;
    }

    @Test
    void approvedTestCardIsApprovedAndOnlyKeepsTheLast4() {
        CardValidator.CardCheck check = validator.check("4242 4242 4242 4242", "Ana Pérez", "12/28", "123");
        assertTrue(check.approved());
        assertEquals("4242", check.last4());
    }

    @Test
    void declinedTestCardIsDeclined() {
        CardValidator.CardCheck check = validator.check("4000-0000-0000-0002", "Ana Pérez", "11/26", "123");
        assertFalse(check.approved());
        assertEquals("0002", check.last4());
    }

    @Test
    void aRealLookingCardThatIsNotATestCardIsRefused() {
        // Valid Luhn, but not one of the sandbox cards
        assertTrue(rejected("5555555555554444", "Ana", "12/28", "123").getReason().contains("tarjeta de prueba"));
    }

    @Test
    void badNumberHolderCvvOrExpiryAreRefused() {
        rejected("4242424242424241", "Ana", "12/28", "123"); // fails Luhn
        rejected("4242424242424242", " ", "12/28", "123");
        rejected("4242424242424242", "Ana", "12/28", "12");
        rejected("4242424242424242", "Ana", "13/28", "123");
        assertEquals("La tarjeta está vencida", rejected("4242424242424242", "Ana", "10/26", "123").getReason());
    }

    @Test
    void luhnAlgorithmMatchesKnownValues() {
        assertTrue(CardValidator.passesLuhn("4242424242424242"));
        assertTrue(CardValidator.passesLuhn("4000000000000002"));
        assertFalse(CardValidator.passesLuhn("4242424242424243"));
    }
}
