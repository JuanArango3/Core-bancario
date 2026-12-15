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

    @Autowired
    MovimientoPersistenceAdapter adapter;

    @Autowired
    TestEntityManager entityManager;

    @Autowired
    JdbcClient jdbcClient;

    @BeforeEach
    void crearCuenta() {
        jdbcClient.sql("""
                        INSERT INTO cuenta (numero_cuenta, tipo, saldo, saldo_inicial, estado, cliente_id, version)
                        VALUES ('CTA-0001', 'AHORROS', 100.00, 100.00, 'ACTIVA', :clienteId, 0)""")
                .param("clienteId", UUID.randomUUID())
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

        assertThat(adapter.consultarUltimoMovimientoPorId(movimiento.getId()))
                .get()
                .usingRecursiveComparison()
                .withComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                .isEqualTo(movimiento);
    }

    @Test
    void consultarPorId_inexistente_devuelveVacio() {
        assertThat(adapter.consultarUltimoMovimientoPorId(UUID.randomUUID())).isEmpty();
    }
}
