package com.corebancario.cuentas.application.service;

import com.corebancario.cuentas.application.port.in.AbrirCuentaCommand;
import com.corebancario.cuentas.application.port.in.AbrirCuentaUseCase;
import com.corebancario.cuentas.application.port.in.ConsultarCuentaUseCase;
import com.corebancario.cuentas.application.port.out.CuentaRepositoryPort;
import com.corebancario.cuentas.domain.exception.CuentaNoEncontradaException;
import com.corebancario.cuentas.domain.exception.CuentaYaExisteException;
import com.corebancario.cuentas.domain.model.Cuenta;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class CuentaService implements AbrirCuentaUseCase, ConsultarCuentaUseCase {

    private final CuentaRepositoryPort cuentaRepository;

    @Override
    @Transactional
    public Cuenta abrir(AbrirCuentaCommand command) {
        Cuenta cuenta = Cuenta.abrir(command.numeroCuenta(), command.tipo(), command.saldoInicial(), command.clienteId());
        if (cuentaRepository.existePorNumeroCuenta(cuenta.getNumeroCuenta())) {
            throw new CuentaYaExisteException(cuenta.getNumeroCuenta());
        }
        return cuentaRepository.crear(cuenta);
    }

    @Override
    @Transactional(readOnly = true)
    public Cuenta consultarPorNumeroCuenta(String numeroCuenta) {
        return cuentaRepository.buscarPorNumeroCuenta(numeroCuenta)
                .orElseThrow(() -> new CuentaNoEncontradaException(numeroCuenta));
    }
}
