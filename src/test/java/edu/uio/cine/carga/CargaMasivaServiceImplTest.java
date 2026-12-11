package edu.uio.cine.carga;

import edu.uio.cine.director.service.DirectorService;
import edu.uio.cine.carga.dto.FilaCliente;
import edu.uio.cine.carga.dto.FilaPelicula;
import edu.uio.cine.carga.dto.ResultadoCarga;
import edu.uio.cine.carga.service.CargaMasivaServiceImpl;
import edu.uio.cine.comun.ConflictoException;
import edu.uio.cine.comun.ValidacionException;
import edu.uio.cine.cliente.dto.ClienteResponse;
import edu.uio.cine.cliente.service.ClienteService;
import edu.uio.cine.pelicula.service.PeliculaService;
import edu.uio.cine.reserva.service.ReservaService;
import edu.uio.cine.auth.service.UsuarioService;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CargaMasivaServiceImplTest {

    private static ValidatorFactory fabrica;

    @BeforeAll
    static void abrir() {
        fabrica = Validation.buildDefaultValidatorFactory();
    }

    @AfterAll
    static void cerrar() {
        fabrica.close();
    }

    @Test
    void clientesBuenosYMalosSeInformanPorFilaConSuColumna() {
        ClienteService clientes = mock(ClienteService.class);
        ClienteResponse creado = mock(ClienteResponse.class);
        when(creado.id()).thenReturn(10L);
        when(clientes.crear(any()))
                .thenReturn(creado)
                .thenThrow(new ConflictoException("cedula", "Ya existe un cliente con esa cédula."));
        var service = new CargaMasivaServiceImpl(mock(PeliculaService.class), mock(DirectorService.class), clientes,
                mock(ReservaService.class), mock(UsuarioService.class), fabrica.getValidator());

        ResultadoCarga r = service.cargarClientes(List.of(
                new FilaCliente(2, "1706543210", "Rosa", "Benítez", "rosa@correo.ec", ""),
                new FilaCliente(3, "1713175071", "Lucía", "Repetida", "lucia@correo.ec", ""),
                new FilaCliente(4, "2301112229", "J0rge", "Números", "jorge@correo.ec", "")));

        assertEquals(1, r.correctas());
        assertEquals(2, r.errores());
        assertTrue(r.resultados().get(0).correcto());
        assertEquals("Ya existe un cliente con esa cédula.", r.resultados().get(1).mensaje());
        // El nombre del cliente se informa como "nombre" (no como "director", que es solo para películas).
        assertTrue(r.resultados().get(2).errores().containsKey("nombre"));
    }

    @Test
    void peliculaConTextoEnNumerosNoLlegaAlService() {
        PeliculaService peliculas = mock(PeliculaService.class);
        DirectorService directores = mock(DirectorService.class);
        var service = new CargaMasivaServiceImpl(peliculas, directores, mock(ClienteService.class),
                mock(ReservaService.class), mock(UsuarioService.class), fabrica.getValidator());

        ResultadoCarga r = service.cargarPeliculas(List.of(
                new FilaPelicula(5, "9788420412146", "Año en letras", "Director Dos", "Peruana", "dos mil", "DOCUMENTAL", "9.90", "2")));

        assertFalse(r.resultados().get(0).correcto());
        assertEquals("Debe ser un número entero.", r.resultados().get(0).errores().get("anioEstreno"));
        verifyNoInteractions(peliculas, directores);
    }

    @Test
    void taquilleroNoPuedeCargarUsuarios() {
        var service = new CargaMasivaServiceImpl(mock(PeliculaService.class), mock(DirectorService.class),
                mock(ClienteService.class), mock(ReservaService.class), mock(UsuarioService.class), fabrica.getValidator());
        var taquillero = new edu.uio.cine.seguridad.UsuarioAutenticado(2L, "taquilla", "Taquillero", "TAQUILLERO");
        assertThrows(edu.uio.cine.comun.AccesoDenegadoException.class, () -> service.cargarUsuarios(
                List.of(new edu.uio.cine.carga.dto.FilaUsuario(2, "1706543210", "Rosa Benítez", "rbenitez", "Clave2026", "")),
                taquillero));
    }

    @Test
    void lasFilasDeUnReservaSeGuardanJuntasYConElMismoResultado() {
        ClienteService clientes = mock(ClienteService.class);
        ClienteResponse cliente = mock(ClienteResponse.class);
        when(cliente.id()).thenReturn(3L);
        when(cliente.cedula()).thenReturn("1713175071");
        when(clientes.listar("1713175071")).thenReturn(List.of(cliente));
        PeliculaService peliculas = mock(PeliculaService.class);
        var pelicula = mock(edu.uio.cine.pelicula.dto.PeliculaResponse.class);
        when(pelicula.id()).thenReturn(1L);
        when(peliculas.buscarPorCodigo(any())).thenReturn(pelicula);
        ReservaService reservas = mock(ReservaService.class);
        var creado = mock(edu.uio.cine.reserva.dto.ReservaResponse.class);
        when(creado.id()).thenReturn(50L);
        when(reservas.registrar(any())).thenReturn(creado);
        var service = new CargaMasivaServiceImpl(peliculas, mock(DirectorService.class), clientes, reservas,
                mock(UsuarioService.class), fabrica.getValidator());
        String fecha = java.time.LocalDate.now().plusDays(7).toString();

        ResultadoCarga r = service.cargarReservas(List.of(
                new edu.uio.cine.carga.dto.FilaReserva(2, "P1", "1713175071", fecha, "9780307474728", "1"),
                new edu.uio.cine.carga.dto.FilaReserva(3, "P1", "1713175071", fecha, "9788497592208", "1"),
                new edu.uio.cine.carga.dto.FilaReserva(4, "P2", "9999999999", fecha, "9780307474728", "1")));

        assertEquals(3, r.recibidas());
        assertEquals(2, r.correctas());
        assertEquals(50L, r.resultados().get(1).id()); // las dos filas de P1 son el misma reserva
        assertTrue(r.resultados().get(2).errores().containsKey("cedulaCliente"));
        org.mockito.Mockito.verify(reservas, org.mockito.Mockito.times(1)).registrar(any());
    }

    @Test
    void loteVacioOMuyGrandeEsInvalido() {
        var service = new CargaMasivaServiceImpl(mock(PeliculaService.class), mock(DirectorService.class),
                mock(ClienteService.class), mock(ReservaService.class), mock(UsuarioService.class), fabrica.getValidator());
        assertThrows(ValidacionException.class, () -> service.cargarClientes(List.of()));
        List<FilaCliente> grande = new ArrayList<>(Collections.nCopies(501,
                new FilaCliente(1, "1706543210", "Rosa", "Benítez", "rosa@correo.ec", "")));
        assertThrows(ValidacionException.class, () -> service.cargarClientes(grande));
    }
}
