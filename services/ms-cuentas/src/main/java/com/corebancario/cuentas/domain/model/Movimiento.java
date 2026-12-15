package com.corebancario.cuentas.domain.model;

import com.corebancario.cuentas.domain.exception.ReglaNegocioException;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

/**
 * Registro de un cambio en el saldo de una cuenta. Solo se instancia mediante {@link #registrar} (movimiento nuevo)
 * o {@link #reconstruir} (movimiento ya existente, ej. leído de la base de datos).
 */
@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Movimiento {

    private final UUID id;
    private final String numeroCuenta;

    private final Instant fecha;

    /** Con signo: positivo es un depósito, negativo un retiro. Nunca es cero. */
    private final BigDecimal movimiento;

    private final BigDecimal saldoInicial;
    private final BigDecimal saldoDisponible;

    /**
     * Registra el movimiento que llevó la cuenta de un estado a otro. Las reglas (cuenta activa, monto válido, saldo
     * suficiente) las aplica {@link Cuenta#aplicarMovimiento}; aquí el monto se obtiene de la diferencia de saldos,
     * así que siempre coincide con lo que cambió en la cuenta.
     *
     * @param antes   la cuenta antes del movimiento
     * @param despues la misma cuenta, devuelta por {@link Cuenta#aplicarMovimiento}
     */
    public static Movimiento registrar(Cuenta antes, Cuenta despues, Clock reloj) {
        if (!antes.getNumeroCuenta().equals(despues.getNumeroCuenta())) {
            throw new IllegalArgumentException("El movimiento debe registrarse sobre una sola cuenta: "
                    + antes.getNumeroCuenta() + " y " + despues.getNumeroCuenta());
        }
        BigDecimal monto = despues.getSaldo().subtract(antes.getSaldo());
        if (monto.signum() == 0) {
            throw new ReglaNegocioException("El monto del movimiento no puede ser cero");
        }
        return new Movimiento(UUID.randomUUID(), antes.getNumeroCuenta(), Instant.now(reloj), monto,
                antes.getSaldo(), despues.getSaldo());
    }

    public static Movimiento reconstruir(UUID id, String cuentaId, Instant fecha, BigDecimal movimiento, BigDecimal saldoInicial, BigDecimal saldoDisponible) {
        return new Movimiento(id, cuentaId, fecha, movimiento, saldoInicial, saldoDisponible);
    }

    public TipoMovimiento getTipo() {
        return movimiento.signum() > 0 ? TipoMovimiento.DEPOSITO : TipoMovimiento.RETIRO;
    }
}
