package cl.goldenoddjobs.payments.events;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.concurrent.TimeUnit;

/**
 * Publishes payment events synchronously: the user only sees "approved" once Kafka confirmed
 * the event. If Kafka does not answer, the payment fails with 503 and nothing is unlocked.
 * The key is the request id, so all events of one request land in the same partition, in order.
 */
@Component
public class PaymentEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;

    public PaymentEventPublisher(KafkaTemplate<String, String> kafkaTemplate,
                                 ObjectMapper objectMapper,
                                 @Value("${payments.topic:pagos}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topic = topic;
    }

    public void publish(PaymentEvent event) {
        try {
            String json = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(topic, event.entity().id(), json).get(10, TimeUnit.SECONDS);
            log.info("Event {} {} published to {}", event.type(), event.eventId(), topic);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw unavailable(event, e);
        } catch (Exception e) {
            throw unavailable(event, e);
        }
    }

    private ResponseStatusException unavailable(PaymentEvent event, Exception cause) {
        log.error("Event {} {} could not be published: {}", event.type(), event.eventId(), cause.getMessage());
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "No se pudo procesar el pago en este momento, intenta de nuevo");
    }
}
