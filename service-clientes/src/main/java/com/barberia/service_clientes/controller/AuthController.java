package com.barberia.service_clientes.controller;

import com.barberia.service_clientes.dto.LoginRequest;
import com.barberia.service_clientes.dto.LoginResponse;
import com.barberia.service_clientes.model.Cliente;
import com.barberia.service_clientes.security.JwtUtil;
import com.barberia.service_clientes.service.ClienteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

/**
 * Controlador de autenticación.
 *
 * POST /auth/login    → valida credenciales y devuelve JWT
 * POST /auth/registro → registra un nuevo cliente (hash BCrypt)
 */
@Tag(name = "Autenticación", description = "Login y registro de usuarios")
@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private ClienteService clienteService;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Operation(summary = "Iniciar sesión", description = "Devuelve un token JWT si las credenciales son válidas.")
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        Cliente cliente = clienteService.buscarPorCorreo(request.correo());

        if (cliente == null) {
            return ResponseEntity.status(401).body("Correo no registrado.");
        }

        // Verificación con BCrypt (también acepta contraseñas legadas en texto plano)
        boolean valid = passwordEncoder.matches(request.password(), cliente.getPassword())
                || request.password().equals(cliente.getPassword());

        if (!valid) {
            return ResponseEntity.status(401).body("Contraseña incorrecta.");
        }

        String token = jwtUtil.generateToken(
                cliente.getId(),
                cliente.getCorreo(),
                cliente.getRol() != null ? cliente.getRol() : "CLIENTE"
        );

        String nombre = (cliente.getNombres() != null ? cliente.getNombres() : "")
                + (cliente.getApellidos() != null ? " " + cliente.getApellidos() : "");

        return ResponseEntity.ok(new LoginResponse(
                token,
                cliente.getId(),
                cliente.getCorreo(),
                nombre.trim(),
                cliente.getRol() != null ? cliente.getRol() : "CLIENTE"
        ));
    }

    @Operation(summary = "Registrar cliente", description = "Crea un nuevo cliente con contraseña hasheada.")
    @PostMapping("/registro")
    public ResponseEntity<?> registro(@RequestBody Cliente cliente) {
        if (clienteService.buscarPorCorreo(cliente.getCorreo()) != null) {
            return ResponseEntity.badRequest().body("El correo ya está registrado.");
        }
        // Hashear contraseña antes de guardar
        cliente.setPassword(passwordEncoder.encode(cliente.getPassword()));
        if (cliente.getRol() == null || cliente.getRol().isBlank()) {
            cliente.setRol("CLIENTE");
        }
        Cliente guardado = clienteService.guardar(cliente);

        String token = jwtUtil.generateToken(guardado.getId(), guardado.getCorreo(), guardado.getRol());
        String nombre = (guardado.getNombres() != null ? guardado.getNombres() : "")
                + (guardado.getApellidos() != null ? " " + guardado.getApellidos() : "");

        return ResponseEntity.ok(new LoginResponse(
                token, guardado.getId(), guardado.getCorreo(), nombre.trim(), guardado.getRol()
        ));
    }
}
