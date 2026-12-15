package com.corebancario.cuentas.application.service;

import com.corebancario.cuentas.application.port.in.cuenta.AbrirCuentaCommand;
import com.corebancario.cuentas.application.port.in.cuenta.AbrirCuentaUseCase;
import com.corebancario.cuentas.application.port.in.cuenta.CambiarEstadoCuentaUseCase;
import com.corebancario.cuentas.application.port.in.cuenta.ConsultarCuentaUseCase;
import com.corebancario.cuentas.application.port.out.ConsultaClientesPort;
import com.corebancario.cuentas.application.port.out.CuentaRepositoryPort;
import com.corebancario.cuentas.domain.exception.ClienteNoHabilitadoException;
import com.corebancario.cuentas.domain.exception.CuentaNoEncontradaException;
import com.corebancario.cuentas.domain.exception.CuentaYaExisteException;
import com.corebancario.cuentas.domain.model.Cuenta;
import com.corebancario.cuentas.domain.model.EstadoCliente;
import com.corebancario.cuentas.domain.model.EstadoCuenta;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@RequiredArgsConstructor
public class CuentaService implements AbrirCuentaUseCase, ConsultarCuentaUseCase, CambiarEstadoCuentaUseCase {

    private final CuentaRepositoryPort cuentaRepository;
    private final ConsultaClientesPort consultaClientes;

    /**
     * Sin {@code @Transactional} a propósito: la consulta a ms-clientes es una llamada HTTP y no debe retener una
     * conexión a la base de datos mientras espera. La única escritura es {@code crear}, que ya es atómica; si dos
     * peticiones abren a la vez el mismo número de cuenta, la clave primaria rechaza la segunda (409).
     */
    @Override
    public Cuenta abrir(AbrirCuentaCommand command) {
        Cuenta cuenta = Cuenta.abrir(command.numeroCuenta(), command.tipo(), command.saldoInicial(), command.clienteId());
        if (cuentaRepository.existePorNumeroCuenta(cuenta.getNumeroCuenta())) {
            throw new CuentaYaExisteException(cuenta.getNumeroCuenta());
        }
        validarClienteActivo(cuenta.getClienteId());
        return cuentaRepository.crear(cuenta);
    }

    @Override
    @Transactional
    public Cuenta consultarPorNumeroCuenta(String numeroCuenta) {
        return cuentaRepository.buscarPorNumeroCuenta(numeroCuenta)
                .orElseThrow(() -> new CuentaNoEncontradaException(numeroCuenta));
    }

    @Override
    @Transactional
    public Cuenta cambiarEstado(String numeroCuenta, EstadoCuenta nuevoEstado) {
        Cuenta cuenta = consultarPorNumeroCuenta(numeroCuenta);
        Cuenta cuentaActualizada = cuenta.cambiarEstado(nuevoEstado);
        return cuentaRepository.actualizar(cuentaActualizada);
    }

    /**
     * Solo se abren cuentas a clientes activos. Se consulta siempre a ms-clientes (la fuente de verdad) y no a la
     * réplica local, que puede ir por detrás: un cliente recién desactivado no debe poder abrir cuentas.
     */
    private void validarClienteActivo(UUID clienteId) {
        EstadoCliente estado = consultaClientes.consultarEstado(clienteId)
                .orElseThrow(() -> ClienteNoHabilitadoException.noExiste(clienteId));
        if (estado != EstadoCliente.ACTIVO) {
            throw ClienteNoHabilitadoException.noActivo(clienteId, estado);
        }
    }
}
