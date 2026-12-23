package edu.uio.cine.lavadora.soap;

import edu.uio.cine.comun.RecursoNoEncontradoException;
import edu.uio.cine.lavadora.dto.TurnoResponse;
import edu.uio.cine.lavadora.service.TurnoService;
import edu.uio.cine.seguridad.UsuarioAutenticado;
import edu.uio.cine.soap.SolicitudSoapInvalidaException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.time.format.DateTimeFormatter;

import static edu.uio.cine.lavadora.soap.TurnoSoapConfig.NAMESPACE;

/**
 * Operación SOAP consultarTurnoPorCodigo. Llama al mismo TurnoService que el controller REST.
 * SolicitudSoapInvalidaException (proyecto base) lleva @SoapFault, así que Spring-WS la responde como SOAP Fault.
 */
@Endpoint
public class TurnoEndpoint {

    private final TurnoService turnoService;
    /** Spring inyecta un proxy: siempre apunta a la petición que se está atendiendo. */
    private final HttpServletRequest peticion;

    public TurnoEndpoint(TurnoService turnoService, HttpServletRequest peticion) {
        this.turnoService = turnoService;
        this.peticion = peticion;
    }

    @PayloadRoot(namespace = NAMESPACE, localPart = "consultarTurnoPorCodigoRequest")
    @ResponsePayload
    public Element consultarTurnoPorCodigo(@RequestPayload Element solicitud) {
        exigirAutenticado();
        String codigo = leerCodigo(solicitud);
        try {
            return aXml(turnoService.buscarPorCodigo(codigo));
        } catch (RecursoNoEncontradoException e) {
            throw new SolicitudSoapInvalidaException(e.getMessage());
        }
    }

    /**
     * El JwtFiltro ya responde 401 en /ws/turnos sin token. Pero Spring-WS elige el método por el XML y no por
     * la URL: sin esta comprobación, el mismo mensaje enviado a /ws/cine (pública) llegaría aquí sin token.
     */
    private void exigirAutenticado() {
        if (peticion.getAttribute(UsuarioAutenticado.ATRIBUTO) == null) {
            throw new SolicitudSoapInvalidaException("Debes enviar la consulta a " + TurnoSoapConfig.RUTA
                    + " con la cabecera Authorization: Bearer <token>.");
        }
    }

    private static String leerCodigo(Element solicitud) {
        NodeList nodos = solicitud.getElementsByTagNameNS(NAMESPACE, "codigo");
        String codigo = nodos.getLength() == 0 ? "" : nodos.item(0).getTextContent().trim();
        if (codigo.isEmpty()) {
            throw new SolicitudSoapInvalidaException("El código es obligatorio.");
        }
        return codigo;
    }

    private static Element aXml(TurnoResponse t) {
        Document doc = nuevoDocumento();
        Element respuesta = doc.createElementNS(NAMESPACE, "lav:consultarTurnoPorCodigoResponse");
        doc.appendChild(respuesta);
        Element turno = agregar(respuesta, "turno", null);
        agregar(turno, "id", t.id().toString());
        agregar(turno, "codigo", t.codigo());
        agregar(turno, "placa", t.placa());
        agregar(turno, "clienteNombre", t.clienteNombre());
        agregar(turno, "fechaIngreso", t.fechaIngreso().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        agregar(turno, "minutos", String.valueOf(t.minutos()));
        agregar(turno, "estado", t.estado());
        agregar(turno, "bahiaNombre", t.bahiaNombre());
        agregar(turno, "bahiaTarifa", t.bahiaTarifa().toPlainString());
        return respuesta;
    }

    private static Element agregar(Element padre, String nombre, String valor) {
        Element hijo = padre.getOwnerDocument().createElementNS(NAMESPACE, "lav:" + nombre);
        hijo.setTextContent(valor);
        padre.appendChild(hijo);
        return hijo;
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
