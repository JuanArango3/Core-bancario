package com.corebancario.cuentas.domain.model;

import com.corebancario.cuentas.domain.exception.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClienteReferenciaTest {

    private static final UUID CLIENTE_ID = UUID.randomUUID();

    @Test
    void registrar_conservaLosDatos() {
        ClienteReferencia cliente = ClienteReferencia.registrar(CLIENTE_ID, "Nombre Prueba", EstadoCliente.ACTIVO);

        assertThat(cliente.getClienteId()).isEqualTo(CLIENTE_ID);
        assertThat(cliente.getNombre()).isEqualTo("Nombre Prueba");
        assertThat(cliente.getEstado()).isEqualTo(EstadoCliente.ACTIVO);
    }

    @Test
    void registrar_requiereClienteId() {
        assertThatThrownBy(() -> ClienteReferencia.registrar(null, "Nombre Prueba", EstadoCliente.ACTIVO))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void registrar_requiereNombre(String nombre) {
        assertThatThrownBy(() -> ClienteReferencia.registrar(CLIENTE_ID, nombre, EstadoCliente.ACTIVO))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void registrar_requiereEstado() {
        assertThatThrownBy(() -> ClienteReferencia.registrar(CLIENTE_ID, "Nombre Prueba", null))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void cambiarNombre_conservaIdYEstado() {
        ClienteReferencia cliente = ClienteReferencia.reconstruir(CLIENTE_ID, "Nombre Prueba", EstadoCliente.INACTIVO)
                .cambiarNombre("Nombre Nuevo");

        assertThat(cliente.getClienteId()).isEqualTo(CLIENTE_ID);
        assertThat(cliente.getNombre()).isEqualTo("Nombre Nuevo");
        assertThat(cliente.getEstado()).isEqualTo(EstadoCliente.INACTIVO);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void cambiarNombre_requiereNombre(String nombre) {
        ClienteReferencia cliente = ClienteReferencia.reconstruir(CLIENTE_ID, "Nombre Prueba", EstadoCliente.ACTIVO);

        assertThatThrownBy(() -> cliente.cambiarNombre(nombre)).isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void cambiarNombre_deUnClienteEliminado_falla() {
        ClienteReferencia eliminado = ClienteReferencia.reconstruir(CLIENTE_ID, "Nombre Prueba", EstadoCliente.ELIMINADO);

        assertThatThrownBy(() -> eliminado.cambiarNombre("Nombre Nuevo")).isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void cambiarEstado_conservaIdYNombre() {
        ClienteReferencia cliente = ClienteReferencia.reconstruir(CLIENTE_ID, "Nombre Prueba", EstadoCliente.ACTIVO)
                .cambiarEstado(EstadoCliente.INACTIVO);

        assertThat(cliente.getClienteId()).isEqualTo(CLIENTE_ID);
        assertThat(cliente.getNombre()).isEqualTo("Nombre Prueba");
        assertThat(cliente.getEstado()).isEqualTo(EstadoCliente.INACTIVO);
    }

    @Test
    void cambiarEstado_requiereEstado() {
        ClienteReferencia cliente = ClienteReferencia.reconstruir(CLIENTE_ID, "Nombre Prueba", EstadoCliente.ACTIVO);

        assertThatThrownBy(() -> cliente.cambiarEstado(null)).isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void cambiarEstado_deUnClienteEliminado_falla() {
        ClienteReferencia eliminado = ClienteReferencia.reconstruir(CLIENTE_ID, "Nombre Prueba", EstadoCliente.ELIMINADO);

        assertThatThrownBy(() -> eliminado.cambiarEstado(EstadoCliente.ACTIVO)).isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void eliminar_pasaAEliminadoConservandoElNombre() {
        ClienteReferencia eliminado = ClienteReferencia.registrar(CLIENTE_ID, "Nombre Prueba", EstadoCliente.INACTIVO)
                .eliminar();

        assertThat(eliminado.getEstado()).isEqualTo(EstadoCliente.ELIMINADO);
        assertThat(eliminado.getNombre()).isEqualTo("Nombre Prueba");
    }

    @Test
    void eliminar_esIdempotente() {
        ClienteReferencia eliminado = ClienteReferencia.reconstruir(CLIENTE_ID, "Nombre Prueba", EstadoCliente.ELIMINADO);

        assertThat(eliminado.eliminar()).isSameAs(eliminado);
    }
}
