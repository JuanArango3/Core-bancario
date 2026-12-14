package com.corebancario.clientes.infrastructure.adapter.out.persistence;

import com.corebancario.clientes.TestcontainersConfiguration;
import com.corebancario.clientes.domain.model.Cliente;
import com.corebancario.clientes.domain.model.DatosPersonales;
import com.corebancario.clientes.domain.model.GeneroPersona;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.time.Clock;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Test de JPA contra Postgres real con Testcontainers
 * e Hibernate valida que la entidad coincide con el esquema.
 */
@DataJpaTest
@Import({TestcontainersConfiguration.class, ClientePersistenceAdapter.class})
class ClientePersistenceAdapterIT {

    @Autowired
    ClientePersistenceAdapter adapter;

    @Autowired
    EntityManager entityManager;

    @Test
    void guardaYRecuperaUnCliente() {
        Cliente cliente = adapter.guardar(cliente("ID-0001"));

        assertThat(adapter.buscarPorClienteId(cliente.getClienteId()))
                .get()
                .usingRecursiveComparison()
                .isEqualTo(cliente);
    }

    @Test
    void existePorIdentificacion() {
        adapter.guardar(cliente("ID-0002"));

        assertThat(adapter.existePorIdentificacion("ID-0002")).isTrue();
        assertThat(adapter.existePorIdentificacion("ID-9999")).isFalse();
    }

    @Test
    void guardaPersonaYClienteEnTablasSeparadasUnidasPorIdentificacion() {
        Cliente cliente = adapter.guardar(cliente("ID-0003"));
        entityManager.flush();

        assertThat(contar("SELECT count(*) FROM persona WHERE identificacion = ?1", "ID-0003")).isEqualTo(1);
        assertThat(contar("SELECT count(*) FROM cliente WHERE identificacion = ?1 AND cliente_id = ?2",
                "ID-0003", cliente.getClienteId())).isEqualTo(1);
    }

    @Test
    void laPkDePersonaImpideRepetirLaIdentificacion() {
        adapter.guardar(cliente("ID-0004"));
        entityManager.flush();
        // Sin esto, Hibernate rechazaría el duplicado en memoria antes de llegar a la BD
        entityManager.clear();

        assertThatThrownBy(() -> {
            adapter.guardar(cliente("ID-0004"));
            entityManager.flush();
        }).rootCause().hasMessageContaining("persona_pkey");
    }

    private long contar(String sql, Object... parametros) {
        var query = entityManager.createNativeQuery(sql);
        for (int i = 0; i < parametros.length; i++) {
            query.setParameter(i + 1, parametros[i]);
        }
        return ((Number) query.getSingleResult()).longValue();
    }

    private static Cliente cliente(String identificacion) {
        DatosPersonales datosPersonales = new DatosPersonales(
                identificacion,
                "Nombre Prueba",
                GeneroPersona.FEMENINO,
                LocalDate.of(1990, 5, 20),
                "Calle Ejemplo 123",
                "555-0100"
        );
        return Cliente.crear(datosPersonales, "1234", plana -> "hash-" + plana, Clock.systemUTC());
    }
}
