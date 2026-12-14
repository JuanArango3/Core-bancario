package com.corebancario.clientes.domain.model;

import com.corebancario.clientes.domain.exception.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.*;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClienteTest {

    private static final LocalDate HOY = LocalDate.of(2026, 6, 15);
    private static final Clock RELOJ = relojEn(HOY);
    private static final LocalDate FECHA_NACIMIENTO = LocalDate.of(1990, 5, 20);
    private static final String CONTRASENA = "1234";
    /** Codificador falso y determinista: permite comprobar que se guarda el resultado de codificar. */
    private static final CodificadorContrasena CODIFICADOR = plana -> "hash-" + plana;

    @Test
    void clienteEsUnaPersona() {
        assertThat(crearCliente("ID-0001")).isInstanceOf(Persona.class);
    }

    @Test
    void crear_generaClienteIdYQuedaActivo() {
        Cliente cliente = crearCliente("ID-0001");

        assertThat(cliente.getClienteId()).isNotNull();
        assertThat(cliente.getEstado()).isEqualTo(EstadoCliente.ACTIVO);
        assertThat(cliente.getGenero()).isEqualTo(GeneroPersona.FEMENINO);
        assertThat(cliente.getFechaNacimiento()).isEqualTo(FECHA_NACIMIENTO);
    }

    @Test
    void crear_eliminaEspaciosSobrantes() {
        DatosPersonales datosPersonales = new DatosPersonales(
                "  ID-0001 ",
                " Nombre Prueba ",
                GeneroPersona.FEMENINO,
                FECHA_NACIMIENTO,
                " Calle Ejemplo 123 ",
                " 555-0100 "
        );
        Cliente cliente = Cliente.crear(datosPersonales, CONTRASENA, CODIFICADOR, RELOJ);

        assertThat(cliente.getIdentificacion()).isEqualTo("ID-0001");
        assertThat(cliente.getNombre()).isEqualTo("Nombre Prueba");
        assertThat(cliente.getDireccion()).isEqualTo("Calle Ejemplo 123");
        assertThat(cliente.getTelefono()).isEqualTo("555-0100");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void crear_rechazaIdentificacionVacia(String identificacion) {
        assertThatThrownBy(() -> crearCliente(identificacion))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("identificacion");
    }

    @Test
    void crear_requiereGenero() {
        DatosPersonales datosPersonales = new DatosPersonales(
                "ID-0001",
                "Nombre Prueba",
                null,
                FECHA_NACIMIENTO,
                "Calle Ejemplo 123",
                "555-0100"
        );
        assertThatThrownBy(() -> Cliente.crear(datosPersonales, CONTRASENA, CODIFICADOR, RELOJ))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("genero");
    }

    @Test
    void crear_rechazaFechaDeNacimientoFutura() {
        assertThatThrownBy(() -> crearNacidoEl(HOY.plusDays(1), RELOJ))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("futura");
    }

    @Test
    void crear_aceptaAQuienCumple18Hoy() {
        Cliente cliente = crearNacidoEl(HOY.minusYears(18), RELOJ);

        assertThat(cliente.edadEn(HOY)).isEqualTo(18);
    }

    @Test
    void crear_rechazaAQuienLeFaltaUnDiaParaCumplir18() {
        assertThatThrownBy(() -> crearNacidoEl(HOY.minusYears(18).plusDays(1), RELOJ))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("mayor de edad");
    }

    /** Nacido un 29 de febrero: en un año no bisiesto cumple años el 1 de marzo, no el 28 de febrero. */
    @Test
    void crear_nacidoEl29DeFebrero_cumple18El1DeMarzo() {
        LocalDate nacimiento = LocalDate.of(2008, 2, 29);

        assertThatThrownBy(() -> crearNacidoEl(nacimiento, relojEn(LocalDate.of(2026, 2, 28))))
                .isInstanceOf(ReglaNegocioException.class);
        assertThat(crearNacidoEl(nacimiento, relojEn(LocalDate.of(2026, 3, 1))).edadEn(LocalDate.of(2026, 3, 1)))
                .isEqualTo(18);
    }

    /** Cliente nacido a las 03:00 UTC del 15 de junio hoy es 14 de junio: aún no cumple 18. */
    @Test
    void crear_calculaHoyEnLaZonaHorariaDelReloj() {
        Instant instante = Instant.parse("2026-06-15T03:00:00Z");
        LocalDate nacimiento = LocalDate.of(2008, 6, 15);

        assertThat(crearNacidoEl(nacimiento, Clock.fixed(instante, ZoneOffset.UTC))).isNotNull();
        assertThatThrownBy(() -> crearNacidoEl(nacimiento, Clock.fixed(instante, ZoneId.of("America/Bogota"))))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("mayor de edad");
    }

    @Test
    void crear_guardaLaContrasenaCodificada() {
        Cliente cliente = crearCliente("ID-0001");

        assertThat(cliente.getContrasena()).isEqualTo("hash-1234");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "    ")
    void crear_requiereContrasena(String contrasena) {
        assertThatThrownBy(() -> Cliente.crear(datosPersonales("ID-0001"), contrasena, CODIFICADOR, RELOJ))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("contrasena");
    }

    @ParameterizedTest
    @ValueSource(strings = {"123", "12345", "12a4", "abcd", " 1234", "1234 ", "12-4", "١٢٣٤"})
    void crear_rechazaContrasenaQueNoSeanExactamente4Digitos(String contrasena) {
        assertThatThrownBy(() -> Cliente.crear(datosPersonales("ID-0001"), contrasena, CODIFICADOR, RELOJ))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("4 dígitos");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0000", "9999", "0123"})
    void crear_aceptaContrasenaDe4Digitos(String contrasena) {
        assertThat(Cliente.crear(datosPersonales("ID-0001"), contrasena, CODIFICADOR, RELOJ).getContrasena())
                .isEqualTo("hash-" + contrasena);
    }

    @Test
    void actualizarCliente_rechazaContrasenaInvalida() {
        Cliente cliente = crearCliente("ID-0001");

        assertThatThrownBy(() -> cliente.actualizarCliente(datosPersonales("ID-0001"), "12345", CODIFICADOR, RELOJ))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("4 dígitos");
    }

    @Test
    void cambiarEstadoYEliminar_conservanLaContrasena() {
        Cliente cliente = crearCliente("ID-0001");

        assertThat(cliente.cambiarEstado(EstadoCliente.INACTIVO, RELOJ).getContrasena()).isEqualTo("hash-1234");
        assertThat(cliente.eliminar(RELOJ).getContrasena()).isEqualTo("hash-1234");
    }

    @Test
    void actualizarCliente_actualizaDatosPersonales() {
        Cliente cliente = crearCliente("ID-0001");
        DatosPersonales nuevosDatos = new DatosPersonales(
                "ID-0001",
                "Nombre Actualizado",
                GeneroPersona.MASCULINO,
                FECHA_NACIMIENTO.minusYears(1),
                "Calle Actualizada 456",
                "555-0200"
        );

        Cliente clienteActualizado = cliente.actualizarCliente(nuevosDatos, "5678", CODIFICADOR, RELOJ);

        assertThat(clienteActualizado.getIdentificacion()).isEqualTo("ID-0001");
        assertThat(clienteActualizado.getNombre()).isEqualTo("Nombre Actualizado");
        assertThat(clienteActualizado.getGenero()).isEqualTo(GeneroPersona.MASCULINO);
        assertThat(clienteActualizado.getFechaNacimiento()).isEqualTo(FECHA_NACIMIENTO.minusYears(1));
        assertThat(clienteActualizado.getDireccion()).isEqualTo("Calle Actualizada 456");
        assertThat(clienteActualizado.getTelefono()).isEqualTo("555-0200");
        assertThat(clienteActualizado.getContrasena()).isEqualTo("hash-5678");
    }

    @Test
    void actualizarCliente_noActualizaSiNoEstaActivo() {
        Cliente cliente = Cliente.reconstruir(UUID.randomUUID(), "ID-0001", "Nombre Prueba",
                GeneroPersona.FEMENINO, FECHA_NACIMIENTO, "Calle Ejemplo 123", "555-0100", "hash-1234",
                EstadoCliente.INACTIVO, null);

        assertThatThrownBy(() -> cliente.actualizarCliente(new DatosPersonales(
                "ID-0001",
                "Nombre Actualizado",
                GeneroPersona.MASCULINO,
                FECHA_NACIMIENTO.minusYears(1),
                "Calle Actualizada 456",
                "555-0200"
        ), CONTRASENA, CODIFICADOR, RELOJ)).isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("No se pueden actualizar los datos de un cliente que no está activo");
    }

    @Test
    void actualizarCliente_noActualizaSiIdentificacionNoCoincide() {
        Cliente cliente = crearCliente("ID-0001");

        assertThatThrownBy(() -> cliente.actualizarCliente(new DatosPersonales(
                "ID-0002",
                "Nombre Actualizado",
                GeneroPersona.MASCULINO,
                FECHA_NACIMIENTO.minusYears(1),
                "Calle Actualizada 456",
                "555-0200"
        ), CONTRASENA, CODIFICADOR, RELOJ)).isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("La identificación del cliente no coincide");
    }

    @Test
    void cambiarEstado_cambiaEstado() {
        Cliente cliente = crearCliente("ID-0001");

        Cliente clienteInactivo = cliente.cambiarEstado(EstadoCliente.INACTIVO, RELOJ);

        assertThat(clienteInactivo.getEstado()).isEqualTo(EstadoCliente.INACTIVO);
    }

    @Test
    void eliminar_cambiaEstadoAEliminadoYRegistraFecha() {
        Cliente cliente = crearCliente("ID-0001");

        Cliente clienteEliminado = cliente.eliminar(RELOJ);

        assertThat(clienteEliminado.getEstado()).isEqualTo(EstadoCliente.ELIMINADO);
        assertThat(clienteEliminado.getEliminadoEn()).isEqualTo(Instant.now(RELOJ));
    }

    @Test
    void eliminar_permiteIdempotencia() {
        Cliente cliente = crearCliente("ID-0001").eliminar(RELOJ);

        Cliente clienteEliminado = cliente.eliminar(RELOJ);

        assertThat(clienteEliminado.getEstado()).isEqualTo(EstadoCliente.ELIMINADO);
        assertThat(clienteEliminado.getEliminadoEn()).isEqualTo(Instant.now(RELOJ));
    }

    private static Cliente crearCliente(String identificacion) {
        return Cliente.crear(datosPersonales(identificacion), CONTRASENA, CODIFICADOR, RELOJ);
    }

    private static DatosPersonales datosPersonales(String identificacion) {
        return new DatosPersonales(
                identificacion,
                "Nombre Prueba",
                GeneroPersona.FEMENINO,
                FECHA_NACIMIENTO,
                "Calle Ejemplo 123",
                "555-0100"
        );
    }

    private static Cliente crearNacidoEl(LocalDate fechaNacimiento, Clock reloj) {
        DatosPersonales datosPersonales = new DatosPersonales(
                "ID-0001",
                "Nombre Prueba",
                GeneroPersona.FEMENINO,
                fechaNacimiento,
                "Calle Ejemplo 123",
                "555-0100"
        );
        return Cliente.crear(datosPersonales, CONTRASENA, CODIFICADOR, reloj);
    }

    private static Clock relojEn(LocalDate fecha) {
        return Clock.fixed(fecha.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);
    }
}
