package edu.uio.cine.carga.service;

import edu.uio.cine.director.dto.DirectorRequest;
import edu.uio.cine.director.model.Director;
import edu.uio.cine.director.service.DirectorService;
import edu.uio.cine.auth.dto.UsuarioRequest;
import edu.uio.cine.auth.model.Usuario;
import edu.uio.cine.auth.service.UsuarioService;
import edu.uio.cine.carga.dto.FilaDirector;
import edu.uio.cine.carga.dto.FilaCliente;
import edu.uio.cine.carga.dto.FilaPelicula;
import edu.uio.cine.carga.dto.FilaReserva;
import edu.uio.cine.carga.dto.FilaUsuario;
import edu.uio.cine.carga.dto.ResultadoCarga;
import edu.uio.cine.comun.AccesoDatosException;
import edu.uio.cine.comun.AccesoDenegadoException;
import edu.uio.cine.comun.ConflictoException;
import edu.uio.cine.comun.RecursoNoEncontradoException;
import edu.uio.cine.comun.ValidacionException;
import edu.uio.cine.cliente.dto.ClienteRequest;
import edu.uio.cine.cliente.dto.ClienteResponse;
import edu.uio.cine.cliente.service.ClienteService;
import edu.uio.cine.pelicula.dto.PeliculaRequest;
import edu.uio.cine.pelicula.model.Pelicula;
import edu.uio.cine.pelicula.service.PeliculaService;
import edu.uio.cine.reserva.dto.ReservaRequest;
import edu.uio.cine.reserva.service.ReservaService;
import edu.uio.cine.seguridad.UsuarioAutenticado;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * No tiene reglas propias: cada fila se convierte al mismo Request que usa el formulario, se valida con el
 * mismo Bean Validation y se guarda con el mismo Service. Una fila mala no detiene a las demás.
 */
@Service
public class CargaMasivaServiceImpl implements CargaMasivaService {

    private static final Logger log = LoggerFactory.getLogger(CargaMasivaServiceImpl.class);

    /** Nombre del campo en el DTO → nombre de la columna del CSV, para que el mensaje se entienda. */
    private static final Map<String, String> COLUMNA = Map.of(
            "directorId", "director",
            "boletosTotal", "boletos",
            "nombre", "director",
            "nacionalidad", "nacionalidadDirector");

    private final PeliculaService peliculaService;
    private final DirectorService directorService;
    private final ClienteService clienteService;
    private final ReservaService reservaService;
    private final UsuarioService usuarioService;
    private final Validator validator;

    public CargaMasivaServiceImpl(PeliculaService peliculaService, DirectorService directorService,
                                  ClienteService clienteService, ReservaService reservaService,
                                  UsuarioService usuarioService, Validator validator) {
        this.reservaService = reservaService;
        this.usuarioService = usuarioService;
        this.peliculaService = peliculaService;
        this.directorService = directorService;
        this.clienteService = clienteService;
        this.validator = validator;
    }

    @Override
    public ResultadoCarga cargarDirectores(List<FilaDirector> filas) {
        return procesar(filas, FilaDirector::fila, this::guardarDirector);
    }

    @Override
    public ResultadoCarga cargarUsuarios(List<FilaUsuario> filas, UsuarioAutenticado quien) {
        // Se revisa una vez para todo el lote: un taquillero recibe 403, no 500 filas rechazadas.
        if (quien == null || !Usuario.ADMIN.equals(quien.rol())) {
            throw new AccesoDenegadoException("Solo un administrador puede cargar usuarios.");
        }
        return procesar(filas, FilaUsuario::fila, f -> guardarUsuario(f, quien));
    }

