package com.eurekabank.service;
import com.eurekabank.model.Cliente;
import com.eurekabank.repository.ClienteRepository;
import com.eurekabank.repository.JpaUnitOfWork;
import com.eurekabank.repository.UnitOfWork;
public class ClienteService {
    private final UnitOfWork unidad; private final ClienteRepository clientes;
    public ClienteService() { this(new JpaUnitOfWork(), new ClienteRepository()); }
    public ClienteService(UnitOfWork unidad, ClienteRepository clientes) { this.unidad=unidad; this.clientes=clientes; }
    public Cliente obtenerPorId(Long id) { return unidad.read(em -> clientes.buscarPorId(em,id).orElseThrow(() -> new IllegalArgumentException("No se encontró el cliente."))); }
}
