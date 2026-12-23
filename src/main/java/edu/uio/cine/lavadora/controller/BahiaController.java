package edu.uio.cine.lavadora.controller;

import edu.uio.cine.lavadora.dto.BahiaResponse;
import edu.uio.cine.lavadora.service.BahiaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Carga el select de bahías del formulario. */
@RestController
@RequestMapping("/api/v1/bahias")
public class BahiaController {

    private final BahiaService bahiaService;

    public BahiaController(BahiaService bahiaService) {
        this.bahiaService = bahiaService;
    }

    @GetMapping
    public List<BahiaResponse> listar() {
        return bahiaService.listar();
    }
}
