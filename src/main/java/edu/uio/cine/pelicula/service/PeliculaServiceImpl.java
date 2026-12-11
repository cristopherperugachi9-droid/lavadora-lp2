package edu.uio.cine.pelicula.service;

import edu.uio.cine.director.repository.DirectorRepository;
import edu.uio.cine.comun.ConflictoException;
import edu.uio.cine.comun.Pagina;
import edu.uio.cine.comun.RecursoNoEncontradoException;
import edu.uio.cine.comun.ValidacionException;
import edu.uio.cine.pelicula.dto.PeliculaRequest;
import edu.uio.cine.pelicula.dto.PeliculaResponse;
import edu.uio.cine.pelicula.model.Pelicula;
import edu.uio.cine.pelicula.repository.PeliculaRepository;
import edu.uio.cine.validacion.CodigoUtil;
import org.springframework.stereotype.Service;

import java.math.RoundingMode;
import java.time.Year;
import java.util.Locale;

@Service
public class PeliculaServiceImpl implements PeliculaService {

    private static final int TAMANO_MAXIMO = 100;

    private final PeliculaRepository peliculas;
    private final DirectorRepository directores;

    public PeliculaServiceImpl(PeliculaRepository peliculas, DirectorRepository directores) {
        this.peliculas = peliculas;
        this.directores = directores;
    }

    @Override
    public Pagina<PeliculaResponse> listar(String texto, String genero, int pagina, int tamano) {
        if (pagina < 0) {
            throw new ValidacionException("pagina", "La página no puede ser negativa.");
        }
        if (tamano < 1 || tamano > TAMANO_MAXIMO) {
            throw new ValidacionException("tamano", "El tamaño de página debe estar entre 1 y " + TAMANO_MAXIMO + ".");
        }
        String t = texto == null || texto.isBlank() ? null : texto.trim();
        String g = genero == null || genero.isBlank() ? null : genero.trim().toUpperCase(Locale.ROOT);
        var contenido = peliculas.buscar(t, g, pagina * tamano, tamano).stream().map(PeliculaResponse::de).toList();
        return new Pagina<>(contenido, peliculas.contar(t, g));
    }

    @Override
    public PeliculaResponse buscarPorId(long id) {
        return PeliculaResponse.de(obtener(id));
    }

    @Override
    public PeliculaResponse buscarPorCodigo(String codigo) {
        String limpio = CodigoUtil.normalizar(codigo);
        String motivo = CodigoUtil.motivoInvalido(limpio);
        if (motivo != null) {
            throw new ValidacionException("codigo", motivo);
        }
        return peliculas.buscarPorCodigo(limpio).map(PeliculaResponse::de)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe una película con código " + limpio + "."));
    }

    @Override
    public PeliculaResponse crear(PeliculaRequest datos, Pelicula.Origen origen) {
        String codigo = CodigoUtil.normalizar(datos.codigo());
        validarReglas(datos);
        if (peliculas.existeCodigo(codigo, null)) {
            throw new ConflictoException("codigo", "Ya existe una película con ese código.");
        }
        // Una película nueva tiene todos sus boletos disponibles.
        Pelicula nuevo = new Pelicula(null, codigo, datos.titulo().trim(), datos.directorId(), null, datos.anioEstreno(),
                datos.genero(), datos.precioEntrada().setScale(2, RoundingMode.HALF_UP),
                datos.boletosTotal(), datos.boletosTotal(), origen, null);
        return PeliculaResponse.de(peliculas.insertar(nuevo));
    }

    @Override
    public PeliculaResponse actualizar(long id, PeliculaRequest datos) {
        Pelicula actual = obtener(id);
        String codigo = CodigoUtil.normalizar(datos.codigo());
        validarReglas(datos);
        if (peliculas.existeCodigo(codigo, id)) {
            throw new ConflictoException("codigo", "Ya existe otra película con ese código.");
        }
        // Los boletos reservados no cambian: si el total sube o baja, los disponibles se mueven igual.
        int reservados = actual.boletosTotal() - actual.boletosDisponibles();
        if (datos.boletosTotal() < reservados) {
            throw new ConflictoException("boletosTotal",
                    "Hay " + reservados + " boletos reservados: el total no puede ser menor.");
        }
        Pelicula editado = new Pelicula(id, codigo, datos.titulo().trim(), datos.directorId(), null, datos.anioEstreno(),
                datos.genero(), datos.precioEntrada().setScale(2, RoundingMode.HALF_UP),
                datos.boletosTotal(), datos.boletosTotal() - reservados, actual.origen(), actual.creadoEn());
        peliculas.actualizar(editado);
        return PeliculaResponse.de(obtener(id));
    }

    @Override
    public void eliminar(long id) {
        obtener(id);
        if (peliculas.tieneReservas(id)) {
            throw new ConflictoException("No se puede eliminar: la película tiene reservas registradas.");
        }
        peliculas.eliminar(id);
    }

    /** Reglas que dependen de otros datos y por eso no caben en una anotación del DTO. */
    private void validarReglas(PeliculaRequest datos) {
        if (directores.buscarPorId(datos.directorId()).isEmpty()) {
            throw new ValidacionException("directorId", "El director elegido no existe.");
        }
        int anioActual = Year.now().getValue();
        if (datos.anioEstreno() > anioActual) {
            throw new ValidacionException("anioEstreno", "El año no puede ser posterior a " + anioActual + ".");
        }
    }

    private Pelicula obtener(long id) {
        return peliculas.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe una película con id " + id + "."));
    }
}
