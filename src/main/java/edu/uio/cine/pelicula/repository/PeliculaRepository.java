package edu.uio.cine.pelicula.repository;

import edu.uio.cine.pelicula.model.Pelicula;

import java.util.List;
import java.util.Optional;

public interface PeliculaRepository {

    /** Página filtrada por texto (título, código o director) y género; ambos opcionales. */
    List<Pelicula> buscar(String texto, String genero, int desde, int cantidad);

    long contar(String texto, String genero);

    Optional<Pelicula> buscarPorId(long id);

    Optional<Pelicula> buscarPorCodigo(String codigo);

    boolean existeCodigo(String codigo, Long excluirId);

    /** Inserta y devuelve la película con su id y fecha de creación. */
    Pelicula insertar(Pelicula pelicula);

    void actualizar(Pelicula pelicula);

    boolean eliminar(long id);

    boolean tieneReservas(long id);
}
