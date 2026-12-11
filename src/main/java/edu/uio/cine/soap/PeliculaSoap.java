package edu.uio.cine.soap;

/**
 * Datos de una película tal como llegan en el XML: todo como texto, para poder decir con precisión
 * qué campo vino mal (por ejemplo, letras en anioEstreno) en lugar de fallar al leer.
 */
public record PeliculaSoap(int fila, String codigo, String titulo, String director, String nacionalidadDirector,
                        String anioEstreno, String genero, String precioEntrada, String boletos) {
}
