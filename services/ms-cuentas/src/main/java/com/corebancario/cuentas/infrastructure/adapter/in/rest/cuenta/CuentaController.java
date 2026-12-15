package com.corebancario.cuentas.infrastructure.adapter.in.rest.cuenta;

import com.corebancario.cuentas.application.port.in.cuenta.AbrirCuentaUseCase;
import com.corebancario.cuentas.application.port.in.cuenta.CambiarEstadoCuentaUseCase;
import com.corebancario.cuentas.application.port.in.cuenta.ConsultarCuentaUseCase;
import com.corebancario.cuentas.domain.model.Cuenta;
import com.corebancario.cuentas.domain.model.EstadoCuenta;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/cuentas")
@RequiredArgsConstructor
class CuentaController {

    private final AbrirCuentaUseCase abrirCuentaUseCase;
    private final ConsultarCuentaUseCase consultarCuentaUseCase;
    private final CambiarEstadoCuentaUseCase cambiarEstadoCuentaUseCase;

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

    @PatchMapping("/{numeroCuenta}/estado")
    CuentaResponse cambiarEstado(@PathVariable String numeroCuenta, @RequestParam EstadoCuenta nuevoEstado) {
        Cuenta cuenta = cambiarEstadoCuentaUseCase.cambiarEstado(numeroCuenta, nuevoEstado);
        return CuentaRestMapper.toResponse(cuenta);
    }
}
