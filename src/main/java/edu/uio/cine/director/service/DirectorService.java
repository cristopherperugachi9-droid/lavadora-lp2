package edu.uio.cine.director.service;

import edu.uio.cine.director.dto.DirectorRequest;
import edu.uio.cine.director.dto.DirectorResponse;
import edu.uio.cine.director.model.Director;

import java.util.List;

public interface DirectorService {

    List<DirectorResponse> listar();

    DirectorResponse crear(DirectorRequest datos);

    /**
     * Lo usa el SOAP: el sistema externo envía el director por nombre.
     * Si ya existe lo reutiliza; si no, lo crea con la nacionalidad recibida.
     */
    Director obtenerOCrear(DirectorRequest datos);
}
