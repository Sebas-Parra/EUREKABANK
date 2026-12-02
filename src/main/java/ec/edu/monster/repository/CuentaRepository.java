package ec.edu.monster.repository;
import ec.edu.monster.model.Cuenta;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
public class CuentaRepository {
    public Optional<Cuenta> buscarPorIdDeCliente(EntityManager em, Long cuentaId, Long clienteId) {
        return em.createQuery("select c from Cuenta c where c.idCuenta = :cuenta and c.cliente.idCliente = :cliente", Cuenta.class)
                .setParameter("cuenta", cuentaId).setParameter("cliente", clienteId).getResultStream().findFirst();
    }
    public Optional<Cuenta> buscarBloqueadaPorIdDeCliente(EntityManager em, Long cuentaId, Long clienteId) {
        return em.createQuery("select c from Cuenta c where c.idCuenta = :cuenta and c.cliente.idCliente = :cliente", Cuenta.class)
                .setParameter("cuenta", cuentaId).setParameter("cliente", clienteId)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultStream().findFirst();
    }
    public List<Cuenta> listarPorCliente(EntityManager em, Long clienteId) {
        return em.createQuery("select c from Cuenta c where c.cliente.idCliente = :cliente order by c.idCuenta", Cuenta.class)
                .setParameter("cliente", clienteId).getResultList();
    }
    /** Devuelve la instancia administrada por JPA (la que se debe seguir usando). */
    public Cuenta guardar(EntityManager em, Cuenta cuenta) { return em.merge(cuenta); }
}
