package com.barberia.service_servicios.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Servicio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombre;
    private Integer duracionMinutos;
    private Double precio;

    // Campos nuevos requeridos por el frontend
    private String categoria;

    @Column(length = 500)
    private String descripcion;

    @Column(length = 1000)
    private String imagen;

    private Boolean popular = false;
}
