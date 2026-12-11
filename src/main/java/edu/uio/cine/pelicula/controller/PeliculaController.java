package edu.uio.cine.pelicula.controller;

import edu.uio.cine.comun.Pagina;
import edu.uio.cine.pelicula.dto.PeliculaRequest;
import edu.uio.cine.pelicula.dto.PeliculaResponse;
import edu.uio.cine.pelicula.model.Pelicula;
import edu.uio.cine.pelicula.service.PeliculaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

/**
 * Controller delgado: recibe la petición, delega en el Service y arma la respuesta HTTP.
 * No tiene reglas de negocio ni SQL.
 */
@RestController
@RequestMapping("/api/v1/peliculas")
public class PeliculaController {

    private final PeliculaService peliculaService;

    public PeliculaController(PeliculaService peliculaService) {
        this.peliculaService = peliculaService;
    }

    /** 200 + la página pedida; el total va en la cabecera X-Total-Count. */
    @GetMapping
    public ResponseEntity<List<PeliculaResponse>> listar(@RequestParam(required = false) String q,
                                                      @RequestParam(required = false) String genero,
                                                      @RequestParam(defaultValue = "0") int pagina,
                                                      @RequestParam(defaultValue = "10") int tamano) {
        Pagina<PeliculaResponse> p = peliculaService.listar(q, genero, pagina, tamano);
        return ResponseEntity.ok().header("X-Total-Count", String.valueOf(p.total())).body(p.contenido());
    }

    /** 200 o 404. */
    @GetMapping("/{id}")
    public PeliculaResponse buscar(@PathVariable long id) {
        return peliculaService.buscarPorId(id);
    }

    /** 201 + cabecera Location con la URL de la película creada; 400 datos inválidos; 409 código repetido. */
    @PostMapping
    public ResponseEntity<PeliculaResponse> crear(@Valid @RequestBody PeliculaRequest datos) {
        PeliculaResponse creado = peliculaService.crear(datos, Pelicula.Origen.CINE);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creado.id()).toUri()).body(creado);
    }

    /** 200 con la película editada; 400, 404 o 409. PUT es idempotente: repetirlo deja el mismo estado. */
    @PutMapping("/{id}")
    public PeliculaResponse actualizar(@PathVariable long id, @Valid @RequestBody PeliculaRequest datos) {
        return peliculaService.actualizar(id, datos);
    }

    /** 204 sin cuerpo; 404 si no existe; 409 si tiene reservas. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable long id) {
        peliculaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
