package com.corebancario.cuentas.infrastructure.adapter.out.persistence;

import com.corebancario.cuentas.TestcontainersConfiguration;
import com.corebancario.cuentas.domain.model.ClienteReferencia;
import com.corebancario.cuentas.domain.model.EstadoCliente;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Slice JPA contra Postgres real: migraciones de Flyway + validación del esquema por Hibernate. */
@DataJpaTest
@Import({TestcontainersConfiguration.class, ClienteReferenciaPersistenceAdapter.class,
        EventoProcesadoPersistenceAdapter.class})
class ClienteReferenciaPersistenceAdapterIT {

    @Autowired
    ClienteReferenciaPersistenceAdapter clientes;

    @Autowired
    EventoProcesadoPersistenceAdapter eventosProcesados;

    @Test
    void guardaYActualizaUnCliente() {
        UUID clienteId = UUID.randomUUID();
        ClienteReferencia cliente = clientes.guardar(
                ClienteReferencia.registrar(clienteId, "Nombre Prueba", EstadoCliente.ACTIVO));

        clientes.guardar(cliente.eliminar());

        assertThat(clientes.buscarPorClienteId(clienteId))
                .get()
                .usingRecursiveComparison()
                .isEqualTo(ClienteReferencia.reconstruir(clienteId, "Nombre Prueba", EstadoCliente.ELIMINADO));
    }

    @Test
    void buscarPorClienteId_inexistente() {
        assertThat(clientes.buscarPorClienteId(UUID.randomUUID())).isEmpty();
    }

    @Test
    void registrarSiEsNuevo_soloLaPrimeraVez() {
        UUID eventoId = UUID.randomUUID();

        assertThat(eventosProcesados.registrarSiEsNuevo(eventoId)).isTrue();
        assertThat(eventosProcesados.registrarSiEsNuevo(eventoId)).isFalse();
    }
}
