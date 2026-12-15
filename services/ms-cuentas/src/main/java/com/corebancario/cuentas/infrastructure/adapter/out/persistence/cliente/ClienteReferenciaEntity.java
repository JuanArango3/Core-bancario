package com.corebancario.cuentas.infrastructure.adapter.out.persistence.cliente;

import com.corebancario.cuentas.domain.model.EstadoCliente;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "cliente_referencia")
@Getter
@Setter
@NoArgsConstructor
class ClienteReferenciaEntity {

    @Id
    private UUID clienteId;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoCliente estado;

    /**
     * Bloqueo optimista.
     */
    @Version
    private Long version;
}
