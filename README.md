# ms-goldenoddjobs-payments

**Pasarela de pagos simulada** de Golden-Oddjobs. Valida la tarjeta, comprueba que la solicitud se pueda pagar y publica el resultado en el topic de Kafka `pagos`. Desde ahí, dos consumers con grupos distintos registran la compra y desbloquean la descarga.

> Documentación del sistema completo y diagrama del flujo de compra en [`ms-goldenoddjobs-bff/docs/05-flujos.md`](https://github.com/golden-oddjobs/ms-goldenoddjobs-bff/blob/main/docs/05-flujos.md#54-compra-flujo-principal-de-la-evaluación).

**Stack:** Java 21, Spring Boot 3.3, Spring Security, spring-kafka, RestClient, Spring Data JPA (Supabase) · **Corre en:** EC2 golden-kafka, puerto `8084`.

## C3: componentes

```mermaid
flowchart TB
    GW["API Gateway"] --> F

    subgraph PAY["ms-goldenoddjobs-payments · Spring Boot 3"]
        F["ApiSecretFilter<br/><i>[Filtro]</i>"]
        SEC["SecurityConfig<br/><i>[Config]</i><br/>JWT → ROLE_*"]
        C["PaymentController<br/><i>[REST]</i><br/>POST /api/pagos · GET /api/pagos/mis-compras"]
        S["PaymentService<br/><i>[Servicio]</i><br/>orquesta el pago"]
        CV["CardValidator<br/><i>[Dominio]</i><br/>Luhn, vencimiento MM/yy, CVV, tarjetas de prueba"]
        RCL["RequestsClient<br/><i>[Cliente REST]</i><br/>reenvía el token + x-api-secret"]
        PUB["PaymentEventPublisher<br/><i>[Productor Kafka]</i><br/>síncrono, acks=all, key=solicitudId"]
        PR["PurchaseRepository<br/><i>[JPA, solo lectura]</i>"]
        M["Purchase @Immutable · PaymentEvent<br/>DTOs: PaymentRequest (enmascara la tarjeta), PaymentResult, PurchaseView"]
    end

    F --> SEC --> C --> S
    S --> CV
    S --> RCL
    S --> PR
    S --> PUB
    RCL --> SOL["ms-solicitudes<br/>10.0.0.35:8081"]
    PR --> PG[("Supabase · compra")]
    PUB --> KF[("Kafka · pagos")]
```

## Cómo procesa un pago (`POST /api/pagos`)

1. **Valida la tarjeta.** Si el número, el vencimiento o el CVV son inválidos, responde `400` y no emite ningún evento.
2. **Consulta la solicitud** en ms-solicitudes con el token del usuario.
   - `404` si no existe o no es del usuario.
   - `409` si ya está `PAGADA` o ya tiene una compra.
   - `409` si no está `ENTREGADA`.
3. **Publica** `PAYMENT_APPROVED` o `PAYMENT_REJECTED` en `pagos` y **espera la confirmación** del broker, hasta 10 s. Si no llega, responde `503` y el pago no se da por hecho.
4. **Responde** `200` con `{pagoId, estado, monto, moneda, ultimos4, mensaje}`.

El servicio **no escribe** en `compra` ni cambia el estado de la solicitud. Eso lo hacen `c_compras` → `golden-purchases` y `c_desbloqueo` → `golden-unlock`, cada uno con su consumer group.

| Tarjeta de prueba | Resultado |
|---|---|
| `4242 4242 4242 4242` | APROBADO |
| `4000 0000 0000 0002` | RECHAZADO |
| Cualquier otra tarjeta válida | `400` "Usa una tarjeta de prueba..." |

Precio fijo: **50.000 CLP**. Solo se guardan los últimos 4 dígitos, y `PaymentRequest.toString()` enmascara el número para que nunca aparezca en logs.

## Configuración

| Variable | Uso |
|---|---|
| `SUPABASE_DB_URL` | Pooler en modo transacción: `...:6543/postgres?sslmode=require&prepareThreshold=0` |
| `SUPABASE_DB_USER` / `SUPABASE_DB_PASSWORD` | Credenciales |
| `REQUESTS_SERVICE_URL` | `http://10.0.0.35:8081` (IP privada de la EC2 apps) |
| `KAFKA_BOOTSTRAP_SERVERS` | `kafka:29092` (listener interno de Docker) |
| `COGNITO_USER_POOL_ID` / `COGNITO_APP_CLIENT_ID` / `API_SECRET` | Seguridad |

Corre desde el compose de [`golden-oddjobs-consumers/infra`](https://github.com/golden-oddjobs/golden-oddjobs-consumers), que lo construye desde `../../ms-goldenoddjobs-payments`.

## Probar y desplegar

```bash
mvn clean test     # 18 pruebas: tarjeta, reglas del servicio, seguridad
```

El workflow despliega con el runner self-hosted `kafka`: `docker compose up -d --build --force-recreate --no-deps ms-payments` y espera el log `Started PaymentsApplication`.
