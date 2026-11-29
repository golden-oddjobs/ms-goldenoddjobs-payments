package cl.goldenoddjobs.payments.card;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Simulated card processor. Only two test cards are accepted, like a real gateway's sandbox:
 *   4242 4242 4242 4242 -> approved
 *   4000 0000 0000 0002 -> declined
 * The full number and the CVV are never stored or logged; only the last 4 digits leave this class.
 */
@Component
public class CardValidator {

    public static final String APPROVED_CARD = "4242424242424242";
    public static final String DECLINED_CARD = "4000000000000002";

    private static final DateTimeFormatter EXPIRY = DateTimeFormatter.ofPattern("MM/yy");

    private final Clock clock;

    public CardValidator() {
        this(Clock.systemDefaultZone());
    }

    public CardValidator(Clock clock) {
        this.clock = clock;
    }

    public record CardCheck(boolean approved, String last4) {
    }

    public CardCheck check(String number, String holder, String expiry, String cvv) {
        String digits = number == null ? "" : number.replaceAll("[\\s-]", "");
        if (!digits.matches("\\d{13,19}") || !passesLuhn(digits)) {
            throw invalid("Número de tarjeta inválido");
        }
        if (holder == null || holder.isBlank()) {
            throw invalid("Ingresa el nombre del titular");
        }
        if (cvv == null || !cvv.matches("\\d{3,4}")) {
            throw invalid("CVV inválido");
        }
        checkExpiry(expiry);

        String last4 = digits.substring(digits.length() - 4);
        if (APPROVED_CARD.equals(digits)) {
            return new CardCheck(true, last4);
        }
        if (DECLINED_CARD.equals(digits)) {
            return new CardCheck(false, last4);
        }
        throw invalid("Usa una tarjeta de prueba: 4242 4242 4242 4242 (aprobada) o 4000 0000 0000 0002 (rechazada)");
    }

    private void checkExpiry(String expiry) {
        YearMonth date;
        try {
            date = YearMonth.parse(expiry == null ? "" : expiry.trim(), EXPIRY);
        } catch (DateTimeParseException e) {
            throw invalid("Fecha de vencimiento inválida (usa MM/AA)");
        }
        if (date.isBefore(YearMonth.now(clock))) {
            throw invalid("La tarjeta está vencida");
        }
    }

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

    private static ResponseStatusException invalid(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
