package edu.uio.cine.soap;

import edu.uio.cine.director.dto.DirectorRequest;
import edu.uio.cine.director.model.Director;
import edu.uio.cine.director.service.DirectorService;
import edu.uio.cine.comun.AccesoDatosException;
import edu.uio.cine.comun.ConflictoException;
import edu.uio.cine.comun.RecursoNoEncontradoException;
import edu.uio.cine.comun.ValidacionException;
import edu.uio.cine.pelicula.dto.PeliculaRequest;
import edu.uio.cine.pelicula.dto.PeliculaResponse;
import edu.uio.cine.pelicula.model.Pelicula;
import edu.uio.cine.pelicula.service.PeliculaService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Lo que hace el Cine cuando la Distribuidora consulta o registra por SOAP.
 * No tiene reglas propias: convierte el XML al mismo PeliculaRequest que usa REST, lo valida con el
 * mismo Bean Validation y llama al mismo PeliculaService. Solo traduce los errores a SOAP Fault.
 */
@Component
public class RegistroDistribuidora {

    private static final Logger log = LoggerFactory.getLogger(RegistroDistribuidora.class);

    /** Nombre del campo en el DTO → nombre del elemento en el XML del contrato. */
    private static final Map<String, String> CAMPO_XML = Map.of(
            "directorId", "director",
            "boletosTotal", "boletos",
            "nombre", "director",
            "nacionalidad", "nacionalidadDirector");

    private final PeliculaService peliculaService;
    private final DirectorService directorService;
    private final Validator validator;

    public RegistroDistribuidora(PeliculaService peliculaService, DirectorService directorService, Validator validator) {
        this.peliculaService = peliculaService;
        this.directorService = directorService;
        this.validator = validator;
    }

