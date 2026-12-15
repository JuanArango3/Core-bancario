package com.corebancario.cuentas.infrastructure.adapter.out.persistence.movimiento;

import com.corebancario.cuentas.TestcontainersConfiguration;
import com.corebancario.cuentas.domain.model.Movimiento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Slice JPA contra Postgres real: migraciones de Flyway, validación del esquema y mapeo de la entidad. */
@DataJpaTest
@Import({TestcontainersConfiguration.class, MovimientoPersistenceAdapter.class})
class MovimientoPersistenceAdapterIT {

    private static final Instant FECHA = Instant.parse("2026-01-15T15:30:00Z");
    private static final UUID CLIENTE_ID = UUID.randomUUID();

    @Autowired
    MovimientoPersistenceAdapter adapter;

    @Autowired
    TestEntityManager entityManager;

    @Autowired
    JdbcClient jdbcClient;

    @BeforeEach
    void crearCuenta() {
        crearCuenta("CTA-0001", CLIENTE_ID);
    }

    private void crearCuenta(String numeroCuenta, UUID clienteId) {
        jdbcClient.sql("""
                        INSERT INTO cuenta (numero_cuenta, tipo, saldo, saldo_inicial, estado, cliente_id, version)
                        VALUES (:numeroCuenta, 'AHORROS', 100.00, 100.00, 'ACTIVA', :clienteId, 0)""")
                .param("numeroCuenta", numeroCuenta)
                .param("clienteId", clienteId)
                .update();
    }

    @Test
    void guardaYRecuperaUnMovimientoPorSuId() {
        Movimiento movimiento = Movimiento.reconstruir(UUID.randomUUID(), "CTA-0001", FECHA,
                new BigDecimal("-25.50"), new BigDecimal("100.00"), new BigDecimal("74.50"));

        adapter.guardar(movimiento);
        // Se escribe en la BD y se vacía el contexto de persistencia
        entityManager.flush();
        entityManager.clear();

        assertThat(adapter.consultarMovimientoPorId(movimiento.getId()))
                .get()
                .usingRecursiveComparison()
                .withComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                .isEqualTo(movimiento);
    }

    @Test
    void consultarPorId_inexistente_devuelveVacio() {
        assertThat(adapter.consultarMovimientoPorId(UUID.randomUUID())).isEmpty();
    }

    /** {@code desde} se incluye y {@code hasta} no; los más recientes van primero. */
    @Test
    void buscarPorClienteEntre_devuelveLosDelRangoDelMasRecienteAlMasAntiguo() {
        Instant hasta = FECHA.plusSeconds(3600);
        guardarMovimiento("CTA-0001", FECHA.minusMillis(1));
        Movimiento primero = guardarMovimiento("CTA-0001", FECHA);
        Movimiento ultimo = guardarMovimiento("CTA-0001", hasta.minusMillis(1));
        guardarMovimiento("CTA-0001", hasta);

        assertThat(adapter.buscarPorClienteEntre(CLIENTE_ID, FECHA, hasta))
                .extracting(Movimiento::getId)
                .containsExactly(ultimo.getId(), primero.getId());
    }

    @Test
    void buscarPorClienteEntre_incluyeTodasLasCuentasDelClienteYNingunaAjena() {
        crearCuenta("CTA-0002", CLIENTE_ID);
        crearCuenta("CTA-0003", UUID.randomUUID());
        guardarMovimiento("CTA-0001", FECHA);
        guardarMovimiento("CTA-0002", FECHA);
        guardarMovimiento("CTA-0003", FECHA);

        assertThat(adapter.buscarPorClienteEntre(CLIENTE_ID, FECHA, FECHA.plusSeconds(1)))
                .extracting(Movimiento::getNumeroCuenta)
                .containsExactlyInAnyOrder("CTA-0001", "CTA-0002");
    }

    private Movimiento guardarMovimiento(String numeroCuenta, Instant fecha) {
        return adapter.guardar(Movimiento.reconstruir(UUID.randomUUID(), numeroCuenta, fecha,
                BigDecimal.TEN, new BigDecimal("100.00"), new BigDecimal("110.00")));
    }
}
