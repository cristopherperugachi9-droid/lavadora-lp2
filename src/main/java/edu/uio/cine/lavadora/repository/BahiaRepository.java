package edu.uio.cine.lavadora.repository;

import edu.uio.cine.lavadora.model.Bahia;

import java.util.List;
import java.util.Optional;

public interface BahiaRepository {

    List<Bahia> listar();

    /**
     * Busca la bahía y bloquea su fila (SELECT … FOR UPDATE) hasta que termine la transacción.
     * Otra petición que quiera la misma bahía espera aquí su turno.
     */
    Optional<Bahia> buscarYBloquear(long id);
}
