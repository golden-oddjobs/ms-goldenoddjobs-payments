package cl.goldenoddjobs.payments.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PaymentResult(
        @JsonProperty("pagoId") String paymentId,
        @JsonProperty("estado") String status,
        @JsonProperty("monto") int amount,
        @JsonProperty("moneda") String currency,
        @JsonProperty("ultimos4") String cardLast4,
        @JsonProperty("mensaje") String message) {

    public static final String APPROVED = "APROBADO";
    public static final String DECLINED = "RECHAZADO";
}
