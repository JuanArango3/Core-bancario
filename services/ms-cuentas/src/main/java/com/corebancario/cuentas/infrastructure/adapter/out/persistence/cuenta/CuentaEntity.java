package com.corebancario.cuentas.infrastructure.adapter.out.persistence.cuenta;

import com.corebancario.cuentas.domain.model.EstadoCuenta;
import com.corebancario.cuentas.domain.model.TipoCuenta;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "cuenta")
@Getter
@Setter
@NoArgsConstructor
public class CuentaEntity {

    @Id
    @Column(length = 20, name = "numero_cuenta")
    private String numeroCuenta;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoCuenta tipo;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal saldo;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal saldoInicial;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoCuenta estado;

    @Column(nullable = false)
    private UUID clienteId;

    /**
     * Bloqueo optimista.
     */
    @Version
    private Long version;
}
