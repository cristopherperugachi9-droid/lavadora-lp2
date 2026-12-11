package edu.uio.cine.pelicula.service;

import edu.uio.cine.comun.Pagina;
import edu.uio.cine.pelicula.dto.PeliculaRequest;
import edu.uio.cine.pelicula.dto.PeliculaResponse;
import edu.uio.cine.pelicula.model.Pelicula;

/**
 * Reglas de negocio de las películas. La usan el controller REST y el endpoint SOAP:
 * las dos entradas pasan por las mismas reglas, no se duplican.
 */
public interface PeliculaService {

    Pagina<PeliculaResponse> listar(String texto, String genero, int pagina, int tamano);

    PeliculaResponse buscarPorId(long id);

    PeliculaResponse buscarPorCodigo(String codigo);

    PeliculaResponse crear(PeliculaRequest datos, Pelicula.Origen origen);

    PeliculaResponse actualizar(long id, PeliculaRequest datos);

    void eliminar(long id);
}
