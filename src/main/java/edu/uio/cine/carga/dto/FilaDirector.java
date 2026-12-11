package edu.uio.cine.carga.dto;

/** Una fila del CSV de directores (tabla director). {@code fila} es el número de línea del archivo. */
public record FilaDirector(int fila, String nombre, String nacionalidad) {
}
