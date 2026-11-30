package com.barberia.service_clientes.controller;

import com.barberia.service_clientes.dto.LoginRequest;
import com.barberia.service_clientes.dto.LoginResponse;
import com.barberia.service_clientes.dto.RegistroRequest;
import com.barberia.service_clientes.model.Cliente;
import com.barberia.service_clientes.security.JwtUtil;
import com.barberia.service_clientes.service.ClienteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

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
        if (request == null || request.correo() == null || request.password() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Credenciales no válidas.");
        }

        List<Cliente> coincidencias = clienteService.buscarTodosPorCorreo(request.correo());
        List<Cliente> autenticados = coincidencias.stream()
                .filter(cliente -> validarPassword(cliente, request.password()))
                .toList();
        if (autenticados.size() != 1) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Credenciales no válidas.");
        }

        return ResponseEntity.ok(respuesta(autenticados.get(0)));
    }

    @Operation(summary = "Registrar cliente", description = "Crea un nuevo cliente con contraseña hasheada.")
    @PostMapping("/registro")
    public ResponseEntity<?> registro(@Valid @RequestBody RegistroRequest request) {
        String run = request.run().trim().replace(".", "").toUpperCase();
        if (!runValido(run)) {
            return ResponseEntity.badRequest().body("El RUN no es válido.");
        }

        Cliente cliente = new Cliente();
        cliente.setRun(run);
        cliente.setNombres(request.nombres().trim());
        cliente.setApellidos(request.apellidos().trim());
        cliente.setCorreo(request.correo().trim());
        cliente.setTelefono(request.telefono().trim());
        cliente.setPassword(passwordEncoder.encode(request.password()));
        cliente.setRol("CLIENTE");
        try {
            Cliente guardado = clienteService.registrarCliente(cliente);
            return ResponseEntity.status(HttpStatus.CREATED).body(respuesta(guardado));
        } catch (IllegalArgumentException duplicate) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(duplicate.getMessage());
        }
    }

    private boolean validarPassword(Cliente cliente, String password) {
        String almacenada = cliente.getPassword();
        if (almacenada == null) return false;
        if (almacenada.startsWith("$2a$") || almacenada.startsWith("$2b$") || almacenada.startsWith("$2y$")) {
            try {
                return passwordEncoder.matches(password, almacenada);
            } catch (IllegalArgumentException invalidHash) {
                return false;
            }
        }

        boolean legacyPasswordMatches = MessageDigest.isEqual(
                password.getBytes(StandardCharsets.UTF_8),
                almacenada.getBytes(StandardCharsets.UTF_8));
        if (legacyPasswordMatches) {
            cliente.setPassword(passwordEncoder.encode(password));
            clienteService.guardar(cliente);
        }
        return legacyPasswordMatches;
    }

    private LoginResponse respuesta(Cliente cliente) {
        String rol = cliente.getRol() == null ? "CLIENTE" : cliente.getRol();
        String nombre = (cliente.getNombres() == null ? "" : cliente.getNombres())
                + (cliente.getApellidos() == null ? "" : " " + cliente.getApellidos());
        String token = jwtUtil.generateToken(cliente.getId(), cliente.getCorreo(), rol);
        return new LoginResponse(token, cliente.getId(), cliente.getCorreo(), nombre.trim(), rol);
    }

    private boolean runValido(String run) {
        if (!run.matches("\\d{7,8}-[0-9K]")) return false;
        String cuerpo = run.substring(0, run.length() - 2);
        int factor = 2;
        int suma = 0;
        for (int index = cuerpo.length() - 1; index >= 0; index--) {
            suma += Character.digit(cuerpo.charAt(index), 10) * factor;
            factor = factor == 7 ? 2 : factor + 1;
        }
        int digito = 11 - (suma % 11);
        char verificador = digito == 11 ? '0' : digito == 10 ? 'K' : (char) ('0' + digito);
        return run.charAt(run.length() - 1) == verificador;
    }
}
