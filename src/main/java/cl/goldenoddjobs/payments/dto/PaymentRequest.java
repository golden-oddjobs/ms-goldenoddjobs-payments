package cl.goldenoddjobs.payments.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Body of POST /api/pagos. JSON keys stay in Spanish like the rest of the API. */
public record PaymentRequest(
        @JsonProperty("solicitudId") @NotNull Long requestId,
        @JsonProperty("numeroTarjeta") @NotBlank String cardNumber,
        @JsonProperty("titular") @NotBlank String holder,
        @JsonProperty("vencimiento") @NotBlank String expiry,
        @JsonProperty("cvv") @NotBlank String cvv,
        @JsonProperty("email") String email) {

    /** Never print the card number or the CVV, not even in logs or error messages. */
    @Override
    public String toString() {
        return "PaymentRequest[requestId=" + requestId + ", card=****, holder=" + holder + "]";
    }
}
