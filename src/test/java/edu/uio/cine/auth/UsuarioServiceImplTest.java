package edu.uio.cine.auth;

import edu.uio.cine.auth.dto.UsuarioRequest;
import edu.uio.cine.auth.dto.UsuarioResponse;
import edu.uio.cine.auth.model.Usuario;
import edu.uio.cine.auth.repository.UsuarioRepository;
import edu.uio.cine.auth.service.UsuarioServiceImpl;
import edu.uio.cine.comun.AccesoDenegadoException;
import edu.uio.cine.comun.ConflictoException;
import edu.uio.cine.seguridad.PasswordHasher;
import edu.uio.cine.seguridad.UsuarioAutenticado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsuarioServiceImplTest {

    private static final UsuarioAutenticado ADMIN = new UsuarioAutenticado(1, "admin", "Administrador", "ADMIN");
    private static final UsuarioAutenticado TAQUILLERO = new UsuarioAutenticado(2, "ana", "Ana", "TAQUILLERO");

    private UsuariosEnMemoria repo;
    private UsuarioServiceImpl service;

    @BeforeEach
    void preparar() {
        repo = new UsuariosEnMemoria();
        service = new UsuarioServiceImpl(repo, new PasswordHasher());
    }

    private static UsuarioRequest datos(String cedula, String username) {
        return new UsuarioRequest(cedula, "Carla Mora", username, "Clave2026", "TAQUILLERO");
    }

    @Test
    void elAdministradorRegistraYLaClaveNoSeGuardaEnTextoPlano() {
        UsuarioResponse creado = service.registrar(datos("1704567898", "CMora"), ADMIN);
        assertEquals("cmora", creado.username());
        assertTrue(creado.activo());
        assertNotEquals("Clave2026", repo.datos.get(0).passwordHash());
    }

    @Test
    void unTaquilleroNoPuedeRegistrarUsuarios() {
        assertThrows(AccesoDenegadoException.class, () -> service.registrar(datos("1704567898", "cmora"), TAQUILLERO));
        assertThrows(AccesoDenegadoException.class, () -> service.listar(TAQUILLERO));
    }

    @Test
    void cedulaOUsuarioRepetidosSonConflictoEnSuCampo() {
        service.registrar(datos("1704567898", "cmora"), ADMIN);
        ConflictoException cedula = assertThrows(ConflictoException.class,
                () -> service.registrar(datos("1704567898", "otro"), ADMIN));
        assertEquals(Set.of("cedula"), cedula.getErrores().keySet());
        ConflictoException usuario = assertThrows(ConflictoException.class,
                () -> service.registrar(datos("0912345675", "cmora"), ADMIN));
        assertEquals(Set.of("username"), usuario.getErrores().keySet());
    }

    static class UsuariosEnMemoria implements UsuarioRepository {
        final List<Usuario> datos = new ArrayList<>();

        @Override
        public Optional<Usuario> buscarPorUsername(String username) {
            return datos.stream().filter(u -> u.username().equals(username)).findFirst();
        }

        @Override
        public Optional<Usuario> buscarPorId(long id) {
            return datos.stream().filter(u -> u.id() == id).findFirst();
        }

        @Override
        public List<Usuario> listar() {
            return datos;
        }

        @Override
        public boolean existeUsername(String username) {
            return buscarPorUsername(username).isPresent();
        }

        @Override
        public boolean existeCedula(String cedula) {
            return datos.stream().anyMatch(u -> u.cedula().equals(cedula));
        }

        @Override
        public Usuario guardar(Usuario u) {
            Usuario g = new Usuario((long) datos.size() + 10, u.cedula(), u.username(), u.nombre(), u.passwordHash(),
                    u.rol(), u.activo(), LocalDateTime.now());
            datos.add(g);
            return g;
        }

        @Override
        public void cambiarActivo(long id, boolean activo) {
        }

        @Override
        public void actualizarHash(long id, String passwordHash) {
            datos.replaceAll(u -> u.id() == id ? new Usuario(u.id(), u.cedula(), u.username(), u.nombre(), passwordHash,
                    u.rol(), u.activo(), u.creadoEn()) : u);
        }
    }
}
