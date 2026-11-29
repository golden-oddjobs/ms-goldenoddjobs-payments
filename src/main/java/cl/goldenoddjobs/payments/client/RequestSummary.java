package cl.goldenoddjobs.payments.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** The fields of a ms-solicitudes request that a payment needs. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record RequestSummary(
        @JsonProperty("id") Long id,
        @JsonProperty("titulo") String title,
        @JsonProperty("estado") String status,
        @JsonProperty("solicitanteSub") String requesterSub) {

    public static final String DELIVERED = "ENTREGADA";
    public static final String PAID = "PAGADA";
}
