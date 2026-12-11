package edu.uio.cine.director.repository;

import edu.uio.cine.director.dto.DirectorResponse;
import edu.uio.cine.director.model.Director;

import java.util.List;
import java.util.Optional;

public interface DirectorRepository {

    /** Directores con cuántas películas tiene cada uno, ordenados por nombre. */
    List<DirectorResponse> listarConTotales();

    Optional<Director> buscarPorId(long id);

    /** Busca sin distinguir mayúsculas ni espacios sobrantes. */
    Optional<Director> buscarPorNombre(String nombre);

    Director guardar(Director director);
}
