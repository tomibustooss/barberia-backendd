package com.barberia.service_barberos.service;

import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import com.barberia.service_barberos.model.Barbero;
import com.barberia.service_barberos.model.Especialidad;
import com.barberia.service_barberos.repository.BarberoRepository;
import com.barberia.service_barberos.repository.EspecialidadRepository;

@Service
public class BarberoService {

    private static final Pattern BCRYPT_HASH = Pattern.compile("^\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}$");

    @Autowired
    private BarberoRepository barberoRepository;

    @Autowired
    private EspecialidadRepository especialidadRepository;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public Barbero guardar(Barbero barbero) {
        String password = barbero.getPassword();
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres");
        }
        if (!isBcryptHash(password)) {
            barbero.setPassword(passwordEncoder.encode(password));
        }
        barbero.setRol("BARBERO");
        if (barbero.getEspecialidad() != null && barbero.getEspecialidad().getId() != null) {
            Especialidad e = especialidadRepository.findById(barbero.getEspecialidad().getId())
                    .orElseThrow(() -> new RuntimeException("Especialidad no encontrada"));
            barbero.setEspecialidad(e);
        }
        return barberoRepository.save(barbero);
    }

    public Barbero obtener(Long id) {
        return barberoRepository.findById(id).orElse(null);
    }

    public List<Barbero> listar() {
        return barberoRepository.findAll();
    }

    public List<Barbero> listarPorEspecialidad(Long especialidadId) {
        return barberoRepository.findByEspecialidadId(especialidadId);
    }

    public Especialidad guardarEspecialidad(Especialidad especialidad) {
        return especialidadRepository.save(especialidad);
    }

    public List<Especialidad> listarEspecialidades() {
        return especialidadRepository.findAll();
    }

    public Barbero login(String correo, String password) {
        if (correo == null || password == null) {
            return null;
        }
        Barbero barbero = barberoRepository.findFirstByCorreoIgnoreCaseOrderByIdAsc(correo);
        if (barbero == null || barbero.getPassword() == null) {
            return null;
        }

        String storedPassword = barbero.getPassword();
        boolean matches = isBcryptHash(storedPassword)
                ? passwordEncoder.matches(password, storedPassword)
                : Objects.equals(password, storedPassword);
        if (!matches) {
            return null;
        }

        if (!isBcryptHash(storedPassword)) {
            barbero.setPassword(passwordEncoder.encode(password));
            barberoRepository.save(barbero);
        }
        return barbero;
    }

    private boolean isBcryptHash(String value) {
        return BCRYPT_HASH.matcher(value).matches();
    }
}
