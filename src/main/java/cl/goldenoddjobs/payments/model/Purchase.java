package cl.goldenoddjobs.payments.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

/** A purchase written by the golden-purchases Lambda. This service only reads it. */
@Entity
@Immutable
@Table(name = "compra")
public class Purchase {

    @Id
    private Long id;

    @Column(name = "pago_id")
    private String paymentId;

    @Column(name = "solicitud_id")
    private Long requestId;

    @Column(name = "solicitante_sub")
    private String requesterSub;

    @Column(name = "monto")
    private Integer amount;

    @Column(name = "moneda")
    private String currency;

    @Column(name = "tarjeta_ultimos4")
    private String cardLast4;

    @Column(name = "pagado_en")
    private Instant paidAt;

    protected Purchase() {
    }

    public Purchase(Long id, String paymentId, Long requestId, String requesterSub, Integer amount,
                    String currency, String cardLast4, Instant paidAt) {
        this.id = id;
        this.paymentId = paymentId;
        this.requestId = requestId;
        this.requesterSub = requesterSub;
        this.amount = amount;
        this.currency = currency;
        this.cardLast4 = cardLast4;
        this.paidAt = paidAt;
    }

    public Long getId() { return id; }
    public String getPaymentId() { return paymentId; }
    public Long getRequestId() { return requestId; }
    public String getRequesterSub() { return requesterSub; }
    public Integer getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getCardLast4() { return cardLast4; }
    public Instant getPaidAt() { return paidAt; }
}
