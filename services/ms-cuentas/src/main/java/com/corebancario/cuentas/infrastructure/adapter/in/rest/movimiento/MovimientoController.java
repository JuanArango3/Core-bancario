package com.corebancario.cuentas.infrastructure.adapter.in.rest.movimiento;

import com.corebancario.cuentas.application.port.in.movimiento.ConsultarMovimientoUseCase;
import com.corebancario.cuentas.application.port.in.movimiento.RegistrarMovimientoUseCase;
import com.corebancario.cuentas.domain.model.Movimiento;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/movimientos")
@RequiredArgsConstructor
class MovimientoController {

    private final ConsultarMovimientoUseCase consultarMovimientoUseCase;
    private final RegistrarMovimientoUseCase registrarMovimientoUseCase;

    @GetMapping("/{id}")
    MovimientoResponse consultarMovimientoPorId(@PathVariable UUID id) {
        Movimiento movimiento = consultarMovimientoUseCase.consultarPorId(id);
        return MovimientoRestMapper.toResponse(movimiento);
    }

    @PostMapping
    ResponseEntity<MovimientoResponse> registrarMovimiento(@Valid @RequestBody RegistrarMovimientoRequest request) {
        Movimiento movimiento = registrarMovimientoUseCase.registrarMovimiento(MovimientoRestMapper.toRegistrarMovimientoCommand(request));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(movimiento.getId())
                .toUri();
        return ResponseEntity.created(location).body(MovimientoRestMapper.toResponse(movimiento));
    }

}
