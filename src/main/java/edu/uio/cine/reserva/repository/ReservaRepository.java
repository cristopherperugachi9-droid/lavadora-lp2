package edu.uio.cine.reserva.repository;

import edu.uio.cine.reserva.dto.ReservaRequest;
import edu.uio.cine.reserva.dto.ReservaResponse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ReservaRepository {

    List<ReservaResponse> listar(String estado);

    Optional<ReservaResponse> buscarPorId(long id);

    int contarActivos(long clienteId);

    /**
     * En UNA transacción: inserta la reserva, sus detalles y descuenta los boletos.
     * Si una película no tiene boletos suficientes, deshace todo (rollback). Devuelve el id.
     */
    long registrar(ReservaRequest datos);

    /**
     * En UNA transacción: marca la reserva como cancelada con su recargo y repone los boletos.
     * Devuelve false si la reserva ya estaba cancelada.
     */
    boolean registrarCancelacion(long id, LocalDate fecha, BigDecimal recargo);
}
