package edu.uio.cine.lavadora.controller;

import edu.uio.cine.lavadora.dto.TurnoRequest;
import edu.uio.cine.lavadora.dto.TurnoResponse;
import edu.uio.cine.lavadora.service.TurnoService;
import edu.uio.cine.seguridad.UsuarioAutenticado;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

/**
 * CRUD de turnos. Solo traduce entre HTTP y el Service: las reglas están en TurnoServiceImpl
 * y los errores los convierte en ApiError el ManejadorErroresGlobal del proyecto base.
 */
@RestController
@RequestMapping("/api/v1/turnos")
public class TurnoController {

    private final TurnoService turnoService;

    public TurnoController(TurnoService turnoService) {
        this.turnoService = turnoService;
    }

    @GetMapping
    public List<TurnoResponse> listar() {
        return turnoService.listar();
    }

    @GetMapping("/{id}")
    public TurnoResponse buscar(@PathVariable long id) {
        return turnoService.buscarPorId(id);
    }

    /** 201 Created con la cabecera Location apuntando al turno nuevo. */
    @PostMapping
    public ResponseEntity<TurnoResponse> crear(@Valid @RequestBody TurnoRequest datos) {
        TurnoResponse creado = turnoService.crear(datos);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creado.id()).toUri()).body(creado);
    }

    @PutMapping("/{id}")
    public TurnoResponse actualizar(@PathVariable long id, @Valid @RequestBody TurnoRequest datos) {
        return turnoService.actualizar(id, datos);
    }

    /** 204 No Content. El Service responde 403 si el usuario del token no es ADMIN. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable long id,
                                         @RequestAttribute(UsuarioAutenticado.ATRIBUTO) UsuarioAutenticado quien) {
        turnoService.eliminar(id, quien);
        return ResponseEntity.noContent().build();
    }
}
