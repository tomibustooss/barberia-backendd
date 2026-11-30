package com.barberia.service_clientes.dto;

/** Respuesta del login: token JWT + datos básicos del usuario */
public record LoginResponse(
        String token,
        Long id,
        String correo,
        String nombre,
        String rol
) {}
