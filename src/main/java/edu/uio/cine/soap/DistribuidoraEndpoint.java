package edu.uio.cine.soap;

import edu.uio.cine.pelicula.dto.PeliculaResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;
import org.w3c.dom.Element;

import java.util.ArrayList;
import java.util.List;

import static edu.uio.cine.soap.SoapConfig.NAMESPACE;

/**
 * Endpoint SOAP (equivale al controller de REST): cada método atiende una operación del WSDL.
 * Spring-WS elige el método por el elemento raíz del Body (@PayloadRoot).
 */
@Endpoint
public class DistribuidoraEndpoint {

    private final RegistroDistribuidora registro;
    private final int maxFilas;

    public DistribuidoraEndpoint(RegistroDistribuidora registro, @Value("${cine.soap.max-filas:500}") int maxFilas) {
        this.registro = registro;
        this.maxFilas = maxFilas;
    }

    /** Operación consultarPelicula: código → datos reales de la película, o SOAP Fault si no existe o es inválido. */
    @PayloadRoot(namespace = NAMESPACE, localPart = "consultarPeliculaRequest")
    @ResponsePayload
    public Element consultarPelicula(@RequestPayload Element solicitud) {
        PeliculaResponse pelicula = registro.consultar(DistribuidoraXml.texto(solicitud, "codigo"));
        Element respuesta = DistribuidoraXml.respuesta("consultarPeliculaResponse");
        DistribuidoraXml.agregarPelicula(respuesta, pelicula);
        return respuesta;
    }

    /** Operación registrarPelicula: crea la película (origen DISTRIBUIDORA), o SOAP Fault con los errores por campo. */
    @PayloadRoot(namespace = NAMESPACE, localPart = "registrarPeliculaRequest")
    @ResponsePayload
    public Element registrarPelicula(@RequestPayload Element solicitud) {
        Element pelicula = DistribuidoraXml.hijo(solicitud, "pelicula");
        if (pelicula == null) {
            throw new SolicitudSoapInvalidaException("Falta el elemento <pelicula>.");
        }
        PeliculaResponse creado = registro.registrar(DistribuidoraXml.leerPelicula(pelicula, 1));
        Element respuesta = DistribuidoraXml.respuesta("registrarPeliculaResponse");
        DistribuidoraXml.agregar(respuesta, "mensaje", "Película registrada en el Cine con id " + creado.id() + ".");
        DistribuidoraXml.agregarPelicula(respuesta, creado);
        return respuesta;
    }

    /** Operación cargarPeliculas: carga masiva desde un CSV, con el resultado de cada fila y el tiempo del servidor. */
    @PayloadRoot(namespace = NAMESPACE, localPart = "cargarPeliculasRequest")
    @ResponsePayload
    public Element cargarPeliculas(@RequestPayload Element solicitud) {
        List<Element> elementos = DistribuidoraXml.hijos(solicitud, "pelicula");
        if (elementos.isEmpty()) {
            throw new SolicitudSoapInvalidaException("La solicitud no trae ningún <pelicula>.");
        }
        if (elementos.size() > maxFilas) {
            throw new SolicitudSoapInvalidaException(
                    "Cada solicitud admite como máximo " + maxFilas + " peliculas; llegaron " + elementos.size() + ".");
        }
        List<PeliculaSoap> filas = new ArrayList<>(elementos.size());
        for (int i = 0; i < elementos.size(); i++) {
            filas.add(DistribuidoraXml.leerPelicula(elementos.get(i), i + 1));
        }
        RegistroDistribuidora.ResultadoCarga resultado = registro.cargar(filas);

        Element respuesta = DistribuidoraXml.respuesta("cargarPeliculasResponse");
        DistribuidoraXml.agregar(respuesta, "procesados", String.valueOf(resultado.resultados().size()));
        DistribuidoraXml.agregar(respuesta, "correctos", String.valueOf(resultado.correctos()));
        DistribuidoraXml.agregar(respuesta, "errores", String.valueOf(resultado.resultados().size() - resultado.correctos()));
        DistribuidoraXml.agregar(respuesta, "tiempoServidorMs", DistribuidoraXml.decimal(resultado.tiempoServidorMs()));
        for (RegistroDistribuidora.ResultadoFila fila : resultado.resultados()) {
            Element item = DistribuidoraXml.agregar(respuesta, "resultado", null);
            DistribuidoraXml.agregar(item, "fila", String.valueOf(fila.fila()));
            DistribuidoraXml.agregar(item, "estado", fila.correcto() ? "OK" : "ERROR");
            if (fila.id() != null) {
                DistribuidoraXml.agregar(item, "id", String.valueOf(fila.id()));
            }
            if (fila.mensaje() != null) {
                DistribuidoraXml.agregar(item, "mensaje", fila.mensaje());
            }
        }
        return respuesta;
    }
}
