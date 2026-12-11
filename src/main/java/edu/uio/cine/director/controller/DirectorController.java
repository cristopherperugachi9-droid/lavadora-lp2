package edu.uio.cine.director.controller;

import edu.uio.cine.director.dto.DirectorRequest;
import edu.uio.cine.director.dto.DirectorResponse;
import edu.uio.cine.director.service.DirectorService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

@RestController
@RequestMapping("/api/v1/directores")
public class DirectorController {

    private final DirectorService directorService;

    public DirectorController(DirectorService directorService) {
        this.directorService = directorService;
    }

    @GetMapping
    public List<DirectorResponse> listar() {
        return directorService.listar();
    }

    @PostMapping
    public ResponseEntity<DirectorResponse> crear(@Valid @RequestBody DirectorRequest datos) {
        DirectorResponse creado = directorService.crear(datos);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creado.id()).toUri()).body(creado);
    }
}
