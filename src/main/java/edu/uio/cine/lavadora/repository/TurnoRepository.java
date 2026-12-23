package edu.uio.cine.lavadora.repository;

import edu.uio.cine.lavadora.model.Turno;

import java.util.List;
import java.util.Optional;

public interface TurnoRepository {

    List<Turno> listar();

    Optional<Turno> buscarPorId(long id);

    Optional<Turno> buscarPorCodigo(String codigo);

    /** true si la bahía tiene un turno EN_PROCESO distinto de turnoId (null al crear). */
    boolean existeEnProceso(long bahiaId, Long turnoId);

    /** Inserta el turno y devuelve el id que generó PostgreSQL. */
    long insertar(Turno turno);

    void actualizar(Turno turno);

    /** Devuelve false si no había un turno con ese id. */
    boolean eliminar(long id);
}
