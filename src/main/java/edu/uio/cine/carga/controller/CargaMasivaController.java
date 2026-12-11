package edu.uio.cine.carga.controller;

import edu.uio.cine.carga.dto.FilaDirector;
import edu.uio.cine.carga.dto.FilaCliente;
import edu.uio.cine.carga.dto.FilaPelicula;
import edu.uio.cine.carga.dto.FilaReserva;
import edu.uio.cine.carga.dto.FilaUsuario;
import edu.uio.cine.carga.dto.ResultadoCarga;
import edu.uio.cine.carga.service.CargaMasivaService;
import edu.uio.cine.seguridad.UsuarioAutenticado;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Carga masiva por CSV desde el front principal: un endpoint por cada tabla de la base.
 * El front lee el archivo y lo envía por lotes; cada lote responde 200 con el resultado de cada fila y el tiempo
 * del servidor (400 si el lote está vacío o pasa de 500 filas; 403 en usuarios si no eres administrador).
 */
@RestController
@RequestMapping("/api/v1/carga")
public class CargaMasivaController {

    private final CargaMasivaService service;

    public CargaMasivaController(CargaMasivaService service) {
        this.service = service;
    }

    /** Tabla director. */
    @PostMapping("/directores")
    public ResultadoCarga directores(@RequestBody List<FilaDirector> filas) {
        return service.cargarDirectores(filas);
    }

    /** Tabla película (el director se busca o se crea por nombre). */
    @PostMapping("/peliculas")
    public ResultadoCarga peliculas(@RequestBody List<FilaPelicula> filas) {
        return service.cargarPeliculas(filas);
    }

    /** Tabla cliente. */
    @PostMapping("/clientes")
    public ResultadoCarga clientes(@RequestBody List<FilaCliente> filas) {
        return service.cargarClientes(filas);
    }

    /** Tablas reserva + reserva_detalle (filas con el mismo código = una reserva, en una transacción). */
    @PostMapping("/reservas")
    public ResultadoCarga reservas(@RequestBody List<FilaReserva> filas) {
        return service.cargarReservas(filas);
    }

    /** Tabla usuario (solo ADMIN). */
    @PostMapping("/usuarios")
    public ResultadoCarga usuarios(@RequestBody List<FilaUsuario> filas,
                                   @RequestAttribute(UsuarioAutenticado.ATRIBUTO) UsuarioAutenticado quien) {
        return service.cargarUsuarios(filas, quien);
    }
}
