package edu.uio.cine.lavadora;

import edu.uio.cine.comun.AccesoDenegadoException;
import edu.uio.cine.comun.ConflictoException;
import edu.uio.cine.comun.RecursoNoEncontradoException;
import edu.uio.cine.comun.ValidacionException;
import edu.uio.cine.lavadora.dto.TurnoRequest;
import edu.uio.cine.lavadora.dto.TurnoResponse;
import edu.uio.cine.lavadora.model.Bahia;
import edu.uio.cine.lavadora.model.EstadoTurno;
import edu.uio.cine.lavadora.model.Turno;
import edu.uio.cine.lavadora.repository.BahiaRepository;
import edu.uio.cine.lavadora.repository.TurnoRepository;
import edu.uio.cine.lavadora.service.TurnoServiceImpl;
import edu.uio.cine.seguridad.UsuarioAutenticado;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Reglas del Service con repositorios en memoria (sin base de datos). */
class TurnoServiceImplTest {

    private static final UsuarioAutenticado ADMIN = new UsuarioAutenticado(1, "admin", "Admin", "ADMIN");
    private static final UsuarioAutenticado TAQUILLERO = new UsuarioAutenticado(2, "caja", "Caja", "TAQUILLERO");

    private final TurnoServiceImpl service = new TurnoServiceImpl(new TurnosEnMemoria(), new BahiasEnMemoria());

    private static TurnoRequest turno(String codigo, String estado, long bahiaId) {
        return new TurnoRequest(codigo, "PBA-1234", "Ana Paz", LocalDateTime.of(2026, 12, 23, 9, 0), 30, estado, bahiaId);
    }

    @Test
    void crearDevuelveElNombreDeLaBahia() {
        TurnoResponse creado = service.crear(turno("LVD-0001", "EN_PROCESO", 1));
        assertEquals("Bahía 1", creado.bahiaNombre());
        assertEquals("EN_PROCESO", creado.estado());
    }

    @Test
    void segundoTurnoEnProcesoEnLaMismaBahiaEsConflicto() {
        service.crear(turno("LVD-0001", "EN_PROCESO", 1));
        ConflictoException e = assertThrows(ConflictoException.class,
                () -> service.crear(turno("LVD-0002", "EN_PROCESO", 1)));
        assertEquals(Set.of("bahiaId"), e.getErrores().keySet());
        assertEquals(1, service.listar().size());
    }

    @Test
    void seAceptanVariosTerminadosYUnoEnProcesoEnOtraBahia() {
        service.crear(turno("LVD-0001", "EN_PROCESO", 1));
        service.crear(turno("LVD-0002", "TERMINADO", 1));
        service.crear(turno("LVD-0003", "TERMINADO", 1));
        service.crear(turno("LVD-0004", "EN_PROCESO", 2));
        assertEquals(4, service.listar().size());
    }

    @Test
    void alTerminarElTurnoLaBahiaQuedaLibre() {
        long id = service.crear(turno("LVD-0001", "EN_PROCESO", 1)).id();
        service.actualizar(id, turno("LVD-0001", "TERMINADO", 1));
        assertEquals("EN_PROCESO", service.crear(turno("LVD-0002", "EN_PROCESO", 1)).estado());
    }

    @Test
    void editarUnTurnoNoChocaConsigoMismo() {
        long id = service.crear(turno("LVD-0001", "EN_PROCESO", 1)).id();
        assertEquals(id, service.actualizar(id, turno("LVD-0001", "EN_PROCESO", 1)).id());
    }

    @Test
    void editarHaciaUnaBahiaOcupadaEsConflicto() {
        service.crear(turno("LVD-0001", "EN_PROCESO", 1));
        long id = service.crear(turno("LVD-0002", "EN_PROCESO", 2)).id();
        assertThrows(ConflictoException.class, () -> service.actualizar(id, turno("LVD-0002", "EN_PROCESO", 1)));
    }

    @Test
    void codigoRepetidoEsConflictoEnElCampoCodigo() {
        service.crear(turno("LVD-0001", "TERMINADO", 1));
        ConflictoException e = assertThrows(ConflictoException.class,
                () -> service.crear(turno("LVD-0001", "TERMINADO", 2)));
        assertEquals(Set.of("codigo"), e.getErrores().keySet());
    }

    @Test
    void bahiaInexistenteEsErrorDeValidacion() {
        ValidacionException e = assertThrows(ValidacionException.class,
                () -> service.crear(turno("LVD-0001", "TERMINADO", 99)));
        assertEquals(Set.of("bahiaId"), e.getErrores().keySet());
    }

    @Test
    void soloElAdministradorElimina() {
        long id = service.crear(turno("LVD-0001", "TERMINADO", 1)).id();
        assertThrows(AccesoDenegadoException.class, () -> service.eliminar(id, TAQUILLERO));
        assertEquals(1, service.listar().size());
        service.eliminar(id, ADMIN);
        assertEquals(0, service.listar().size());
    }

    @Test
    void loQueNoExisteEsNoEncontrado() {
        assertThrows(RecursoNoEncontradoException.class, () -> service.buscarPorId(50));
        assertThrows(RecursoNoEncontradoException.class, () -> service.buscarPorCodigo("LVD-9999"));
        assertThrows(RecursoNoEncontradoException.class, () -> service.actualizar(50, turno("LVD-0001", "TERMINADO", 1)));
        assertThrows(RecursoNoEncontradoException.class, () -> service.eliminar(50, ADMIN));
    }

    private static class BahiasEnMemoria implements BahiaRepository {
        private final List<Bahia> filas = List.of(
                new Bahia(1L, "Bahía 1", new BigDecimal("6.00")), new Bahia(2L, "Bahía 2", new BigDecimal("12.50")));

        @Override
        public List<Bahia> listar() {
            return filas;
        }

        @Override
        public Optional<Bahia> buscarYBloquear(long id) {
            return filas.stream().filter(b -> b.id() == id).findFirst();
        }
    }

    private static class TurnosEnMemoria implements TurnoRepository {
        private final Map<Long, Turno> filas = new TreeMap<>();
        private long siguiente = 1;

        @Override
        public List<Turno> listar() {
            return List.copyOf(filas.values());
        }

        @Override
        public Optional<Turno> buscarPorId(long id) {
            return Optional.ofNullable(filas.get(id));
        }

        @Override
        public Optional<Turno> buscarPorCodigo(String codigo) {
            return filas.values().stream().filter(t -> t.codigo().equals(codigo)).findFirst();
        }

        @Override
        public boolean existeEnProceso(long bahiaId, Long turnoId) {
            return filas.values().stream().anyMatch(t -> t.bahia().id() == bahiaId
                    && t.estado() == EstadoTurno.EN_PROCESO && !t.id().equals(turnoId));
        }

        @Override
        public long insertar(Turno t) {
            long id = siguiente++;
            filas.put(id, new Turno(id, t.codigo(), t.placa(), t.clienteNombre(), t.fechaIngreso(), t.minutos(),
                    t.estado(), t.bahia()));
            return id;
        }

        @Override
        public void actualizar(Turno t) {
            filas.put(t.id(), t);
        }

        @Override
        public boolean eliminar(long id) {
            return filas.remove(id) != null;
        }
    }
}
