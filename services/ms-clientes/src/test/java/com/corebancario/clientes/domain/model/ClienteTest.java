package com.corebancario.clientes.domain.model;

import com.corebancario.clientes.domain.exception.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClienteTest {

    private static final LocalDate HOY = LocalDate.of(2026, 6, 15);
    private static final Clock RELOJ = relojEn(HOY);
    private static final LocalDate FECHA_NACIMIENTO = LocalDate.of(1990, 5, 20);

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
        Cliente cliente = Cliente.crear(datosPersonales, RELOJ);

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
        assertThatThrownBy(() -> Cliente.crear(datosPersonales, RELOJ))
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

    private static Cliente crearCliente(String identificacion) {
        DatosPersonales datosPersonales = new DatosPersonales(
                identificacion,
                "Nombre Prueba",
                GeneroPersona.FEMENINO,
                FECHA_NACIMIENTO,
                "Calle Ejemplo 123",
                "555-0100"
        );
        return Cliente.crear(datosPersonales, RELOJ);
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
        return Cliente.crear(datosPersonales, reloj);
    }

    private static Clock relojEn(LocalDate fecha) {
        return Clock.fixed(fecha.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);
    }
}
