package com.corebancario.cuentas;

import com.corebancario.cuentas.application.port.in.movimiento.RegistrarMovimientoCommand;
import com.corebancario.cuentas.application.port.in.movimiento.RegistrarMovimientoUseCase;
import com.corebancario.cuentas.application.port.out.CuentaRepositoryPort;
import com.corebancario.cuentas.domain.exception.SaldoNoDisponibleException;
import com.corebancario.cuentas.domain.model.Cuenta;
import com.corebancario.cuentas.domain.model.TipoCuenta;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.math.BigDecimal;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Punta a punta: REST → caso de uso → JPA contra Postgres real. Las cuentas se crean directamente con el puerto de
 * persistencia porque abrirlas por la API exige consultar a ms-clientes, que no es lo que se prueba aquí.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class MovimientoApiIT {

    /** Menor que el pool de conexiones (Hikari: 10), para que todos los hilos puedan esperar el bloqueo a la vez. */
    private static final int HILOS = 8;

    @Autowired
    MockMvcTester mvc;

    @Autowired
    CuentaRepositoryPort cuentas;

    @Autowired
    RegistrarMovimientoUseCase registrarMovimiento;

    @Autowired
    JdbcClient jdbcClient;

    @Test
    void depositoYRetiro_registranLosMovimientosYActualizanElSaldoDeLaCuenta() {
        String numeroCuenta = cuentaConSaldo("100");

        MvcTestResult deposito = registrar(numeroCuenta, "600");
        assertThat(deposito)
                .hasStatus(HttpStatus.CREATED)
                .bodyJson()
                .hasPathSatisfying("$.saldoInicial", s -> s.assertThat().isEqualTo(100.00))
                .hasPathSatisfying("$.saldoDisponible", s -> s.assertThat().isEqualTo(700.00));

        assertThat(registrar(numeroCuenta, "-575"))
                .hasStatus(HttpStatus.CREATED)
                .bodyJson()
                .hasPathSatisfying("$.saldoInicial", s -> s.assertThat().isEqualTo(700.00))
                .hasPathSatisfying("$.saldoDisponible", s -> s.assertThat().isEqualTo(125.00))
                .hasPathSatisfying("$.tipo", t -> t.assertThat().isEqualTo("RETIRO"));

        assertThat(mvc.get().uri("/api/cuentas/{numeroCuenta}", numeroCuenta))
                .hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.saldo", s -> s.assertThat().isEqualTo(125.00))
                .hasPathSatisfying("$.saldoInicial", s -> s.assertThat().isEqualTo(100.00));
        assertThat(movimientosDe(numeroCuenta)).isEqualTo(2);

        URI location = URI.create(deposito.getResponse().getHeader(HttpHeaders.LOCATION));
        assertThat(mvc.get().uri(location))
                .hasStatusOk()
                .bodyJson()
                .hasPathSatisfying("$.movimiento", m -> m.assertThat().isEqualTo(600.00))
                .hasPathSatisfying("$.tipo", t -> t.assertThat().isEqualTo("DEPOSITO"));
    }

    @Test
    void retiroSinSaldo_devuelve422_yNoCambiaNiElSaldoNiLosMovimientos() {
        String numeroCuenta = cuentaConSaldo("100");

        assertThat(registrar(numeroCuenta, "-100.01"))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson().extractingPath("$.detail").isEqualTo("Saldo no disponible");

        assertThat(cuentas.buscarPorNumeroCuenta(numeroCuenta)).get()
                .extracting(Cuenta::getSaldo).isEqualTo(new BigDecimal("100.00"));
        assertThat(movimientosDe(numeroCuenta)).isZero();
    }

    @Test
    void movimientoEnCuentaInexistente_devuelve404() {
        assertThat(registrar(numeroCuentaAleatorio(), "10")).hasStatus(HttpStatus.NOT_FOUND);
    }

    /**
     * Con el bloqueo pesimista los movimientos simultáneos sobre una cuenta se aplican uno tras otro: ninguno falla
     * por concurrencia y ninguno trabaja con un saldo desactualizado. Sin el bloqueo, varios leerían el mismo saldo
     * y todos menos uno fallarían por el {@code @Version} (409).
     */
    @Test
    void depositosSimultaneos_seAplicanTodosUnoTrasOtro() throws Exception {
        String numeroCuenta = cuentaConSaldo("0");

        List<Optional<Throwable>> resultados = enParalelo(() ->
                registrarMovimiento.registrarMovimiento(new RegistrarMovimientoCommand(numeroCuenta, BigDecimal.TEN)));

        assertThat(resultados).allMatch(Optional::isEmpty);
        assertThat(cuentas.buscarPorNumeroCuenta(numeroCuenta)).get()
                .extracting(Cuenta::getSaldo).isEqualTo(new BigDecimal("80.00"));
        // Cada movimiento partió del saldo que dejó el anterior: 0, 10, 20 ... 70, sin repetidos
        assertThat(saldosInicialesDe(numeroCuenta)).containsExactlyElementsOf(
                IntStream.range(0, HILOS).mapToObj(i -> new BigDecimal(i * 10).setScale(2)).toList());
    }

    /**
     * Retiros simultáneos que suman más que el saldo: solo se aplican los que caben, el resto recibe
     * "Saldo no disponible" y la cuenta nunca queda en negativo.
     */
    @Test
    void retirosSimultaneos_nuncaDejanLaCuentaEnNegativo() throws Exception {
        String numeroCuenta = cuentaConSaldo("100");

        List<Optional<Throwable>> resultados = enParalelo(() ->
                registrarMovimiento.registrarMovimiento(new RegistrarMovimientoCommand(numeroCuenta, new BigDecimal("-30"))));

        assertThat(resultados).filteredOn(Optional::isEmpty).hasSize(3);
        assertThat(resultados).filteredOn(Optional::isPresent)
                .hasSize(HILOS - 3)
                .allSatisfy(error -> assertThat(error).get().isInstanceOf(SaldoNoDisponibleException.class));
        assertThat(cuentas.buscarPorNumeroCuenta(numeroCuenta)).get()
                .extracting(Cuenta::getSaldo).isEqualTo(new BigDecimal("10.00"));
        assertThat(movimientosDe(numeroCuenta)).isEqualTo(3);
    }

    /**
     * Ejecuta la tarea en {@link #HILOS} hilos que arrancan a la vez.
     *
     * @return por cada hilo, la excepción que lanzó o vacío si terminó bien
     */
    private static List<Optional<Throwable>> enParalelo(Runnable tarea) throws Exception {
        CountDownLatch salida = new CountDownLatch(1);
        Callable<Optional<Throwable>> hilo = () -> {
            salida.await();
            try {
                tarea.run();
                return Optional.empty();
            } catch (RuntimeException e) {
                return Optional.of(e);
            }
        };
        try (ExecutorService executor = Executors.newFixedThreadPool(HILOS)) {
            List<Future<Optional<Throwable>>> futuros = new ArrayList<>();
            for (int i = 0; i < HILOS; i++) {
                futuros.add(executor.submit(hilo));
            }
            salida.countDown();
            List<Optional<Throwable>> resultados = new ArrayList<>();
            for (Future<Optional<Throwable>> futuro : futuros) {
                resultados.add(futuro.get(30, TimeUnit.SECONDS));
            }
            return resultados;
        }
    }

    private String cuentaConSaldo(String saldo) {
        String numeroCuenta = numeroCuentaAleatorio();
        cuentas.crear(Cuenta.abrir(numeroCuenta, TipoCuenta.AHORROS, new BigDecimal(saldo), UUID.randomUUID()));
        return numeroCuenta;
    }

    private MvcTestResult registrar(String numeroCuenta, String monto) {
        return mvc.post().uri("/api/movimientos")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"numeroCuenta": "%s", "monto": %s}
                        """.formatted(numeroCuenta, monto))
                .exchange();
    }

    private long movimientosDe(String numeroCuenta) {
        return jdbcClient.sql("SELECT count(*) FROM movimiento WHERE numero_cuenta = :numeroCuenta")
                .param("numeroCuenta", numeroCuenta)
                .query(Long.class)
                .single();
    }

    private List<BigDecimal> saldosInicialesDe(String numeroCuenta) {
        return jdbcClient.sql("SELECT saldo_inicial FROM movimiento WHERE numero_cuenta = :numeroCuenta ORDER BY saldo_inicial")
                .param("numeroCuenta", numeroCuenta)
                .query(BigDecimal.class)
                .list();
    }

    private static String numeroCuentaAleatorio() {
        return UUID.randomUUID().toString().substring(0, 20);
    }
}
