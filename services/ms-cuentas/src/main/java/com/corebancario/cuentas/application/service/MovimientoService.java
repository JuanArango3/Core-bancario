package com.corebancario.cuentas.application.service;

import com.corebancario.cuentas.application.port.in.movimiento.ConsultarMovimientoUseCase;
import com.corebancario.cuentas.application.port.in.movimiento.RegistrarMovimientoCommand;
import com.corebancario.cuentas.application.port.in.movimiento.RegistrarMovimientoUseCase;
import com.corebancario.cuentas.application.port.out.CuentaRepositoryPort;
import com.corebancario.cuentas.application.port.out.MovimientoRepositoryPort;
import com.corebancario.cuentas.domain.exception.MovimientoNoEncontradoException;
import com.corebancario.cuentas.domain.exception.RecursoNoEncontradoException;
import com.corebancario.cuentas.domain.model.Cuenta;
import com.corebancario.cuentas.domain.model.Movimiento;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

@RequiredArgsConstructor
public class MovimientoService implements RegistrarMovimientoUseCase, ConsultarMovimientoUseCase {

    private final CuentaRepositoryPort cuentaRepositoryPort;
    private final MovimientoRepositoryPort movimientoRepositoryPort;
    private final Clock clock;

    @Override
    @Transactional
    public Movimiento consultarPorId(UUID id) {
        return movimientoRepositoryPort.consultarUltimoMovimientoPorId(id).orElseThrow(
                MovimientoNoEncontradoException::new
        );
    }

    @Override
    @Transactional
    public Movimiento registrarMovimiento(RegistrarMovimientoCommand command) {
        Cuenta cuenta = cuentaRepositoryPort.buscarPorNumeroCuentaParaActualizar(command.numeroCuenta());
        Cuenta cuentaActualizada = cuenta.aplicarMovimiento(command.monto());
        Movimiento movimiento = Movimiento.registrar(cuenta, cuentaActualizada, clock);

        cuentaRepositoryPort.actualizar(cuentaActualizada);

        return movimientoRepositoryPort.guardar(movimiento);
    }


}
