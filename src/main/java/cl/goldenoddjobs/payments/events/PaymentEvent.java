package cl.goldenoddjobs.payments.events;

import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Event published to the Kafka topic "pagos". Same contract as every Golden-Oddjobs event:
 * eventId, type, occurredAt, actor, entity and data. Three consumer groups read it:
 * desbloqueo (unlocks the download), compras (records the purchase) and logs (audit).
 */
public record PaymentEvent(String eventId,
                           String type,
                           Instant occurredAt,
                           Actor actor,
                           Entity entity,
                           Map<String, Object> data) {

    public static final String APPROVED = "PAYMENT_APPROVED";
    public static final String DECLINED = "PAYMENT_REJECTED";

    public record Actor(String sub, String email, String role) {
    }

    public record Entity(String type, String id) {
    }

    public static PaymentEvent of(String type, Jwt jwt, String email, Long requestId, Map<String, Object> data) {
        List<String> groups = jwt.getClaimAsStringList("cognito:groups");
        String role = groups == null || groups.isEmpty() ? null : groups.get(0);
        return new PaymentEvent(UUID.randomUUID().toString(), type, Instant.now(),
                new Actor(jwt.getSubject(), email, role),
                new Entity("request", String.valueOf(requestId)), data);
    }

    /** Builds the data map from key/value pairs, skipping null values. */
    public static Map<String, Object> data(Object... keyValues) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            if (keyValues[i + 1] != null) {
                map.put(String.valueOf(keyValues[i]), keyValues[i + 1]);
            }
        }
        return map;
    }
}
