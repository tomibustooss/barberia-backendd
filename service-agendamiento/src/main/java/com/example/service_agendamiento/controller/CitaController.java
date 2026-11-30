package com.example.service_agendamiento.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.service_agendamiento.model.Cita;
import com.example.service_agendamiento.services.AgendamientoService;

@RestController
@RequestMapping("/api/v1/citas")
public class CitaController {

    @Autowired
    private AgendamientoService agendamientoService;

    @PostMapping
    public ResponseEntity<?> crear(@RequestBody Cita cita,
            @RequestHeader(value = "rol", required = false) String rol,
            @RequestHeader(value = "usuarioId", required = false) Long usuarioId) {
        if (!"CLIENTE".equals(rol)) {
            return ResponseEntity.status(403).body("Solo los clientes pueden crear reservas");
        }
        if (usuarioId == null) {
            return ResponseEntity.status(403).body("La sesión de cliente no es válida.");
        }
        cita.setClienteId(usuarioId);
        cita.setEstado("PENDIENTE");
        return ResponseEntity.status(201).body(agendamientoService.guardarCita(cita));
    }

    @GetMapping("/disponibilidad")
    public List<java.time.LocalTime> disponibilidad(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam Long barberoId,
            @RequestParam Long servicioId,
            @RequestParam Long sucursalId) {
        return agendamientoService.disponibilidad(fecha, barberoId, servicioId, sucursalId);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Cita> verDetalle(@PathVariable Long id,
            @RequestHeader(value = "rol", required = false) String rol,
            @RequestHeader(value = "usuarioId", required = false) Long usuarioId) {
        Cita c = agendamientoService.obtenerCitaCompleta(id);
        if (c == null) {
            return ResponseEntity.notFound().build();
        }
        if ("ADMIN".equals(rol)) return ResponseEntity.ok(c);
        if ("CLIENTE".equals(rol) && java.util.Objects.equals(c.getClienteId(), usuarioId)) {
            return ResponseEntity.ok(c);
        }
        if ("BARBERO".equals(rol) && java.util.Objects.equals(c.getBarberoId(), usuarioId)) {
            return ResponseEntity.ok(c);
        }
        if (!"CLIENTE".equals(rol) && !"BARBERO".equals(rol)) {
            return ResponseEntity.status(403).build();
        }
        return ResponseEntity.status(403).build();
    }

    @GetMapping("/internal/{id}")
    public ResponseEntity<Cita> verDetalleParaServiciosInternos(@PathVariable Long id) {
        Cita cita = agendamientoService.obtenerCitaCompleta(id);
        return cita == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(cita);
    }

    @GetMapping
    public ResponseEntity<?> listar(@RequestHeader(value = "rol", required = false) String rol) {
        if (!"ADMIN".equals(rol)) return ResponseEntity.status(403).body("No autorizado.");
        return ResponseEntity.ok(agendamientoService.listarTodas());
    }

    @GetMapping("/cliente/{clienteId}")
    public ResponseEntity<List<Cita>> listarPorCliente(@PathVariable Long clienteId,
            @RequestHeader(value = "rol", required = false) String rol,
            @RequestHeader(value = "usuarioId", required = false) Long usuarioId) {
        if (!"ADMIN".equals(rol)
                && (!"CLIENTE".equals(rol) || !clienteId.equals(usuarioId))) {
            return ResponseEntity.status(403).build();
        }
        return ResponseEntity.ok(agendamientoService.listarPorCliente(clienteId));
    }

    @GetMapping("/barbero/{barberoId}")
    public ResponseEntity<List<Cita>> listarPorBarbero(@PathVariable Long barberoId,
            @RequestHeader(value = "rol", required = false) String rol,
            @RequestHeader(value = "usuarioId", required = false) Long usuarioId) {
        if (!"ADMIN".equals(rol)
                && (!"BARBERO".equals(rol) || !barberoId.equals(usuarioId))) {
            return ResponseEntity.status(403).build();
        }
        return ResponseEntity.ok(agendamientoService.listarPorBarbero(barberoId));
    }

    @GetMapping("/fecha/{fecha}")
    public ResponseEntity<?> listarPorFecha(
            @RequestHeader(value = "rol", required = false) String rol,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        if (!"ADMIN".equals(rol)) return ResponseEntity.status(403).body("No autorizado.");
        return ResponseEntity.ok(agendamientoService.listarPorFecha(fecha));
    }

    @PostMapping("/{id}/estado")
    public ResponseEntity<?> cambiarEstado(@PathVariable Long id, @RequestBody java.util.Map<String, String> body,
            @RequestHeader(value = "rol", required = false) String rol,
            @RequestHeader(value = "usuarioId", required = false) Long usuarioId) {
        Cita c = agendamientoService.obtenerCitaCompleta(id);
        if (c == null) {
            return ResponseEntity.notFound().build();
        }
        String nuevoEstado = body == null ? null : body.get("estado");
        if ("CLIENTE".equals(rol)) {
            if (!java.util.Objects.equals(c.getClienteId(), usuarioId)) {
                return ResponseEntity.status(403).body("No autorizado");
            }
            if (!"CANCELADA".equalsIgnoreCase(nuevoEstado)) {
                return ResponseEntity.status(403).body("Los clientes solo pueden cancelar reservas");
            }
        } else if (!"ADMIN".equals(rol)) {
            return ResponseEntity.status(403).body("No autorizado");
        }
        Cita actualizada = agendamientoService.cambiarEstado(id, nuevoEstado);
        return ResponseEntity.ok(actualizada);
    }
}
