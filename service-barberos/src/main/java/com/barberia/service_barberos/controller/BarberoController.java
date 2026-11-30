package com.barberia.service_barberos.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.barberia.service_barberos.model.Barbero;
import com.barberia.service_barberos.service.BarberoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Barberos", description = "Gestión de barberos y especialidades")
@RestController
@RequestMapping("/api/v1/barberos")
public class BarberoController {

    @Autowired
    private BarberoService barberoService;

    @Operation(summary = "Crear barbero")
    @PostMapping
    public ResponseEntity<Barbero> crear(@RequestBody Barbero barbero) {
        if (barbero.getPassword() == null || barbero.getPassword().length() < 8) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(barberoService.guardar(barbero));
    }

    @Operation(summary = "Listar barberos", description = "Opcionalmente filtra por especialidadId")
    @GetMapping
    public List<Barbero> listar(@RequestParam(value = "especialidadId", required = false) Long especialidadId) {
        if (especialidadId != null) {
            return barberoService.listarPorEspecialidad(especialidadId);
        }
        return barberoService.listar();
    }

    @Operation(summary = "Obtener barbero por ID")
    @GetMapping("/{id}")
    public ResponseEntity<Barbero> obtener(@PathVariable Long id) {
        Barbero b = barberoService.obtener(id);
        if (b == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(b);
    }

    @Operation(summary = "Login de barbero", description = "Autentica un barbero por correo y contraseña (legado).")
    @PostMapping("/login")
    public ResponseEntity<Barbero> login(@RequestBody java.util.Map<String, String> credentials) {
        Barbero b = barberoService.login(credentials.get("correo"), credentials.get("password"));
        if (b != null) {
            return ResponseEntity.ok(b);
        }
        return ResponseEntity.status(401).build();
    }
}
