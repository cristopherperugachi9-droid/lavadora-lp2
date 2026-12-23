package edu.uio.cine.lavadora.service;

import edu.uio.cine.auth.model.Usuario;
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
import edu.uio.cine.seguridad.UsuarioAutenticado;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TurnoServiceImpl implements TurnoService {

    private final TurnoRepository turnos;
    private final BahiaRepository bahias;

    public TurnoServiceImpl(TurnoRepository turnos, BahiaRepository bahias) {
        this.turnos = turnos;
        this.bahias = bahias;
    }

    @Override
    public List<TurnoResponse> listar() {
        return turnos.listar().stream().map(TurnoResponse::de).toList();
    }

    @Override
    public TurnoResponse buscarPorId(long id) {
        return TurnoResponse.de(obtener(id));
    }

    @Override
    public TurnoResponse buscarPorCodigo(String codigo) {
        return turnos.buscarPorCodigo(codigo).map(TurnoResponse::de)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un turno con código " + codigo + "."));
    }

    @Override
    @Transactional
    public TurnoResponse crear(TurnoRequest datos) {
        Turno nuevo = validarReglas(null, datos);
        return buscarPorId(turnos.insertar(nuevo));
    }

    @Override
    @Transactional
    public TurnoResponse actualizar(long id, TurnoRequest datos) {
        obtener(id); // 404 si no existe
        turnos.actualizar(validarReglas(id, datos));
        return buscarPorId(id);
    }

    @Override
    @Transactional
    public void eliminar(long id, UsuarioAutenticado quien) {
        if (quien == null || !Usuario.ADMIN.equals(quien.rol())) {
            throw new AccesoDenegadoException("Solo un administrador puede eliminar turnos.");
        }
        if (!turnos.eliminar(id)) {
            throw noExiste(id);
        }
    }

    /**
     * Comprueba lo que Bean Validation no puede (necesita consultar la base) y arma el turno listo para guardar.
     *
     * @param id id del turno que se edita, o null si es nuevo
     */
    private Turno validarReglas(Long id, TurnoRequest datos) {
        // Bloquea la fila de la bahía hasta el commit: dos peticiones simultáneas para
        // la misma bahía pasan de una en una y la segunda ya ve el turno de la primera.
        Bahia bahia = bahias.buscarYBloquear(datos.bahiaId())
                .orElseThrow(() -> new ValidacionException("bahiaId", "La bahía elegida no existe."));

        turnos.buscarPorCodigo(datos.codigo())
                .filter(otro -> !otro.id().equals(id))
                .ifPresent(otro -> {
                    throw new ConflictoException("codigo", "Ya existe un turno con ese código.");
                });

        EstadoTurno estado = EstadoTurno.valueOf(datos.estado());
        // Regla de negocio: una bahía no puede tener dos turnos EN_PROCESO al mismo tiempo.
        if (estado == EstadoTurno.EN_PROCESO && turnos.existeEnProceso(bahia.id(), id)) {
            throw new ConflictoException("bahiaId", "No se puede asignar este turno porque la bahía seleccionada "
                    + "ya tiene un vehículo en proceso de lavado.");
        }
        return new Turno(id, datos.codigo(), datos.placa(), datos.clienteNombre(), datos.fechaIngreso(),
                datos.minutos(), estado, bahia);
    }

    private Turno obtener(long id) {
        return turnos.buscarPorId(id).orElseThrow(() -> noExiste(id));
    }

    private static RecursoNoEncontradoException noExiste(long id) {
        return new RecursoNoEncontradoException("No existe un turno con id " + id + ".");
    }
}
