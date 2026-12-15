package com.corebancario.cuentas.infrastructure.adapter.out.clientes;

import com.corebancario.cuentas.application.port.out.ClientesNoDisponibleException;
import com.corebancario.cuentas.application.port.out.ConsultaClientesPort;
import com.corebancario.cuentas.domain.model.EstadoCliente;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.util.Optional;
import java.util.UUID;

/**
 * Consulta el estado de un cliente en ms-clientes por HTTP ({@code GET /api/clientes/{clienteId}}).
 */
@Slf4j
@Component
class ClientesRestAdapter implements ConsultaClientesPort {

    private final RestClient restClient;

    ClientesRestAdapter(ClientesProperties propiedades) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(propiedades.timeoutConexion())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(propiedades.timeoutLectura());
        this.restClient = RestClient.builder()
                .baseUrl(propiedades.url())
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public Optional<EstadoCliente> consultarEstado(UUID clienteId) {
        try {
            return restClient.get()
                    .uri("/api/clientes/{clienteId}", clienteId)
                    .accept(MediaType.APPLICATION_JSON)
                    .exchange((request, response) -> {
                        HttpStatusCode status = response.getStatusCode();
                        if (status.isSameCodeAs(HttpStatus.NOT_FOUND)) {
                            return Optional.<EstadoCliente>empty();
                        }
                        if (!status.is2xxSuccessful()) {
                            throw noDisponible("ms-clientes respondió " + status + " al consultar el cliente " + clienteId, null);
                        }
                        return Optional.of(leerEstado(response.bodyTo(ClienteRespuesta.class), clienteId));
                    });
        } catch (RestClientException e) {
            // Sin conexión, tiempo agotado o cuerpo ilegible
            throw noDisponible("No se pudo consultar a ms-clientes el cliente " + clienteId, e);
        }
    }

    private static EstadoCliente leerEstado(ClienteRespuesta cliente, UUID clienteId) {
        if (cliente == null || cliente.estado() == null) {
            throw noDisponible("ms-clientes respondió sin el estado del cliente " + clienteId, null);
        }
        try {
            return EstadoCliente.valueOf(cliente.estado());
        } catch (IllegalArgumentException e) {
            throw noDisponible("ms-clientes respondió un estado desconocido (" + cliente.estado() + ") para el cliente "
                    + clienteId, e);
        }
    }

    private static ClientesNoDisponibleException noDisponible(String mensaje, Exception causa) {
        log.warn(mensaje, causa);
        return new ClientesNoDisponibleException(mensaje, causa);
    }
}
