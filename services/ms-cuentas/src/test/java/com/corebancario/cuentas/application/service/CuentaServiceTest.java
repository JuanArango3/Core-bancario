package com.corebancario.cuentas.application.service;

import com.corebancario.cuentas.application.port.in.cuenta.AbrirCuentaCommand;
import com.corebancario.cuentas.application.port.out.ClientesNoDisponibleException;
import com.corebancario.cuentas.application.port.out.ConsultaClientesPort;
import com.corebancario.cuentas.application.port.out.CuentaRepositoryPort;
import com.corebancario.cuentas.domain.exception.ClienteNoHabilitadoException;
import com.corebancario.cuentas.domain.exception.CuentaNoEncontradaException;
import com.corebancario.cuentas.domain.exception.CuentaYaExisteException;
import com.corebancario.cuentas.domain.exception.ReglaNegocioException;
import com.corebancario.cuentas.domain.model.Cuenta;
import com.corebancario.cuentas.domain.model.EstadoCliente;
import com.corebancario.cuentas.domain.model.EstadoCuenta;
import com.corebancario.cuentas.domain.model.TipoCuenta;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class CuentaServiceTest {

    private static final UUID CLIENTE_ID = UUID.randomUUID();

    @Mock
    CuentaRepositoryPort cuentaRepository;

    @Mock
    ConsultaClientesPort consultaClientes;

    @InjectMocks
    CuentaService cuentaService;

    private final AbrirCuentaCommand command =
            new AbrirCuentaCommand("CTA-0001", TipoCuenta.AHORROS, new BigDecimal("2000"), CLIENTE_ID);

    @Test
    void abrir_guardaLaCuentaSiElNumeroNoExisteYElClienteEstaActivo() {
        given(cuentaRepository.existePorNumeroCuenta("CTA-0001")).willReturn(false);
        given(consultaClientes.consultarEstado(CLIENTE_ID)).willReturn(Optional.of(EstadoCliente.ACTIVO));
        given(cuentaRepository.crear(any())).willAnswer(invocation -> invocation.getArgument(0));

        Cuenta cuenta = cuentaService.abrir(command);

        assertThat(cuenta.getNumeroCuenta()).isEqualTo("CTA-0001");
        assertThat(cuenta.getClienteId()).isEqualTo(CLIENTE_ID);
        verify(cuentaRepository).crear(cuenta);
    }

    @Test
    void abrir_fallaSiElNumeroYaExiste_sinConsultarAlCliente() {
        given(cuentaRepository.existePorNumeroCuenta("CTA-0001")).willReturn(true);

        assertThatThrownBy(() -> cuentaService.abrir(command)).isInstanceOf(CuentaYaExisteException.class);
        verify(cuentaRepository, never()).crear(any());
        verifyNoInteractions(consultaClientes);
    }

    @Test
    void abrir_fallaSiElClienteNoExiste() {
        given(cuentaRepository.existePorNumeroCuenta("CTA-0001")).willReturn(false);
        given(consultaClientes.consultarEstado(CLIENTE_ID)).willReturn(Optional.empty());

        assertThatThrownBy(() -> cuentaService.abrir(command))
                .isInstanceOf(ClienteNoHabilitadoException.class)
                .hasMessageContaining("No existe");
        verify(cuentaRepository, never()).crear(any());
    }

    @ParameterizedTest
    @EnumSource(value = EstadoCliente.class, names = "ACTIVO", mode = EnumSource.Mode.EXCLUDE)
    void abrir_fallaSiElClienteNoEstaActivo(EstadoCliente estado) {
        given(cuentaRepository.existePorNumeroCuenta("CTA-0001")).willReturn(false);
        given(consultaClientes.consultarEstado(CLIENTE_ID)).willReturn(Optional.of(estado));

        assertThatThrownBy(() -> cuentaService.abrir(command))
                .isInstanceOf(ClienteNoHabilitadoException.class)
                .hasMessageContaining(estado.name());
        verify(cuentaRepository, never()).crear(any());
    }

    @Test
    void abrir_fallaSiMsClientesNoEstaDisponible() {
        given(cuentaRepository.existePorNumeroCuenta("CTA-0001")).willReturn(false);
        given(consultaClientes.consultarEstado(CLIENTE_ID))
                .willThrow(new ClientesNoDisponibleException("ms-clientes caído"));

        assertThatThrownBy(() -> cuentaService.abrir(command)).isInstanceOf(ClientesNoDisponibleException.class);
        verify(cuentaRepository, never()).crear(any());
    }

    @Test
    void consultarPorNumeroCuenta_fallaSiNoExiste() {
        given(cuentaRepository.buscarPorNumeroCuenta("CTA-9999")).willReturn(Optional.empty());

        assertThatThrownBy(() -> cuentaService.consultarPorNumeroCuenta("CTA-9999")).isInstanceOf(CuentaNoEncontradaException.class);
    }

    @Test
    void cambiarEstado_fallaSiNoExiste() {
        given(cuentaRepository.buscarPorNumeroCuenta("CTA-9999")).willReturn(Optional.empty());

        assertThatThrownBy(() -> cuentaService.cambiarEstado("CTA-9999", null)).isInstanceOf(CuentaNoEncontradaException.class);
    }

    @Test
    void cambiarEstado_fallaSiLaCuentaEstaCongelada() {
        Cuenta cuentaCongelada = Cuenta.reconstruir("CTA-0001", TipoCuenta.AHORROS, new BigDecimal("1000"), new BigDecimal("1000"), EstadoCuenta.CONGELADA, CLIENTE_ID);
        given(cuentaRepository.buscarPorNumeroCuenta("CTA-0001")).willReturn(Optional.of(cuentaCongelada));

        assertThatThrownBy(() -> cuentaService.cambiarEstado("CTA-0001", EstadoCuenta.ACTIVA))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("No se puede cambiar el estado de una cuenta congelada");
    }

    @Test
    void cambiarEstado_exitoso() {
        Cuenta cuentaActiva = Cuenta.reconstruir("CTA-0001", TipoCuenta.AHORROS, new BigDecimal("1000"), new BigDecimal("1000"), EstadoCuenta.ACTIVA, CLIENTE_ID);
        given(cuentaRepository.buscarPorNumeroCuenta("CTA-0001")).willReturn(Optional.of(cuentaActiva));
        given(cuentaRepository.actualizar(any())).willAnswer(invocation -> invocation.getArgument(0));

        Cuenta cuentaActualizada = cuentaService.cambiarEstado("CTA-0001", EstadoCuenta.CONGELADA);

        assertThat(cuentaActualizada.getEstado()).isEqualTo(EstadoCuenta.CONGELADA);
        verify(cuentaRepository).actualizar(cuentaActualizada);
    }


}
