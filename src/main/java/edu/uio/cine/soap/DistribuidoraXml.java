package edu.uio.cine.soap;

import edu.uio.cine.pelicula.dto.PeliculaResponse;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import static edu.uio.cine.soap.SoapConfig.NAMESPACE;

/** Convierte entre el XML del contrato (distribuidora.xsd) y los objetos Java, con DOM. */
final class DistribuidoraXml {

    private DistribuidoraXml() {
    }

    // ---------------------------------------------------------------- lectura

    static String texto(Element padre, String nombre) {
        Element e = hijo(padre, nombre);
        return e == null ? null : e.getTextContent();
    }

    static Element hijo(Element padre, String nombre) {
        List<Element> lista = hijos(padre, nombre);
        return lista.isEmpty() ? null : lista.get(0);
    }

    static List<Element> hijos(Element padre, String nombre) {
        List<Element> lista = new ArrayList<>();
        for (Node n = padre.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element e && nombre.equals(e.getLocalName())) {
                lista.add(e);
            }
        }
        return lista;
    }

    static PeliculaSoap leerPelicula(Element e, int filaPorDefecto) {
        int fila = filaPorDefecto;
        String textoFila = texto(e, "fila");
        if (textoFila != null && !textoFila.isBlank()) {
            try {
                fila = Integer.parseInt(textoFila.trim());
            } catch (NumberFormatException ignorado) {
                // Se usa la posición en la lista.
            }
        }
        return new PeliculaSoap(fila, texto(e, "codigo"), texto(e, "titulo"), texto(e, "director"),
                texto(e, "nacionalidadDirector"), texto(e, "anioEstreno"), texto(e, "genero"),
                texto(e, "precioEntrada"), texto(e, "boletos"));
    }

    // ---------------------------------------------------------------- escritura

    static Element respuesta(String nombre) {
        Document doc = nuevoDocumento();
        Element raiz = doc.createElementNS(NAMESPACE, "rn:" + nombre);
        doc.appendChild(raiz);
        return raiz;
    }

    static Element agregar(Element padre, String nombre, String valor) {
        Element hijo = padre.getOwnerDocument().createElementNS(NAMESPACE, "rn:" + nombre);
        if (valor != null) {
            hijo.setTextContent(valor);
        }
        padre.appendChild(hijo);
        return hijo;
    }

    /** &lt;pelicula&gt; con los datos reales (tipo datosPelicula del XSD). */
    static void agregarPelicula(Element padre, PeliculaResponse l) {
        Element e = agregar(padre, "pelicula", null);
        agregar(e, "id", String.valueOf(l.id()));
        agregar(e, "codigo", l.codigo());
        agregar(e, "titulo", l.titulo());
        agregar(e, "director", l.directorNombre());
        agregar(e, "anioEstreno", String.valueOf(l.anioEstreno()));
        agregar(e, "genero", l.genero());
        agregar(e, "precioEntrada", l.precioEntrada().setScale(2, RoundingMode.HALF_UP).toPlainString());
        agregar(e, "boletosTotal", String.valueOf(l.boletosTotal()));
        agregar(e, "boletosDisponibles", String.valueOf(l.boletosDisponibles()));
        agregar(e, "disponible", String.valueOf(l.boletosDisponibles() > 0));
        agregar(e, "origen", l.origen());
        agregar(e, "fechaRegistro", l.creadoEn().withNano(0).toString());
    }

    static String decimal(double valor) {
        return BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static Document nuevoDocumento() {
        try {
            DocumentBuilderFactory fabrica = DocumentBuilderFactory.newInstance();
            fabrica.setNamespaceAware(true);
            return fabrica.newDocumentBuilder().newDocument();
        } catch (ParserConfigurationException e) {
            throw new IllegalStateException("No se pudo crear el documento XML", e);
        }
    }
}
