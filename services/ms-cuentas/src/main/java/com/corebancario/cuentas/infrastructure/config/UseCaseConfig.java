package com.corebancario.cuentas.infrastructure.config;

import com.corebancario.cuentas.application.port.out.CuentaRepositoryPort;
import com.corebancario.cuentas.application.service.CuentaService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class UseCaseConfig {

    @Bean
    CuentaService cuentaService(CuentaRepositoryPort cuentaRepositoryPort) {
        return new CuentaService(cuentaRepositoryPort);
    }
}
