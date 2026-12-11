package edu.uio.cine.carga.service;

import edu.uio.cine.carga.dto.FilaDirector;
import edu.uio.cine.carga.dto.FilaCliente;
import edu.uio.cine.carga.dto.FilaPelicula;
import edu.uio.cine.carga.dto.FilaReserva;
import edu.uio.cine.carga.dto.FilaUsuario;
import edu.uio.cine.carga.dto.ResultadoCarga;
import edu.uio.cine.seguridad.UsuarioAutenticado;

import java.util.List;

/**
 * Carga masiva desde CSV (front principal, por REST), una operación por cada tabla de la base:
 * director, película, cliente, reserva + reserva_detalle y usuario. Cada fila se guarda o se rechaza por separado.
 */
public interface CargaMasivaService {

    int MAXIMO_POR_LOTE = 500;

    ResultadoCarga cargarDirectores(List<FilaDirector> filas);

    ResultadoCarga cargarPeliculas(List<FilaPelicula> filas);

    ResultadoCarga cargarClientes(List<FilaCliente> filas);

    /** Agrupa las filas por código; cada grupo es una reserva con sus detalles (todo o nada). */
    ResultadoCarga cargarReservas(List<FilaReserva> filas);

    /** Solo ADMIN (403 para los demás, como el formulario de usuarios). */
    ResultadoCarga cargarUsuarios(List<FilaUsuario> filas, UsuarioAutenticado quien);
}
