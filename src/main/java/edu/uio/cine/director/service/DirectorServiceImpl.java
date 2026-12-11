package edu.uio.cine.director.service;

import edu.uio.cine.director.dto.DirectorRequest;
import edu.uio.cine.director.dto.DirectorResponse;
import edu.uio.cine.director.model.Director;
import edu.uio.cine.director.repository.DirectorRepository;
import edu.uio.cine.comun.ConflictoException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DirectorServiceImpl implements DirectorService {

    private final DirectorRepository directores;

    public DirectorServiceImpl(DirectorRepository directores) {
        this.directores = directores;
    }

    @Override
    public List<DirectorResponse> listar() {
        return directores.listarConTotales();
    }

    @Override
    public DirectorResponse crear(DirectorRequest datos) {
        String nombre = limpiar(datos.nombre());
        if (directores.buscarPorNombre(nombre).isPresent()) {
            throw new ConflictoException("nombre", "Ya existe un director con ese nombre.");
        }
        Director guardado = directores.guardar(new Director(null, nombre, limpiar(datos.nacionalidad())));
        return new DirectorResponse(guardado.id(), guardado.nombre(), guardado.nacionalidad(), 0);
    }

    @Override
    public Director obtenerOCrear(DirectorRequest datos) {
        String nombre = limpiar(datos.nombre());
        return directores.buscarPorNombre(nombre)
                .orElseGet(() -> directores.guardar(new Director(null, nombre, limpiar(datos.nacionalidad()))));
    }

    /** Quita espacios al inicio, al final y repetidos en medio. */
    private static String limpiar(String texto) {
        return texto.trim().replaceAll("\\s+", " ");
    }
}