    @Override
    public ResultadoCarga cargarReservas(List<FilaReserva> filas) {
        validarLote(filas);
        long inicio = System.nanoTime();
        // Filas con el mismo código = una reserva. LinkedHashMap conserva el orden del archivo.
        Map<String, List<FilaReserva>> grupos = new LinkedHashMap<>();
        for (FilaReserva f : filas) {
            String codigo = vacio(f.codigo()) ? "línea " + f.fila() : f.codigo().trim();
            grupos.computeIfAbsent(codigo, c -> new ArrayList<>()).add(f);
        }
        List<ResultadoCarga.Fila> resultados = new ArrayList<>(filas.size());
        for (List<FilaReserva> grupo : grupos.values()) {
            ResultadoCarga.Fila r = intentar(grupo.get(0).fila(), () -> guardarReserva(grupo));
            // La reserva se guarda o se rechaza completo: todas sus filas llevan el mismo resultado.
            for (FilaReserva f : grupo) {
                resultados.add(new ResultadoCarga.Fila(f.fila(), r.correcto(), r.id(), r.mensaje(), r.errores()));
            }
        }
        return ResultadoCarga.de(resultados, inicio);
    }

    @Override
    public ResultadoCarga cargarPeliculas(List<FilaPelicula> filas) {
        return procesar(filas, FilaPelicula::fila, this::guardarPelicula);
    }

    @Override
    public ResultadoCarga cargarClientes(List<FilaCliente> filas) {
        return procesar(filas, FilaCliente::fila, this::guardarCliente);
    }

    private <T> ResultadoCarga procesar(List<T> filas, Function<T, Integer> numero, Function<T, Long> guardar) {
        validarLote(filas);
        long inicio = System.nanoTime();
        List<ResultadoCarga.Fila> resultados = new ArrayList<>(filas.size());
        for (T fila : filas) {
            resultados.add(intentar(numero.apply(fila), () -> guardar.apply(fila)));
        }
        return ResultadoCarga.de(resultados, inicio);
    }

    private static void validarLote(List<?> filas) {
        if (filas == null || filas.isEmpty()) {
            throw new ValidacionException("filas", "El lote no trae filas.");
        }
        if (filas.size() > MAXIMO_POR_LOTE) {
            throw new ValidacionException("filas", "Máximo " + MAXIMO_POR_LOTE + " filas por lote.");
        }
    }

    /** Ejecuta el guardado de una fila (o grupo) y convierte cualquier error en un resultado de esa fila. */
    private static ResultadoCarga.Fila intentar(int n, Supplier<Long> guardar) {
        try {
            return ResultadoCarga.Fila.ok(n, guardar.get());
        } catch (ValidacionException e) {
            return ResultadoCarga.Fila.error(n, resumen(e.getErrores()), e.getErrores());
        } catch (ConflictoException e) {
            return ResultadoCarga.Fila.error(n, e.getMessage(), e.getErrores());
        } catch (RecursoNoEncontradoException e) {
            return ResultadoCarga.Fila.error(n, e.getMessage(), Map.of());
        } catch (AccesoDatosException e) {
            log.error("Carga CSV: no se pudo guardar la fila {}", n, e);
            return ResultadoCarga.Fila.error(n, "No se pudo guardar en la base de datos.", Map.of());
        } catch (RuntimeException e) {
            log.error("Carga CSV: error inesperado en la fila {}", n, e);
            return ResultadoCarga.Fila.error(n, "Error inesperado al guardar la fila.", Map.of());
        }
    }

