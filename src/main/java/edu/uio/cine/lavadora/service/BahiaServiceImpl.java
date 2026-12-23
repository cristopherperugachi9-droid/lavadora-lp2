package edu.uio.cine.lavadora.service;

import edu.uio.cine.lavadora.dto.BahiaResponse;
import edu.uio.cine.lavadora.repository.BahiaRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BahiaServiceImpl implements BahiaService {

    private final BahiaRepository bahias;

    public BahiaServiceImpl(BahiaRepository bahias) {
        this.bahias = bahias;
    }

    @Override
    public List<BahiaResponse> listar() {
        return bahias.listar().stream().map(BahiaResponse::de).toList();
    }
}
