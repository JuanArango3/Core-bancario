package com.corebancario.cuentas;

import com.corebancario.cuentas.application.port.out.ClienteReferenciaRepositoryPort;
import com.corebancario.cuentas.application.port.out.CuentaRepositoryPort;
import com.corebancario.cuentas.application.port.out.MovimientoRepositoryPort;
import com.corebancario.cuentas.domain.model.ClienteReferencia;
import com.corebancario.cuentas.domain.model.Cuenta;
import com.corebancario.cuentas.domain.model.EstadoCliente;
import com.corebancario.cuentas.domain.model.Movimiento;
import com.corebancario.cuentas.domain.model.TipoCuenta;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Punta a punta: REST → caso de uso → JPA contra Postgres real. El cliente se guarda directamente en la réplica local
 * (que los eventos la alimentan ya lo prueba {@link ReplicaClienteIT}).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ReporteApiIT {

    private static final LocalDate DESDE = LocalDate.of(2026, 1, 10);
    private static final LocalDate HASTA = LocalDate.of(2026, 2, 10);

    @Autowired
    MockMvcTester mvc;

    @Autowired
    ClienteReferenciaRepositoryPort clientes;

    @Autowired
    CuentaRepositoryPort cuentas;

    @Autowired
    MovimientoRepositoryPort movimientos;

    /** El de la aplicación: los límites de cada día dependen de su zona horaria. */
    @Autowired
    Clock reloj;

    @Test
    void movimientoRegistradoPorLaApi_apareceEnElReporteConElSaldoActualizado() {
        UUID clienteId = cliente();
        String numeroCuenta = cuenta(clienteId, "2000");
        assertThat(mvc.post().uri("/api/movimientos")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"numeroCuenta": "%s", "monto": -575}
                        """.formatted(numeroCuenta)))
                .hasStatus(HttpStatus.CREATED);

        // Un día de margen a cada lado, por si el test se ejecuta justo a medianoche
        LocalDate hoy = LocalDate.now(reloj);
        assertThat(reporte(clienteId, hoy.minusDays(1), hoy.plusDays(1)))
                .hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.nombreCliente", n -> n.assertThat().isEqualTo("Nombre Prueba"))
                .hasPathSatisfying("$.desde", d -> d.assertThat().isEqualTo(hoy.minusDays(1).toString()))
                .hasPathSatisfying("$.hasta", h -> h.assertThat().isEqualTo(hoy.plusDays(1).toString()))
                .hasPathSatisfying("$.cuentas.length()", c -> c.assertThat().isEqualTo(1))
                .hasPathSatisfying("$.cuentas[0].saldoInicial", s -> s.assertThat().isEqualTo(2000.00))
                .hasPathSatisfying("$.cuentas[0].saldo", s -> s.assertThat().isEqualTo(1425.00))
                .hasPathSatisfying("$.cuentas[0].movimientos.length()", m -> m.assertThat().isEqualTo(1))
                .hasPathSatisfying("$.cuentas[0].movimientos[0].tipo", t -> t.assertThat().isEqualTo("RETIRO"))
                .hasPathSatisfying("$.cuentas[0].movimientos[0].monto", m -> m.assertThat().isEqualTo(-575.00));
    }

    @Test
    void incluyeCompletosElPrimerYElUltimoDiaDelRango() {
        UUID clienteId = cliente();
        String numeroCuenta = cuenta(clienteId, "100");
        Instant inicio = DESDE.atStartOfDay(reloj.getZone()).toInstant();
        Instant fin = HASTA.plusDays(1).atStartOfDay(reloj.getZone()).toInstant();
        movimiento(numeroCuenta, inicio.minusSeconds(1));
        UUID primero = movimiento(numeroCuenta, inicio);
        UUID ultimo = movimiento(numeroCuenta, fin.minusSeconds(1));
        movimiento(numeroCuenta, fin);

        assertThat(reporte(clienteId, DESDE, HASTA))
                .hasStatusOk()
                .bodyJson().extractingPath("$.cuentas[0].movimientos[*].movimientoId")
                .isEqualTo(List.of(ultimo.toString(), primero.toString()));
    }

    @Test
    void soloIncluyeLasCuentasDelCliente() {
        UUID clienteId = cliente();
        String conMovimientos = cuenta(clienteId, "100");
        String sinMovimientos = cuenta(clienteId, "0");
        movimiento(conMovimientos, DESDE.atStartOfDay(reloj.getZone()).toInstant());
        String ajena = cuenta(cliente(), "100");
        movimiento(ajena, DESDE.atStartOfDay(reloj.getZone()).toInstant());

        assertThat(reporte(clienteId, DESDE, HASTA))
                .hasStatusOk()
                .bodyJson().extractingPath("$.cuentas[*].numeroCuenta").asArray()
                .containsExactlyInAnyOrder(conMovimientos, sinMovimientos);
    }

    @Test
    void clienteInexistente_devuelve404() {
        UUID clienteId = UUID.randomUUID();

        assertThat(reporte(clienteId, DESDE, HASTA))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().extractingPath("$.detail").isEqualTo("Cliente no encontrado: " + clienteId);
    }

    private MvcTestResult reporte(UUID clienteId, LocalDate desde, LocalDate hasta) {
        return mvc.get().uri("/api/reportes?clienteId={id}&fecha={desde},{hasta}", clienteId, desde, hasta).exchange();
    }

    private UUID cliente() {
        UUID clienteId = UUID.randomUUID();
        clientes.guardar(ClienteReferencia.registrar(clienteId, "Nombre Prueba", EstadoCliente.ACTIVO));
        return clienteId;
    }

    private String cuenta(UUID clienteId, String saldo) {
        String numeroCuenta = UUID.randomUUID().toString().substring(0, 20);
        cuentas.crear(Cuenta.abrir(numeroCuenta, TipoCuenta.AHORROS, new BigDecimal(saldo), clienteId));
        return numeroCuenta;
    }

    /** Se guarda con el puerto, no por la API, para poder elegir la fecha. */
    private UUID movimiento(String numeroCuenta, Instant fecha) {
        return movimientos.guardar(Movimiento.reconstruir(UUID.randomUUID(), numeroCuenta, fecha, BigDecimal.TEN,
                new BigDecimal("100.00"), new BigDecimal("110.00"))).getId();
    }
}
