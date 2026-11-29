package cl.goldenoddjobs.payments.dto;

import cl.goldenoddjobs.payments.model.Purchase;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record PurchaseView(
        @JsonProperty("pagoId") String paymentId,
        @JsonProperty("solicitudId") Long requestId,
        @JsonProperty("monto") Integer amount,
        @JsonProperty("moneda") String currency,
        @JsonProperty("ultimos4") String cardLast4,
        @JsonProperty("pagadoEn") Instant paidAt) {

    public static PurchaseView from(Purchase purchase) {
        return new PurchaseView(purchase.getPaymentId(), purchase.getRequestId(), purchase.getAmount(),
                purchase.getCurrency(), purchase.getCardLast4(), purchase.getPaidAt());
    }
}
