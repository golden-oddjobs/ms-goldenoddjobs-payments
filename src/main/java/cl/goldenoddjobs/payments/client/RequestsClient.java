package cl.goldenoddjobs.payments.client;

import cl.goldenoddjobs.payments.config.ApiSecretFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

/**
 * Calls ms-solicitudes by private IP. It forwards the user's own token (so ms-solicitudes checks
 * the owner itself) and adds the API key, exactly like API Gateway does.
 */
@Component
public class RequestsClient {

    private final RestClient rest;

    public RequestsClient(RestClient.Builder builder,
                          @Value("${requests.base-url}") String baseUrl,
                          @Value("${gateway.api-secret}") String apiSecret) {
        SimpleClientHttpRequestFactory timeouts = new SimpleClientHttpRequestFactory();
        timeouts.setConnectTimeout(2000);
        timeouts.setReadTimeout(5000);
        this.rest = builder
                .baseUrl(baseUrl)
                .defaultHeader(ApiSecretFilter.HEADER, apiSecret)
                .requestFactory(timeouts)
                .build();
    }

    public RequestSummary findForRequester(Long requestId, String userToken) {
        try {
            RequestSummary request = rest.get()
                    .uri("/api/solicitudes/{id}", requestId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                    .retrieve()
                    .body(RequestSummary.class);
            if (request == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud " + requestId + " no encontrada");
            }
            return request;
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud " + requestId + " no encontrada");
        } catch (HttpClientErrorException e) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes pagar esta solicitud");
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "El servicio de solicitudes no responde, intenta de nuevo");
        }
    }
}
