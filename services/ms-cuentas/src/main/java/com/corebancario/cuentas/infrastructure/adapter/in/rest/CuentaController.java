package com.corebancario.cuentas.infrastructure.adapter.in.rest;

import com.corebancario.cuentas.application.port.in.AbrirCuentaUseCase;
import com.corebancario.cuentas.application.port.in.ConsultarCuentaUseCase;
import com.corebancario.cuentas.domain.model.Cuenta;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/cuentas")
@RequiredArgsConstructor
class CuentaController {

    private final AbrirCuentaUseCase abrirCuentaUseCase;
    private final ConsultarCuentaUseCase consultarCuentaUseCase;

    @PostMapping
    ResponseEntity<CuentaResponse> abrir(@Valid @RequestBody AbrirCuentaRequest request) {
        Cuenta cuenta = abrirCuentaUseCase.abrir(CuentaRestMapper.toAbrirCuentaCommand(request));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{numeroCuenta}")
                .buildAndExpand(cuenta.getNumeroCuenta())
                .toUri();
        return ResponseEntity.created(location).body(CuentaRestMapper.toResponse(cuenta));
    }

    @GetMapping("/{numeroCuenta}")
    CuentaResponse consultar(@PathVariable String numeroCuenta) {
        return CuentaRestMapper.toResponse(consultarCuentaUseCase.consultarPorNumeroCuenta(numeroCuenta));
    }
}
