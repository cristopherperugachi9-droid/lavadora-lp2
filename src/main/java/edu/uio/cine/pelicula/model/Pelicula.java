package edu.uio.cine.pelicula.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Fila de la tabla pelicula, con el nombre del director ya unido (JOIN). */
public record Pelicula(
        Long id,
        String codigo,
        String titulo,
        long directorId,
        String directorNombre,
        int anioEstreno,
        String genero,
        BigDecimal precioEntrada,
        int boletosTotal,
        int boletosDisponibles,
        Origen origen,
        LocalDateTime creadoEn) {

    /** El misma cartelera que el CHECK ck_pelicula_genero de bd.sql. */
    public static final List<String> GENEROS =
            List.of("DRAMA", "COMEDIA", "ROMANCE", "DOCUMENTAL", "ACCION", "CIENCIA_FICCION", "ANIMACION", "TERROR");

    public enum Origen {
        /** Registrado por el personal en el front principal. */
        CINE,
        /** Registrado por la Distribuidora Nacional de Cine por SOAP. */
        DISTRIBUIDORA
    }
}
