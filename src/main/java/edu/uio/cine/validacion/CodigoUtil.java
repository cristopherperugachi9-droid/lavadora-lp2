package edu.uio.cine.validacion;

/**
 * Reglas del código de la película (formato EAN-13): 13 dígitos y dígito de control correcto
 * (los 12 primeros dígitos se multiplican alternando por 1 y 3).
 */
public final class CodigoUtil {

    private CodigoUtil() {
    }

    /** Quita guiones y espacios: "978-0-307-47472-8" → "9780307474728". */
    public static String normalizar(String codigo) {
        return codigo == null ? "" : codigo.replaceAll("[\\s-]", "");
    }

    /** Devuelve null si el código es válido, o el motivo. Acepta guiones y espacios. */
    public static String motivoInvalido(String codigo) {
        String limpio = normalizar(codigo);
        if (limpio.isEmpty()) {
            return "El código es obligatorio.";
        }
        if (!limpio.matches("\\d{13}")) {
            return "El código debe tener 13 dígitos.";
        }
        int suma = 0;
        for (int i = 0; i < 12; i++) {
            suma += (limpio.charAt(i) - '0') * (i % 2 == 0 ? 1 : 3);
        }
        int control = (10 - suma % 10) % 10;
        return control == limpio.charAt(12) - '0' ? null : "El código no es válido (dígito de control incorrecto).";
    }
}
