package cl.goldenoddjobs.payments.service;

import cl.goldenoddjobs.payments.card.CardValidator;
import cl.goldenoddjobs.payments.client.RequestSummary;
import cl.goldenoddjobs.payments.client.RequestsClient;
import cl.goldenoddjobs.payments.dto.PaymentRequest;
import cl.goldenoddjobs.payments.dto.PaymentResult;
import cl.goldenoddjobs.payments.events.PaymentEvent;
import cl.goldenoddjobs.payments.events.PaymentEventPublisher;
import cl.goldenoddjobs.payments.repository.PurchaseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentServiceTest {

    private RequestsClient requestsClient;
    private PurchaseRepository purchases;
    private PaymentEventPublisher publisher;
    private PaymentService service;

    private final Jwt requester = Jwt.withTokenValue("user-token").header("alg", "none").subject("req-1")
            .claim("cognito:groups", List.of("SOLICITANTE")).claim("username", "ana@example.com")
            .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();

    @BeforeEach
    void setUp() {
        requestsClient = mock(RequestsClient.class);
        purchases = mock(PurchaseRepository.class);
        publisher = mock(PaymentEventPublisher.class);
        CardValidator cards = new CardValidator(Clock.fixed(Instant.parse("2026-11-29T12:00:00Z"), ZoneOffset.UTC));
        service = new PaymentService(cards, requestsClient, purchases, publisher, 50000, "CLP");
    }

    private static PaymentRequest pay(String card) {
        return new PaymentRequest(42L, card, "Ana Pérez", "12/28", "123", null);
    }

    private void requestIs(String status, String owner) {
        when(requestsClient.findForRequester(42L, "user-token"))
                .thenReturn(new RequestSummary(42L, "App de turnos", status, owner));
    }

    private PaymentEvent publishedEvent() {
        ArgumentCaptor<PaymentEvent> captor = ArgumentCaptor.forClass(PaymentEvent.class);
        verify(publisher).publish(captor.capture());
        return captor.getValue();
    }

    @Test
    void approvedCardPublishesPaymentApprovedWithWhatTheConsumersNeed() {
        requestIs("ENTREGADA", "req-1");

        PaymentResult result = service.pay(pay(CardValidator.APPROVED_CARD), requester);

        assertEquals(PaymentResult.APPROVED, result.status());
        assertEquals(50000, result.amount());
        PaymentEvent event = publishedEvent();
        assertEquals(PaymentEvent.APPROVED, event.type());
        assertEquals("42", event.entity().id());
        assertEquals(result.paymentId(), event.data().get("paymentId"));
        assertEquals(42L, event.data().get("requestId"));
        assertEquals("req-1", event.data().get("requesterSub"));
        assertEquals("ana@example.com", event.data().get("requesterEmail"));
        assertEquals("4242", event.data().get("cardLast4"));
        assertFalse(event.data().containsKey("reason"));
    }

    @Test
    void declinedCardPublishesPaymentRejected() {
        requestIs("ENTREGADA", "req-1");

        PaymentResult result = service.pay(pay(CardValidator.DECLINED_CARD), requester);

        assertEquals(PaymentResult.DECLINED, result.status());
        assertEquals(PaymentEvent.DECLINED, publishedEvent().type());
    }

    @Test
    void cannotPayARequestTheDeveloperHasNotDelivered() {
        requestIs("ACEPTADA", "req-1");

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.pay(pay(CardValidator.APPROVED_CARD), requester));

        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
        verifyNoInteractions(publisher);
    }

    @Test
    void cannotPayTwice() {
        requestIs("ENTREGADA", "req-1");
        when(purchases.existsByRequestId(42L)).thenReturn(true);

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.pay(pay(CardValidator.APPROVED_CARD), requester));

        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
        verifyNoInteractions(publisher);
    }

    @Test
    void cannotPaySomeoneElsesRequest() {
        requestIs("ENTREGADA", "req-2");

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.pay(pay(CardValidator.APPROVED_CARD), requester));

        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
        verifyNoInteractions(publisher);
    }

    @Test
    void invalidCardIsRejectedBeforeCallingAnyService() {
        assertThrows(ResponseStatusException.class, () -> service.pay(pay("1234"), requester));
        verifyNoInteractions(requestsClient, publisher);
    }
}
