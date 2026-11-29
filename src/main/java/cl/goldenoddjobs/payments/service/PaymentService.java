package cl.goldenoddjobs.payments.service;

import cl.goldenoddjobs.payments.card.CardValidator;
import cl.goldenoddjobs.payments.client.RequestSummary;
import cl.goldenoddjobs.payments.client.RequestsClient;
import cl.goldenoddjobs.payments.dto.PaymentRequest;
import cl.goldenoddjobs.payments.dto.PaymentResult;
import cl.goldenoddjobs.payments.dto.PurchaseView;
import cl.goldenoddjobs.payments.events.PaymentEvent;
import cl.goldenoddjobs.payments.events.PaymentEventPublisher;
import cl.goldenoddjobs.payments.repository.PurchaseRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

import static cl.goldenoddjobs.payments.events.PaymentEvent.data;

/**
 * Charges a delivered request with a test card and publishes the result to Kafka.
 * The rest happens asynchronously in the consumers: c_desbloqueo marks it PAGADA,
 * c_compras records the purchase and c_logs writes the audit entry.
 */
@Service
public class PaymentService {

    private final CardValidator cardValidator;
    private final RequestsClient requestsClient;
    private final PurchaseRepository purchaseRepository;
    private final PaymentEventPublisher publisher;
    private final int amount;
    private final String currency;

    public PaymentService(CardValidator cardValidator,
                          RequestsClient requestsClient,
                          PurchaseRepository purchaseRepository,
                          PaymentEventPublisher publisher,
                          @Value("${payments.amount:50000}") int amount,
                          @Value("${payments.currency:CLP}") String currency) {
        this.cardValidator = cardValidator;
        this.requestsClient = requestsClient;
        this.purchaseRepository = purchaseRepository;
        this.publisher = publisher;
        this.amount = amount;
        this.currency = currency;
    }

    public PaymentResult pay(PaymentRequest payment, Jwt jwt) {
        CardValidator.CardCheck card = cardValidator.check(
                payment.cardNumber(), payment.holder(), payment.expiry(), payment.cvv());

        RequestSummary request = requestsClient.findForRequester(payment.requestId(), jwt.getTokenValue());
        if (!jwt.getSubject().equals(request.requesterSub())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud " + payment.requestId() + " no encontrada");
        }
        if (RequestSummary.PAID.equals(request.status()) || purchaseRepository.existsByRequestId(request.id())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Esta solicitud ya está pagada");
        }
        if (!RequestSummary.DELIVERED.equals(request.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Solo puedes pagar cuando el desarrollador entregó la app (estado " + request.status() + ")");
        }

        String paymentId = "pay_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        String email = payment.email() != null && !payment.email().isBlank()
                ? payment.email() : jwt.getClaimAsString("username");
        String type = card.approved() ? PaymentEvent.APPROVED : PaymentEvent.DECLINED;

        publisher.publish(PaymentEvent.of(type, jwt, email, request.id(), data(
                "paymentId", paymentId,
                "requestId", request.id(),
                "requestTitle", request.title(),
                "amount", amount,
                "currency", currency,
                "cardLast4", card.last4(),
                "requesterSub", jwt.getSubject(),
                "requesterEmail", email,
                "reason", card.approved() ? null : "Tarjeta rechazada por el emisor")));

        return card.approved()
                ? new PaymentResult(paymentId, PaymentResult.APPROVED, amount, currency, card.last4(),
                        "Pago aprobado. Tu app se desbloquea en unos segundos.")
                : new PaymentResult(paymentId, PaymentResult.DECLINED, amount, currency, card.last4(),
                        "La tarjeta fue rechazada. Prueba con otra tarjeta.");
    }

    public List<PurchaseView> myPurchases(Jwt jwt) {
        return purchaseRepository.findByRequesterSubOrderByPaidAtDesc(jwt.getSubject())
                .stream().map(PurchaseView::from).toList();
    }
}
