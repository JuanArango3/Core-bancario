package com.corebancario.cuentas.infrastructure.adapter.out.persistence.cuenta;

import com.corebancario.cuentas.TestcontainersConfiguration;
import com.corebancario.cuentas.domain.model.Cuenta;
import com.corebancario.cuentas.domain.model.EstadoCuenta;
import com.corebancario.cuentas.domain.model.TipoCuenta;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Test de slice JPA contra Postgres real (Testcontainers): aplica las migraciones de Flyway
 * y Hibernate valida que la entidad coincide con el esquema.
 */
@DataJpaTest
@Import({TestcontainersConfiguration.class, CuentaPersistenceAdapter.class})
class CuentaPersistenceAdapterIT {

    @Autowired
    CuentaPersistenceAdapter adapter;

    @Test
    void creaYRecuperaUnaCuenta() {
        Cuenta cuenta = adapter.crear(
                Cuenta.abrir("CTA-0001", TipoCuenta.AHORROS, new BigDecimal("2000.50"), UUID.randomUUID()));

        assertThat(adapter.buscarPorNumeroCuenta("CTA-0001"))
                .get()
                .usingRecursiveComparison()
                .isEqualTo(cuenta);
    }

    @Test
    void crear_conUnNumeroExistente_fallaSinSobrescribir() {
        adapter.crear(Cuenta.abrir("CTA-0003", TipoCuenta.AHORROS, new BigDecimal("100.00"), UUID.randomUUID()));

        assertThatThrownBy(() -> adapter.crear(
                Cuenta.abrir("CTA-0003", TipoCuenta.CORRIENTE, BigDecimal.ZERO, UUID.randomUUID())))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void actualizaUnaCuentaExistente() {
        Cuenta cuenta = adapter.crear(
                Cuenta.abrir("CTA-0004", TipoCuenta.AHORROS, new BigDecimal("100.00"), UUID.randomUUID()));

        adapter.actualizar(cuenta.cambiarEstado(EstadoCuenta.INACTIVA));

        assertThat(adapter.buscarPorNumeroCuenta("CTA-0004")).get()
                .extracting(Cuenta::getEstado).isEqualTo(EstadoCuenta.INACTIVA);
    }

    @Test
    void existePorNumeroCuenta() {
        adapter.crear(Cuenta.abrir("CTA-0002", TipoCuenta.CORRIENTE, BigDecimal.ZERO, UUID.randomUUID()));

        assertThat(adapter.existePorNumeroCuenta("CTA-0002")).isTrue();
        assertThat(adapter.existePorNumeroCuenta("CTA-9999")).isFalse();
    }
}
