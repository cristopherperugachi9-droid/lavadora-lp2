package edu.uio.cine.reserva.controller;

import edu.uio.cine.reserva.dto.ReservaRequest;
import edu.uio.cine.reserva.dto.ReservaResponse;
import edu.uio.cine.reserva.service.ReservaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reservas")
public class ReservaController {

    private final ReservaService reservaService;

    public ReservaController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @GetMapping
    public List<ReservaResponse> listar(@RequestParam(required = false) String estado) {
        return reservaService.listar(estado);
    }

    @GetMapping("/{id}")
    public ReservaResponse buscar(@PathVariable long id) {
        return reservaService.buscarPorId(id);
    }

    /** Operación transaccional: todo o nada. 201 + Location; 400 datos; 409 sin boletos o tope de reservas. */
    @PostMapping
    public ResponseEntity<ReservaResponse> registrar(@Valid @RequestBody ReservaRequest datos) {
        ReservaResponse creado = reservaService.registrar(datos);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creado.id()).toUri()).body(creado);
    }

    /** Cancela la reserva (repone los boletos y calcula el recargo). No es idempotente: la segunda vez da 409. */
    @PostMapping("/{id}/cancelacion")
    public ReservaResponse cancelar(@PathVariable long id) {
        return reservaService.registrarCancelacion(id);
    }
}
