package com.barberia.service_clientes.repository;

import com.barberia.service_clientes.model.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    Cliente findByCorreoAndPassword(String correo, String password);

    Cliente findByCorreo(String correo);

    List<Cliente> findAllByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    boolean existsByRunIgnoreCase(String run);
}
