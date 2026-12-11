package edu.uio.cine.pelicula;

import edu.uio.cine.director.dto.DirectorResponse;
import edu.uio.cine.director.model.Director;
import edu.uio.cine.director.repository.DirectorRepository;
import edu.uio.cine.comun.ConflictoException;
import edu.uio.cine.comun.RecursoNoEncontradoException;
import edu.uio.cine.comun.ValidacionException;
import edu.uio.cine.pelicula.dto.PeliculaRequest;
import edu.uio.cine.pelicula.dto.PeliculaResponse;
import edu.uio.cine.pelicula.model.Pelicula;
import edu.uio.cine.pelicula.repository.PeliculaRepository;
import edu.uio.cine.pelicula.service.PeliculaServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Reglas de negocio del Service con repositorios en memoria (sin base de datos). */
class PeliculaServiceImplTest {

    private PeliculasEnMemoria peliculas;
    private PeliculaServiceImpl service;

    @BeforeEach
    void preparar() {
        peliculas = new PeliculasEnMemoria();
        service = new PeliculaServiceImpl(peliculas, new DirectoresEnMemoria());
    }

    private static PeliculaRequest pelicula(String codigo, int boletos) {
        return new PeliculaRequest(codigo, "Título de prueba", 1L, 2000, "DRAMA", new BigDecimal("10.5"), boletos);
    }

    @Test
    void crearNormalizaCodigoYDejaTodosLosBoletosDisponibles() {
        PeliculaResponse creado = service.crear(pelicula("978-0-307-47472-8", 4), Pelicula.Origen.CINE);
        assertEquals("9780307474728", creado.codigo());
        assertEquals(4, creado.boletosDisponibles());
        assertEquals(new BigDecimal("10.50"), creado.precioEntrada());
    }

    @Test
    void codigoRepetidoEsConflictoEnElCampoCodigo() {
        service.crear(pelicula("9780307474728", 1), Pelicula.Origen.CINE);
        ConflictoException e = assertThrows(ConflictoException.class,
                () -> service.crear(pelicula("9780307474728", 1), Pelicula.Origen.DISTRIBUIDORA));
        assertEquals(Set.of("codigo"), e.getErrores().keySet());
    }

    @Test
    void directorInexistenteEsErrorDeValidacion() {
        PeliculaRequest datos = new PeliculaRequest("9780307474728", "Título", 99L, 2000, "DRAMA", BigDecimal.ONE, 1);
        ValidacionException e = assertThrows(ValidacionException.class, () -> service.crear(datos, Pelicula.Origen.CINE));
        assertEquals(Set.of("directorId"), e.getErrores().keySet());
    }

    @Test
    void anioFuturoNoSeAcepta() {
        int futuro = Year.now().getValue() + 1;
        PeliculaRequest datos = new PeliculaRequest("9780307474728", "Título", 1L, futuro, "DRAMA", BigDecimal.ONE, 1);
        assertThrows(ValidacionException.class, () -> service.crear(datos, Pelicula.Origen.CINE));
    }

    @Test
    void actualizarConservaLosBoletosReservados() {
        PeliculaResponse creado = service.crear(pelicula("9780307474728", 5), Pelicula.Origen.CINE);
        peliculas.reservar(creado.id(), 2); // 5 total, 3 disponibles
        PeliculaResponse editado = service.actualizar(creado.id(), pelicula("9780307474728", 8));
        assertEquals(6, editado.boletosDisponibles());
        ConflictoException e = assertThrows(ConflictoException.class,
                () -> service.actualizar(creado.id(), pelicula("9780307474728", 1)));
        assertEquals(Set.of("boletosTotal"), e.getErrores().keySet());
    }

    @Test
    void noSeEliminaUnPeliculaConReservas() {
        PeliculaResponse creado = service.crear(pelicula("9780307474728", 1), Pelicula.Origen.CINE);
        peliculas.conReservas.add(creado.id());
        assertThrows(ConflictoException.class, () -> service.eliminar(creado.id()));
        assertThrows(RecursoNoEncontradoException.class, () -> service.eliminar(999));
    }

    @Test
    void consultarPorCodigoValidaFormatoYExistencia() {
        assertThrows(ValidacionException.class, () -> service.buscarPorCodigo("123"));
        assertThrows(RecursoNoEncontradoException.class, () -> service.buscarPorCodigo("9780307474728"));
    }

    @Test
    void tamanoDePaginaFueraDeRango() {
        assertThrows(ValidacionException.class, () -> service.listar(null, null, 0, 0));
        assertThrows(ValidacionException.class, () -> service.listar(null, null, 0, 101));
    }

    // ------------------------------------------------------------- dobles de prueba

    static class DirectoresEnMemoria implements DirectorRepository {
        private final Map<Long, Director> datos = Map.of(1L, new Director(1L, "Guillermo del Toro", "Mexicana"));

        @Override
        public List<DirectorResponse> listarConTotales() {
            return List.of();
        }

        @Override
        public Optional<Director> buscarPorId(long id) {
            return Optional.ofNullable(datos.get(id));
        }

        @Override
        public Optional<Director> buscarPorNombre(String nombre) {
            return datos.values().stream().filter(a -> a.nombre().equalsIgnoreCase(nombre)).findFirst();
        }

        @Override
        public Director guardar(Director director) {
            throw new UnsupportedOperationException();
        }
    }

    static class PeliculasEnMemoria implements PeliculaRepository {
        private final Map<Long, Pelicula> datos = new TreeMap<>();
        final Set<Long> conReservas = new HashSet<>();
        private long siguiente = 1;

        void reservar(long id, int cantidad) {
            Pelicula l = datos.get(id);
            datos.put(id, new Pelicula(l.id(), l.codigo(), l.titulo(), l.directorId(), l.directorNombre(), l.anioEstreno(),
                    l.genero(), l.precioEntrada(), l.boletosTotal(), l.boletosDisponibles() - cantidad,
                    l.origen(), l.creadoEn()));
        }

        @Override
        public List<Pelicula> buscar(String texto, String genero, int desde, int cantidad) {
            return new ArrayList<>(datos.values()).stream().skip(desde).limit(cantidad).toList();
        }

        @Override
        public long contar(String texto, String genero) {
            return datos.size();
        }

        @Override
        public Optional<Pelicula> buscarPorId(long id) {
            return Optional.ofNullable(datos.get(id));
        }

        @Override
        public Optional<Pelicula> buscarPorCodigo(String codigo) {
            return datos.values().stream().filter(l -> l.codigo().equals(codigo)).findFirst();
        }

        @Override
        public boolean existeCodigo(String codigo, Long excluirId) {
            return datos.values().stream().anyMatch(l -> l.codigo().equals(codigo) && !Objects.equals(l.id(), excluirId));
        }

        @Override
        public Pelicula insertar(Pelicula l) {
            long id = siguiente++;
            Pelicula guardado = new Pelicula(id, l.codigo(), l.titulo(), l.directorId(), "Director", l.anioEstreno(), l.genero(),
                    l.precioEntrada(), l.boletosTotal(), l.boletosDisponibles(), l.origen(), LocalDateTime.now());
            datos.put(id, guardado);
            return guardado;
        }

        @Override
        public void actualizar(Pelicula l) {
            datos.put(l.id(), l);
        }

        @Override
        public boolean eliminar(long id) {
            return datos.remove(id) != null;
        }

        @Override
        public boolean tieneReservas(long id) {
            return conReservas.contains(id);
        }
    }
}