    private Long guardarDirector(FilaDirector f) {
        DirectorRequest datos = new DirectorRequest(recortar(f.nombre()), recortar(f.nacionalidad()));
        Map<String, String> errores = new LinkedHashMap<>();
        agregar(errores, validator.validate(datos), Map.of());
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }
        return directorService.crear(datos).id(); // 409 si el director ya existe
    }

    private Long guardarUsuario(FilaUsuario f, UsuarioAutenticado quien) {
        String rol = vacio(f.rol()) ? Usuario.TAQUILLERO : f.rol().trim().toUpperCase(Locale.ROOT);
        UsuarioRequest datos = new UsuarioRequest(recortar(f.cedula()), recortar(f.nombre()), recortar(f.username()),
                f.password() == null ? null : f.password(), rol);
        Map<String, String> errores = new LinkedHashMap<>();
        agregar(errores, validator.validate(datos), Map.of());
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }
        return usuarioService.registrar(datos, quien).id();
    }

    /** Una reserva con todas sus filas: resuelve cliente (cédula) y películas (código) y llama al mismo ReservaService. */
    private Long guardarReserva(List<FilaReserva> grupo) {
        FilaReserva primera = grupo.get(0);
        Map<String, String> errores = new LinkedHashMap<>();
        String cedula = recortar(primera.cedulaCliente());
        String fechaTxt = recortar(primera.fechaFuncion());
        for (FilaReserva f : grupo) {
            if (!java.util.Objects.equals(cedula, recortar(f.cedulaCliente()))
                    || !java.util.Objects.equals(fechaTxt, recortar(f.fechaFuncion()))) {
                throw new ValidacionException("codigo",
                        "Las filas de la reserva " + primera.codigo() + " deben tener la misma cédula y la misma fecha.");
            }
        }

        // Cliente por cédula.
        Long clienteId = null;
        if (vacio(cedula)) {
            errores.put("cedulaCliente", "La cédula del cliente es obligatoria.");
        } else {
            clienteId = clienteService.listar(cedula).stream()
                    .filter(l -> cedula.equals(l.cedula())).map(ClienteResponse::id).findFirst().orElse(null);
            if (clienteId == null) {
                errores.put("cedulaCliente", "No hay un cliente con la cédula " + cedula + ".");
            }
        }
        LocalDate fecha = fecha(fechaTxt, errores);

        // Peliculas por código.
        List<ReservaRequest.Detalle> detalles = new ArrayList<>();
        for (FilaReserva f : grupo) {
            Integer cantidad = entero(f.cantidad(), "cantidad", errores);
            if (vacio(f.codigoPelicula())) {
                errores.put("codigoPelicula", "El código de la película es obligatorio (línea " + f.fila() + ").");
                continue;
            }
            try {
                detalles.add(new ReservaRequest.Detalle(peliculaService.buscarPorCodigo(f.codigoPelicula().trim()).id(), cantidad));
            } catch (RecursoNoEncontradoException | ValidacionException e) {
                errores.putIfAbsent("codigoPelicula", "No hay una película con el código " + f.codigoPelicula().trim() + " (línea " + f.fila() + ").");
            }
        }
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }

        ReservaRequest datos = new ReservaRequest(clienteId, fecha, detalles);
        agregar(errores, validator.validate(datos), Map.of());
        if (!errores.isEmpty()) {
            throw new ValidacionException(enLineas(errores, grupo));
        }
        try {
            // Mismo Service que el formulario: inserta reserva + reserva_detalle y descuenta boletos
            // en una sola transacción (rollback si una película no alcanza).
            return reservaService.registrar(datos).id();
        } catch (ValidacionException e) {
            throw new ValidacionException(enLineas(e.getErrores(), grupo));
        } catch (ConflictoException e) {
            Map<String, String> enLinea = enLineas(e.getErrores(), grupo);
            throw enLinea.isEmpty() ? e : new ConflictoException(enLinea.keySet().iterator().next(), e.getMessage());
        }
    }

    /** "detalles[1].cantidad" → "película 978… (línea 5)", para que se sepa qué fila del archivo falló. */
    private static Map<String, String> enLineas(Map<String, String> errores, List<FilaReserva> grupo) {
        Map<String, String> salida = new LinkedHashMap<>();
        errores.forEach((campo, msg) -> {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("^detalles\\[(\\d+)]").matcher(campo);
            if (m.find() && Integer.parseInt(m.group(1)) < grupo.size()) {
                FilaReserva f = grupo.get(Integer.parseInt(m.group(1)));
                salida.put("película " + f.codigoPelicula().trim() + " (línea " + f.fila() + ")", msg);
            } else {
                salida.put(campo.equals("clienteId") ? "cedulaCliente" : campo, msg);
            }
        });
        return salida;
    }

    private static LocalDate fecha(String texto, Map<String, String> errores) {
        if (vacio(texto)) {
            errores.put("fechaFuncion", "La fecha de la función es obligatoria.");
            return null;
        }
        for (DateTimeFormatter formato : List.of(DateTimeFormatter.ISO_LOCAL_DATE, DateTimeFormatter.ofPattern("dd/MM/yyyy"))) {
            try {
                return LocalDate.parse(texto.trim(), formato);
            } catch (DateTimeParseException ignorado) {
                // se prueba el siguiente formato
            }
        }
        errores.put("fechaFuncion", "Usa el formato AAAA-MM-DD (por ejemplo 2027-01-15) o DD/MM/AAAA.");
        return null;
    }

    /** Devuelve el id de la película creada o lanza ValidacionException / ConflictoException. */
    private Long guardarPelicula(FilaPelicula f) {
        Map<String, String> errores = new LinkedHashMap<>();
        // 1. Tipos: si el año dice "dos mil", el error va en esa columna.
        Integer anio = entero(f.anioEstreno(), "anioEstreno", errores);
        BigDecimal precio = decimal(f.precioEntrada(), "precioEntrada", errores);
        Integer boletos = entero(f.boletos(), "boletos", errores);

        // 2. Las mismas anotaciones que el formulario (DirectorRequest y PeliculaRequest).
        String nacionalidad = vacio(f.nacionalidadDirector()) ? "Desconocida" : f.nacionalidadDirector().trim();
        DirectorRequest director = new DirectorRequest(recortar(f.director()), nacionalidad);
        String genero = vacio(f.genero()) ? null : f.genero().trim().toUpperCase(Locale.ROOT);
        // directorId provisional: el director real se busca o crea solo si todo lo demás es válido.
        PeliculaRequest provisional = new PeliculaRequest(recortar(f.codigo()), recortar(f.titulo()), 1L, anio, genero,
                precio, boletos);
        agregar(errores, validator.validate(director), COLUMNA);
        agregar(errores, validator.validate(provisional), COLUMNA);
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }

        // 3. código repetido: se revisa antes de crear el director para no dejar directores sueltos.
        try {
            peliculaService.buscarPorCodigo(provisional.codigo());
            throw new ConflictoException("codigo", "Ya existe una película con ese código.");
        } catch (RecursoNoEncontradoException libre) {
            // Lo esperado: el código está libre.
        }

        // 4. Mismos Services que el formulario de películas.
        Director a = directorService.obtenerOCrear(director);
        PeliculaRequest definitivo = new PeliculaRequest(provisional.codigo(), provisional.titulo(), a.id(), anio, genero,
                precio, boletos);
        return peliculaService.crear(definitivo, Pelicula.Origen.CINE).id();
    }

    private Long guardarCliente(FilaCliente f) {
        String telefono = f.telefono() == null ? "" : f.telefono().trim();
        ClienteRequest datos = new ClienteRequest(recortar(f.cedula()), recortar(f.nombre()), recortar(f.apellido()),
                recortar(f.correo()), telefono);
        Map<String, String> errores = new LinkedHashMap<>();
        agregar(errores, validator.validate(datos), Map.of()); // en clientes el campo ya es la columna
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }
        return clienteService.crear(datos).id();
    }

    private static String resumen(Map<String, String> errores) {
        return errores.entrySet().stream().map(e -> e.getKey() + ": " + e.getValue())
                .collect(Collectors.joining("; "));
    }

    private static <T> void agregar(Map<String, String> errores, Set<ConstraintViolation<T>> violaciones,
                                    Map<String, String> columna) {
        for (ConstraintViolation<T> v : violaciones) {
            String campo = v.getPropertyPath().toString();
            // Si ya hubo un error de tipo en esa columna se conserva: es más preciso.
            errores.putIfAbsent(columna.getOrDefault(campo, campo), v.getMessage());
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
