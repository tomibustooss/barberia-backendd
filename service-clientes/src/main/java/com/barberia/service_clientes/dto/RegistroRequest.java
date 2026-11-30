package com.barberia.service_clientes.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegistroRequest(
        @NotBlank @Size(max = 20) String run,
        @NotBlank @Size(max = 100) String nombres,
        @NotBlank @Size(max = 100) String apellidos,
        @NotBlank @Email @Size(max = 255) String correo,
        @NotBlank @Size(max = 30) String telefono,
        @NotBlank @Size(min = 8, max = 72) String password
) {}
