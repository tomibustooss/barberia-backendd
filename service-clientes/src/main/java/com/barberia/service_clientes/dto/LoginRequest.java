package com.barberia.service_clientes.dto;

/** Payload de entrada para POST /auth/login */
public record LoginRequest(String correo, String password) {}
