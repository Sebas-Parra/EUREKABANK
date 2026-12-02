package ec.edu.monster.service;

import ec.edu.monster.config.JpaUtil;
import ec.edu.monster.model.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.NoResultException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Reglas de negocio del pago QR (RN01-RN12 del taller).
 *
 * Excepciones:
 *  - IllegalArgumentException: datos o reglas de negocio no válidos (mensaje apto para el usuario).
 *  - IllegalStateException:    la solicitud ya fue procesada (idempotencia, RN11).
 *  - SecurityException:        la cuenta de origen no pertenece al cliente (RN05).
 */
public class PagoService {

    /** Cuentas ACTIVAS del cliente que puede usar como origen del pago. */
    public List<Cuenta> cuentasDisponibles(Long idCliente) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return em.createQuery(
                "SELECT c FROM Cuenta c " +
                "WHERE c.cliente.idCliente = :id AND c.estado = 'ACTIVA' " +
                "ORDER BY c.numeroCuenta",
                Cuenta.class
            )
            .setParameter("id", idCliente)
            .getResultList();
        } finally {
            em.close();
        }
    }

    public String procesarPago(Long idCliente, Long idCuentaOrigen, String tokenQR,
                               BigDecimal importe, String claveIdempotencia) {
        validarImporte(importe);                                         // RN08
        if (idCliente == null || idCuentaOrigen == null
                || tokenQR == null || claveIdempotencia == null) {
            throw new IllegalArgumentException("Datos del pago incompletos");
        }

        EntityManager em = JpaUtil.getEntityManager();
        try {
            em.getTransaction().begin();

            // 1. RN11: no procesar dos veces la misma solicitud.
            boolean yaProcesado = !em.createQuery(
                    "SELECT p.idPago FROM Pago p WHERE p.claveIdempotencia = :clave", Long.class)
                .setParameter("clave", claveIdempotencia)
                .getResultList().isEmpty();
            if (yaProcesado) {
                throw new IllegalStateException("La solicitud ya fue procesada");
            }

            // 2. RN03/RN04: el QR existe, está activo y vigente.
            CodigoQR qr;
            try {
                qr = em.createQuery(
                        "SELECT q FROM CodigoQR q JOIN FETCH q.establecimiento " +
                        "WHERE q.token = :token", CodigoQR.class)
                    .setParameter("token", tokenQR)
                    .getSingleResult();
            } catch (NoResultException e) {
                throw new IllegalArgumentException("Código QR no encontrado");
            }
            if (!"ACTIVO".equals(qr.getEstado())) {
                throw new IllegalArgumentException("Código QR inactivo");
            }
            if (!qr.estaVigente()) {
                throw new IllegalArgumentException("Código QR expirado");
            }

            // RN02: el comercio está activo.
            Establecimiento comercio = qr.getEstablecimiento();
            if (!"ACTIVO".equals(comercio.getEstado())) {
                throw new IllegalArgumentException("Establecimiento inactivo");
            }

            Long idCuentaDestino = comercio.getCuentaReceptora().getIdCuenta();

            // 3. No pagar a la misma cuenta.
            if (idCuentaOrigen.equals(idCuentaDestino)) {
                throw new IllegalArgumentException("Las cuentas no pueden ser iguales");
            }

            // 4. Bloquear ambas cuentas en orden ascendente (evita deadlocks).
            Long primero = Math.min(idCuentaOrigen, idCuentaDestino);
            Long segundo = Math.max(idCuentaOrigen, idCuentaDestino);
            Cuenta cuentaPrimera = bloquear(em, primero);
            Cuenta cuentaSegunda = bloquear(em, segundo);

            Cuenta origen = idCuentaOrigen.equals(primero) ? cuentaPrimera : cuentaSegunda;
            Cuenta destino = idCuentaDestino.equals(primero) ? cuentaPrimera : cuentaSegunda;

            // 5. Validar cuentas.
            if (origen == null || destino == null) {
                throw new IllegalArgumentException("No se encontraron las cuentas");
            }
            if (!origen.getCliente().getIdCliente().equals(idCliente)) {     // RN05
                throw new SecurityException("La cuenta no pertenece al cliente");
            }
            if (!"ACTIVA".equals(origen.getEstado())                         // RN06
                    || !"ACTIVA".equals(destino.getEstado())) {              // RN07
                throw new IllegalArgumentException("Alguna cuenta está inactiva");
            }

            // 6. RN10: monedas.
            if (!origen.getMoneda().equals(destino.getMoneda())) {
                throw new IllegalArgumentException("Las monedas no coinciden");
            }
            if (!"USD".equals(origen.getMoneda())) {
                throw new IllegalArgumentException("Moneda no habilitada para este pago");
            }

            // 7. RN09: saldo suficiente.
            if (origen.getSaldo().compareTo(importe) < 0) {
                throw new IllegalArgumentException("Saldo insuficiente");
            }

            // 8. Calcular saldos.
            BigDecimal saldoOrigen = origen.getSaldo().subtract(importe);
            BigDecimal saldoDestino = destino.getSaldo().add(importe);
            origen.setSaldo(saldoOrigen);
            destino.setSaldo(saldoDestino);

            // 9-10. Registrar el pago con una referencia única.
            String referencia = "EB-" + UUID.randomUUID();

            Pago pago = new Pago();
            pago.setReferencia(referencia);
            pago.setCliente(em.getReference(Cliente.class, idCliente));
            pago.setCuentaOrigen(origen);
            pago.setEstablecimiento(comercio);
            pago.setCodigoQR(qr);
            pago.setImporte(importe);
            pago.setMoneda(origen.getMoneda());
            pago.setEstado("CONFIRMADO");
            pago.setClaveIdempotencia(claveIdempotencia);
            pago.setFechaPago(LocalDateTime.now());
            em.persist(pago);

            // 11. Débito al cliente.
            Movimiento debito = new Movimiento();
            debito.setCuenta(origen);
            debito.setTipo("PAGO_QR_SALIDA");
            debito.setValor(importe);
            debito.setDescripcion("Pago QR a " + comercio.getNombre());
            debito.setSaldoResultante(saldoOrigen);
            em.persist(debito);

            // 12. Crédito al comercio.
            Movimiento credito = new Movimiento();
            credito.setCuenta(destino);
            credito.setTipo("PAGO_QR_ENTRADA");
            credito.setValor(importe);
            credito.setDescripcion("Pago recibido: " + referencia);
            credito.setSaldoResultante(saldoDestino);
            em.persist(credito);

            // 13. RN12: débito y crédito se confirman juntos (o ninguno).
            em.getTransaction().commit();
            return referencia;

        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            // Dos solicitudes simultáneas con la misma clave: la restricción UNIQUE
            // de MySQL rechaza la segunda. Se informa como "ya procesada".
            if (esViolacionDeUnicidad(e)) {
                throw new IllegalStateException("La solicitud ya fue procesada", e);
            }
            throw e;
        } finally {
            em.close();
        }
    }

    /**
     * Bloquea la fila con SELECT ... FOR UPDATE y recarga su estado.
     *
     * El código del taller usa em.find(..., PESSIMISTIC_WRITE), pero si la cuenta ya
     * estaba cargada en el EntityManager (p. ej. la cuenta receptora del comercio),
     * Hibernate bloquea la fila sin volver a leer el saldo, y dos pagos simultáneos
     * podrían pisarse. refresh(..., PESSIMISTIC_WRITE) siempre relee el saldo bloqueado.
     */
    private Cuenta bloquear(EntityManager em, Long idCuenta) {
        Cuenta cuenta = em.find(Cuenta.class, idCuenta);
        if (cuenta != null) {
            em.refresh(cuenta, LockModeType.PESSIMISTIC_WRITE);
        }
        return cuenta;
    }

    private boolean esViolacionDeUnicidad(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof org.hibernate.exception.ConstraintViolationException) {
                return true;
            }
        }
        return false;
    }

    /** Máximo que cabe en DECIMAL(15,2). */
    private static final BigDecimal IMPORTE_MAXIMO = new BigDecimal("9999999999999.99");

    private void validarImporte(BigDecimal importe) {
        if (importe == null
                || importe.compareTo(BigDecimal.ZERO) <= 0
                || importe.compareTo(IMPORTE_MAXIMO) > 0
                || importe.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Importe inválido");
        }
    }
}
