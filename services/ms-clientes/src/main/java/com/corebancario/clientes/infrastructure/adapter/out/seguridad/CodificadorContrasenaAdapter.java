package com.corebancario.clientes.infrastructure.adapter.out.seguridad;

import com.corebancario.clientes.domain.model.CodificadorContrasena;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Codifica las contraseñas con el {@link PasswordEncoder} configurado (BCrypt, ver {@code PasswordConfig}). */
@Component
@RequiredArgsConstructor
class CodificadorContrasenaAdapter implements CodificadorContrasena {

    private final PasswordEncoder passwordEncoder;

    @Override
    public String codificar(String contrasenaPlana) {
        return passwordEncoder.encode(contrasenaPlana);
    }
}
