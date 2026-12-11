package edu.uio.cine.pelicula.dto;

import edu.uio.cine.pelicula.model.Pelicula;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Lo que el API devuelve de una película. No expone la entidad tal cual: el contrato no cambia si la tabla cambia. */
public record PeliculaResponse(
        Long id,
        String codigo,
        String titulo,
        Long directorId,
        String directorNombre,
        Integer anioEstreno,
        String genero,
        BigDecimal precioEntrada,
        Integer boletosTotal,
        Integer boletosDisponibles,
        String origen,
        LocalDateTime creadoEn) {

    public static PeliculaResponse de(Pelicula l) {
        return new PeliculaResponse(l.id(), l.codigo(), l.titulo(), l.directorId(), l.directorNombre(), l.anioEstreno(),
                l.genero(), l.precioEntrada(), l.boletosTotal(), l.boletosDisponibles(),
                l.origen().name(), l.creadoEn());
    }
}
