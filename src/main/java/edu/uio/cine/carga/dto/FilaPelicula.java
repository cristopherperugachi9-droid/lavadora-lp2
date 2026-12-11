package edu.uio.cine.carga.dto;

/**
 * Una fila del CSV de películas tal como viene del archivo: todo es texto, así un "dos mil" en el año
 * se informa como error de esa fila en vez de romper la lectura del lote.
 * {@code fila} es el número de línea del archivo, para que el usuario la encuentre.
 */
public record FilaPelicula(
        int fila,
        String codigo,
        String titulo,
        String director,
        String nacionalidadDirector,
        String anioEstreno,
        String genero,
        String precioEntrada,
        String boletos) {
}
