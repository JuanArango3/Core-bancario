package com.corebancario.cuentas.infrastructure.adapter.out.persistence.cuenta;

import com.corebancario.cuentas.TestcontainersConfiguration;
import com.corebancario.cuentas.domain.exception.CuentaNoEncontradaException;
import com.corebancario.cuentas.domain.model.Cuenta;
import com.corebancario.cuentas.domain.model.EstadoCuenta;
import com.corebancario.cuentas.domain.model.TipoCuenta;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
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

    /** SQLSTATE de Postgres cuando {@code NOWAIT} encuentra la fila bloqueada por otra transacción. */
    private static final String LOCK_NOT_AVAILABLE = "55P03";

    @Autowired
    CuentaPersistenceAdapter adapter;

    @Autowired
    DataSource dataSource;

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

    @Test
    void buscarPorClienteId_devuelveSoloLasCuentasDelCliente() {
        UUID clienteId = UUID.randomUUID();
        adapter.crear(Cuenta.abrir("CTA-0005", TipoCuenta.AHORROS, BigDecimal.ZERO, clienteId));
        adapter.crear(Cuenta.abrir("CTA-0006", TipoCuenta.CORRIENTE, BigDecimal.ZERO, clienteId));
        adapter.crear(Cuenta.abrir("CTA-0007", TipoCuenta.AHORROS, BigDecimal.ZERO, UUID.randomUUID()));

        assertThat(adapter.buscarPorClienteId(clienteId))
                .extracting(Cuenta::getNumeroCuenta)
                .containsExactlyInAnyOrder("CTA-0005", "CTA-0006");
        assertThat(adapter.buscarPorClienteId(UUID.randomUUID())).isEmpty();
    }

    @Test
    void buscarParaActualizar_devuelveLaCuenta() throws SQLException {
        insertarCuentaConfirmada("CTA-0010");

        assertThat(adapter.buscarPorNumeroCuentaParaActualizar("CTA-0010"))
                .extracting(Cuenta::getNumeroCuenta, Cuenta::getSaldo)
                .containsExactly("CTA-0010", new BigDecimal("100.00"));
    }

    @Test
    void buscarParaActualizar_fallaSiNoExiste() {
        assertThatThrownBy(() -> adapter.buscarPorNumeroCuentaParaActualizar("CTA-9999"))
                .isInstanceOf(CuentaNoEncontradaException.class)
                .hasMessage("No existe una cuenta con número CTA-9999");
    }

    /**
     * La transacción del test lee la cuenta con bloqueo; otra conexión intenta bloquear la misma fila con
     * {@code NOWAIT} y Postgres lo rechaza en el acto. Prueba que se emite {@code SELECT ... FOR UPDATE}, sin
     * depender de hilos ni de tiempos.
     */
    @Test
    void buscarParaActualizar_bloqueaLaFilaHastaQueTermineLaTransaccion() throws SQLException {
        insertarCuentaConfirmada("CTA-0011");

        adapter.buscarPorNumeroCuentaParaActualizar("CTA-0011");

        assertThat(filaBloqueadaPorOtraTransaccion("CTA-0011")).isTrue();
    }

    /** Contraprueba: la consulta normal no bloquea, así que el test anterior no pasa por casualidad. */
    @Test
    void buscarPorNumeroCuenta_noBloqueaLaFila() throws SQLException {
        insertarCuentaConfirmada("CTA-0012");

        adapter.buscarPorNumeroCuenta("CTA-0012");

        assertThat(filaBloqueadaPorOtraTransaccion("CTA-0012")).isFalse();
    }

    /**
     * Inserta la cuenta por otra conexión, en modo autocommit: la transacción del test se revierte al terminar, y una
     * fila sin confirmar no sería visible para la conexión que comprueba el bloqueo.
     */
    private void insertarCuentaConfirmada(String numeroCuenta) throws SQLException {
        try (Connection otra = dataSource.getConnection();
             PreparedStatement insert = otra.prepareStatement("""
                     INSERT INTO cuenta (numero_cuenta, tipo, saldo, saldo_inicial, estado, cliente_id, version)
                     VALUES (?, 'AHORROS', 100.00, 100.00, 'ACTIVA', ?, 0)""")) {
            otra.setAutoCommit(true);
            insert.setString(1, numeroCuenta);
            insert.setObject(2, UUID.randomUUID());
            insert.executeUpdate();
        }
    }

    /** Intenta bloquear la fila desde otra conexión, sin esperar. */
    private boolean filaBloqueadaPorOtraTransaccion(String numeroCuenta) throws SQLException {
        try (Connection otra = dataSource.getConnection();
             PreparedStatement select = otra.prepareStatement(
                     "SELECT 1 FROM cuenta WHERE numero_cuenta = ? FOR UPDATE NOWAIT")) {
            otra.setAutoCommit(true);
            select.setString(1, numeroCuenta);
            select.executeQuery().close();
            return false;
        } catch (SQLException e) {
            if (LOCK_NOT_AVAILABLE.equals(e.getSQLState())) {
                return true;
            }
            throw e;
        }
    }
}
