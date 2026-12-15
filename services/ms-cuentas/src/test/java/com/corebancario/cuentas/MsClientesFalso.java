package com.corebancario.cuentas;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * ms-clientes falso para tests: un servidor HTTP real (del JDK) que responde {@code GET /api/clientes/{clienteId}}
 * con lo que cada test configure. Por defecto responde 404, como ms-clientes con un cliente que no existe.
 */
public class MsClientesFalso implements AutoCloseable {

    private final HttpServer servidor;
    private final Map<UUID, Respuesta> respuestas = new ConcurrentHashMap<>();

    public MsClientesFalso() {
        try {
            servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        servidor.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        servidor.createContext("/api/clientes/", this::responder);
        servidor.start();
    }

    public String url() {
        return "http://localhost:" + servidor.getAddress().getPort();
    }

    public void conCliente(UUID clienteId, String estado) {
        respuestas.put(clienteId, new Respuesta(200, """
                {"clienteId": "%s", "identificacion": "ID-0001", "nombre": "Nombre Prueba", "genero": "FEMENINO",
                 "fechaNacimiento": "1990-05-20", "direccion": "Calle Ejemplo 123", "telefono": "555-0100",
                 "estado": "%s"}
                """.formatted(clienteId, estado), Duration.ZERO));
    }

    public void conError(UUID clienteId, int status) {
        respuestas.put(clienteId, new Respuesta(status, """
                {"title": "Error", "status": %d}
                """.formatted(status), Duration.ZERO));
    }

    public void conDemora(UUID clienteId, Duration demora) {
        respuestas.put(clienteId, new Respuesta(200, "{}", demora));
    }

    public void conRespuesta(UUID clienteId, String cuerpo) {
        respuestas.put(clienteId, new Respuesta(200, cuerpo, Duration.ZERO));
    }

    private void responder(HttpExchange intercambio) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        UUID clienteId = UUID.fromString(ruta.substring(ruta.lastIndexOf('/') + 1));
        Respuesta respuesta = respuestas.getOrDefault(clienteId,
                new Respuesta(404, "{\"title\": \"Recurso no encontrado\", \"status\": 404}", Duration.ZERO));
        try {
            Thread.sleep(respuesta.demora());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        byte[] cuerpo = respuesta.cuerpo().getBytes(UTF_8);
        intercambio.getResponseHeaders().add("Content-Type", "application/json");
        intercambio.sendResponseHeaders(respuesta.status(), cuerpo.length);
        try (OutputStream salida = intercambio.getResponseBody()) {
            salida.write(cuerpo);
        } catch (IOException e) {
            // El cliente ya cerró la conexión (p. ej. por timeout)
        }
    }

    @Override
    public void close() {
        servidor.stop(0);
    }

    private record Respuesta(int status, String cuerpo, Duration demora) {
    }
}
