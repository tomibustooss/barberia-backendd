package com.barberia.service_clientes.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import com.barberia.service_clientes.model.Cliente;
import com.barberia.service_clientes.repository.ClienteRepository;

import jakarta.transaction.Transactional;

@Service
public class ClienteService {

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    public List<Cliente> listarTodos() {
        return clienteRepository.findAll();
    }

    public Optional<Cliente> buscarPorId(Long id) {
        return clienteRepository.findById(id);
    }

    @Transactional
    public synchronized Cliente guardar(Cliente cliente) {
        // Si el cliente viene con una ficha, hacemos que la ficha
        // conozca a su cliente para que JPA guarde bien la relacion 1 a 1.
        if (cliente.getFichaCliente() != null) {
            cliente.getFichaCliente().setCliente(cliente);
        }
        return clienteRepository.save(cliente);
    }

    public synchronized Cliente registrarCliente(Cliente cliente) {
        return transactionTemplate.execute(status -> {
            String correo = cliente.getCorreo().trim();
            String run = normalizarRun(cliente.getRun());
            if (clienteRepository.existsByCorreoIgnoreCase(correo)) {
                throw new IllegalArgumentException("El correo ya está registrado.");
            }
            if (clienteRepository.existsByRunIgnoreCase(run)) {
                throw new IllegalArgumentException("El RUN ya está registrado.");
            }
            cliente.setCorreo(correo);
            cliente.setRun(run);
            cliente.setRol("CLIENTE");
            return clienteRepository.save(cliente);
        });
    }

    public void eliminar(Long id) {
        clienteRepository.deleteById(id);
    }

    public Cliente login(String correo, String password) {
        return clienteRepository.findByCorreoAndPassword(correo, password);
    }

    public Cliente buscarPorCorreo(String correo) {
        return clienteRepository.findByCorreo(correo);
    }

    public List<Cliente> buscarTodosPorCorreo(String correo) {
        return clienteRepository.findAllByCorreoIgnoreCase(correo.trim());
    }

    private String normalizarRun(String run) {
        return run.trim().replace(".", "").toUpperCase();
    }
}
