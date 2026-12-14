package com.corebancario.clientes.infrastructure.config;

import com.corebancario.clientes.application.port.out.ClienteRepositoryPort;
import com.corebancario.clientes.application.port.out.PublicadorEventosPort;
import com.corebancario.clientes.application.service.ClienteService;
import com.corebancario.clientes.domain.model.CodificadorContrasena;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
class UseCaseConfig {

    /** Reloj en la zona horaria del negocio, para no depender de la zona del servidor o del contenedor. */
    @Bean
    Clock reloj(@Value("${corebancario.zona-horaria}") ZoneId zonaHoraria) {
        return Clock.system(zonaHoraria);
    }

    @Bean
    ClienteService clienteService(ClienteRepositoryPort clienteRepositoryPort,
                                  PublicadorEventosPort publicadorEventosPort,
                                  CodificadorContrasena codificadorContrasena,
                                  Clock reloj) {
        return new ClienteService(clienteRepositoryPort, publicadorEventosPort, codificadorContrasena, reloj);
    }
}