    /** consultarPelicula: busca por código y devuelve los datos reales de la película. */
    public PeliculaResponse consultar(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new SolicitudSoapInvalidaException("El código es obligatorio.", Map.of("codigo", "El código es obligatorio."));
        }
        try {
            return peliculaService.buscarPorCodigo(codigo);
        } catch (ValidacionException e) {
            throw new SolicitudSoapInvalidaException(e.getMessage(), e.getErrores());
        } catch (RecursoNoEncontradoException e) {
            throw new SolicitudSoapInvalidaException(e.getMessage(), Map.of("codigo", e.getMessage()));
        }
    }

    /** registrarPelicula: crea la película con origen DISTRIBUIDORA. Aparece enseguida en el front principal. */
    public PeliculaResponse registrar(PeliculaSoap datos) {
        Map<String, String> errores = new LinkedHashMap<>();

        // 1. Tipos: si viene "dos mil" en el año, se informa en ese campo.
        Integer anio = entero(datos.anioEstreno(), "anioEstreno", errores);
        BigDecimal precio = decimal(datos.precioEntrada(), "precioEntrada", errores);
        Integer boletos = entero(datos.boletos(), "boletos", errores);

        // 2. Las mismas anotaciones de Bean Validation que REST (DirectorRequest y PeliculaRequest).
        String nacionalidad = vacio(datos.nacionalidadDirector()) ? "Desconocida" : datos.nacionalidadDirector().trim();
        DirectorRequest director = new DirectorRequest(recortar(datos.director()), nacionalidad);
        String genero = vacio(datos.genero()) ? null : datos.genero().trim().toUpperCase(Locale.ROOT);
        // directorId provisional (1): el director real se resuelve después, solo si todo lo demás es válido.
        PeliculaRequest provisional = new PeliculaRequest(recortar(datos.codigo()), recortar(datos.titulo()), 1L, anio, genero,
                precio, boletos);
        agregar(errores, validator.validate(director));
        agregar(errores, validator.validate(provisional));
        if (!errores.isEmpty()) {
            throw invalida(errores);
        }

        // 3. código repetido: se revisa antes de crear el director para no dejar directores sueltos.
        try {
            peliculaService.buscarPorCodigo(provisional.codigo());
            throw invalida(Map.of("codigo", "Ya existe una película con ese código."));
        } catch (RecursoNoEncontradoException noExiste) {
            // Lo esperado: el código está libre.
        }

        // 4. Mismo Service que REST.
        try {
            Director a = directorService.obtenerOCrear(director);
            PeliculaRequest definitivo = new PeliculaRequest(provisional.codigo(), provisional.titulo(), a.id(), anio, genero,
                    precio, boletos);
            return peliculaService.crear(definitivo, Pelicula.Origen.DISTRIBUIDORA);
        } catch (ValidacionException e) {
            throw invalida(e.getErrores());
        } catch (ConflictoException e) {
            throw invalida(e.getErrores().isEmpty() ? Map.of("pelicula", e.getMessage()) : e.getErrores());
        }
    }

    public record ResultadoFila(int fila, boolean correcto, Long id, String mensaje) {
    }

    public record ResultadoCarga(List<ResultadoFila> resultados, double tiempoServidorMs) {
        public long correctos() {
            return resultados.stream().filter(ResultadoFila::correcto).count();
        }
    }

    /** cargarPeliculas: registra fila por fila; una fila mala no detiene a las demás. */
    public ResultadoCarga cargar(List<PeliculaSoap> filas) {
        long inicio = System.nanoTime();
        List<ResultadoFila> resultados = new ArrayList<>(filas.size());
        for (PeliculaSoap fila : filas) {
            try {
                PeliculaResponse creado = registrar(fila);
                resultados.add(new ResultadoFila(fila.fila(), true, creado.id(), null));
            } catch (SolicitudSoapInvalidaException e) {
                resultados.add(new ResultadoFila(fila.fila(), false, null, e.getMessage()));
            } catch (AccesoDatosException e) {
                log.error("Carga masiva: no se pudo guardar la fila {}", fila.fila(), e);
                resultados.add(new ResultadoFila(fila.fila(), false, null, "No se pudo guardar en la base de datos."));
            } catch (RuntimeException e) {
                log.error("Carga masiva: error inesperado en la fila {}", fila.fila(), e);
                resultados.add(new ResultadoFila(fila.fila(), false, null, "Error inesperado al guardar la fila."));
            }
        }
        return new ResultadoCarga(resultados, (System.nanoTime() - inicio) / 1_000_000.0);
    }

    private static SolicitudSoapInvalidaException invalida(Map<String, String> errores) {
        Map<String, String> enXml = new LinkedHashMap<>();
        errores.forEach((campo, msg) -> enXml.putIfAbsent(CAMPO_XML.getOrDefault(campo, campo), msg));
        String resumen = enXml.entrySet().stream().map(e -> e.getKey() + ": " + e.getValue())
                .collect(Collectors.joining("; "));
        return new SolicitudSoapInvalidaException("Datos inválidos. " + resumen, enXml);
    }

    private static <T> void agregar(Map<String, String> errores, java.util.Set<ConstraintViolation<T>> violaciones) {
        for (ConstraintViolation<T> v : violaciones) {
            String campo = v.getPropertyPath().toString();
            String enXml = CAMPO_XML.getOrDefault(campo, campo);
            // Si ya hubo un error de tipo en ese campo, se conserva (es más preciso).
            errores.putIfAbsent(enXml, v.getMessage());
        }
    }

    private static Integer entero(String texto, String campo, Map<String, String> errores) {
        if (vacio(texto)) {
            return null; // @NotNull del DTO dará el mensaje de obligatorio.
        }
        try {
            return Integer.valueOf(texto.trim());
        } catch (NumberFormatException e) {
            errores.put(campo, "Debe ser un número entero.");
            return null;
        }
    }

    private static BigDecimal decimal(String texto, String campo, Map<String, String> errores) {
        if (vacio(texto)) {
            return null;
        }
        try {
            return new BigDecimal(texto.trim());
        } catch (NumberFormatException e) {
            errores.put(campo, "Debe ser un número con punto decimal, por ejemplo 15.50.");
            return null;
        }
    }

    private static boolean vacio(String s) {
        return s == null || s.isBlank();
    }

    private static String recortar(String s) {
        return s == null ? null : s.trim();
    }
}
