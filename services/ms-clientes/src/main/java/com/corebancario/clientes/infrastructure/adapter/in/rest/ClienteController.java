package com.corebancario.clientes.infrastructure.adapter.in.rest;

import com.corebancario.clientes.application.port.in.*;
import com.corebancario.clientes.domain.model.Cliente;
import com.corebancario.clientes.domain.model.EstadoCliente;
import com.corebancario.clientes.infrastructure.adapter.in.rest.request.ActualizarDatosPersonalesRequest;
import com.corebancario.clientes.infrastructure.adapter.in.rest.request.CrearClienteRequest;
import com.corebancario.clientes.infrastructure.adapter.in.rest.response.ClienteResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/clientes")
@RequiredArgsConstructor
class ClienteController {

    private final CrearClienteUseCase crearClienteUseCase;
    private final ConsultarClienteUseCase consultarClienteUseCase;
    private final ActualizarDatosPersonalesUseCase actualizarDatosPersonalesUseCase;
    private final CambiarEstadoClienteUseCase cambiarEstadoClienteUseCase;
    private final EliminarClienteUseCase eliminarClienteUseCase;

    @PostMapping
    ResponseEntity<ClienteResponse> crear(@Valid @RequestBody CrearClienteRequest request) {
        Cliente cliente = crearClienteUseCase.crear(ClienteRestMapper.toCrearClienteCommand(request));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{clienteId}")
                .buildAndExpand(cliente.getClienteId())
                .toUri();
        return ResponseEntity.created(location).body(ClienteRestMapper.toResponse(cliente));
    }

    @GetMapping("/{clienteId}")
    ClienteResponse consultar(@PathVariable UUID clienteId) {
        return ClienteRestMapper.toResponse(consultarClienteUseCase.consultarPorClienteId(clienteId));
    }

    @PutMapping("/{clienteId}")
    ClienteResponse actualizarDatosPersonales(@PathVariable UUID clienteId,
                                              @Valid @RequestBody ActualizarDatosPersonalesRequest request) {
        Cliente cliente = actualizarDatosPersonalesUseCase
                .actualizarDatosPersonales(ClienteRestMapper.toActualizarDatosPersonalesCommand(clienteId, request));
        return ClienteRestMapper.toResponse(cliente);
    }

    @DeleteMapping("/{clienteId}")
    ResponseEntity<Void> eliminar(@PathVariable UUID clienteId) {
        eliminarClienteUseCase.eliminarCliente(clienteId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{clienteId}/estado")
    ClienteResponse cambiarEstado(@PathVariable UUID clienteId, @RequestParam EstadoCliente nuevoEstado) {
        Cliente cliente = cambiarEstadoClienteUseCase.cambiarEstadoCliente(clienteId, nuevoEstado);
        return ClienteRestMapper.toResponse(cliente);
    }
}
