package com.corebancario.cuentas.application.service;

import com.corebancario.cuentas.application.port.in.AbrirCuentaCommand;
import com.corebancario.cuentas.application.port.out.CuentaRepositoryPort;
import com.corebancario.cuentas.domain.exception.CuentaNoEncontradaException;
import com.corebancario.cuentas.domain.exception.CuentaYaExisteException;
import com.corebancario.cuentas.domain.model.Cuenta;
import com.corebancario.cuentas.domain.model.TipoCuenta;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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

@ExtendWith(MockitoExtension.class)
class CuentaServiceTest {

    @Mock
    CuentaRepositoryPort cuentaRepository;

    @InjectMocks
    CuentaService cuentaService;

    private final AbrirCuentaCommand command =
            new AbrirCuentaCommand("CTA-0001", TipoCuenta.AHORROS, new BigDecimal("2000"), UUID.randomUUID());

    @Test
    void abrir_guardaLaCuentaSiElNumeroNoExiste() {
        given(cuentaRepository.existePorNumeroCuenta("CTA-0001")).willReturn(false);
        given(cuentaRepository.crear(any())).willAnswer(invocation -> invocation.getArgument(0));

        Cuenta cuenta = cuentaService.abrir(command);

        assertThat(cuenta.getNumeroCuenta()).isEqualTo("CTA-0001");
        verify(cuentaRepository).crear(cuenta);
    }

    @Test
    void abrir_fallaSiElNumeroYaExiste() {
        given(cuentaRepository.existePorNumeroCuenta("CTA-0001")).willReturn(true);

        assertThatThrownBy(() -> cuentaService.abrir(command)).isInstanceOf(CuentaYaExisteException.class);
        verify(cuentaRepository, never()).crear(any());
    }

    @Test
    void consultarPorNumeroCuenta_fallaSiNoExiste() {
        given(cuentaRepository.buscarPorNumeroCuenta("CTA-9999")).willReturn(Optional.empty());

        assertThatThrownBy(() -> cuentaService.consultarPorNumeroCuenta("CTA-9999")).isInstanceOf(CuentaNoEncontradaException.class);
    }
}
