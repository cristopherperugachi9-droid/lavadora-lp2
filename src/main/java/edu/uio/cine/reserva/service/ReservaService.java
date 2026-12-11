package edu.uio.cine.reserva.service;

import edu.uio.cine.reserva.dto.ReservaRequest;
import edu.uio.cine.reserva.dto.ReservaResponse;

import java.util.List;

public interface ReservaService {

    List<ReservaResponse> listar(String estado);

    ReservaResponse buscarPorId(long id);

    ReservaResponse registrar(ReservaRequest datos);

    ReservaResponse registrarCancelacion(long id);
}
