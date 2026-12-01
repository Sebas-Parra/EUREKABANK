package com.eurekabank.service;
import com.eurekabank.model.Movimiento;
import com.eurekabank.repository.JpaUnitOfWork;
import com.eurekabank.repository.MovimientoRepository;
import com.eurekabank.repository.UnitOfWork;
import java.util.List;
public class MovimientoService {
    private final UnitOfWork unidad; private final MovimientoRepository movimientos;
    public MovimientoService() { this(new JpaUnitOfWork(), new MovimientoRepository()); }
    public MovimientoService(UnitOfWork unidad, MovimientoRepository movimientos) { this.unidad=unidad; this.movimientos=movimientos; }
    public List<Movimiento> listarPorCliente(Long clienteId) { return unidad.read(em -> movimientos.listarPorCliente(em,clienteId)); }
}
