package edu.uio.cine.soap;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.ws.config.annotation.EnableWs;
import org.springframework.ws.transport.http.MessageDispatcherServlet;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

import java.io.IOException;

/**
 * Publica el servicio SOAP para la Distribuidora Nacional de Cine con Spring Web Services.
 *
 *   Endpoint: POST http://localhost:8080/ws/cine   (Content-Type: text/xml)
 *   WSDL:     GET  http://localhost:8080/ws/cine?wsdl   (también /ws/cine.wsdl)
 */
@EnableWs
@Configuration
public class SoapConfig {

    public static final String NAMESPACE = "http://cine.uio.edu/distribuidora";

    @Bean
    public ServletRegistrationBean<MessageDispatcherServlet> messageDispatcherServlet(ApplicationContext context) {
        MessageDispatcherServlet servlet = new MessageDispatcherServlet();
        servlet.setApplicationContext(context);
        // La dirección del <soap:address> del WSDL se ajusta al host y puerto con que se pidió.
        servlet.setTransformWsdlLocations(true);
        ServletRegistrationBean<MessageDispatcherServlet> registro = new ServletRegistrationBean<>(servlet, "/ws/*");
        registro.setName("messageDispatcherServlet");
        return registro;
    }

    /**
     * El WSDL (types, message, portType, binding y service) se arma desde el XSD.
     * El nombre del bean ("cine") define la URL: /ws/cine.wsdl
     */
    @Bean(name = "cine")
    public DefaultWsdl11Definition wsdlCine(XsdSchema esquemaDistribuidora) {
        DefaultWsdl11Definition wsdl = new DefaultWsdl11Definition();
        wsdl.setPortTypeName("DistribuidoraPort");
        wsdl.setServiceName("DistribuidoraService");
        wsdl.setLocationUri("/ws/cine");
        wsdl.setTargetNamespace(NAMESPACE);
        wsdl.setSchema(esquemaDistribuidora);
        return wsdl;
    }

    @Bean
    public XsdSchema esquemaDistribuidora() {
        return new SimpleXsdSchema(new ClassPathResource("wsdl/distribuidora.xsd"));
    }

    /** Resolver que agrega a cada SOAP Fault el detalle de los campos inválidos. */
    @Bean
    public FaultConDetalleResolver faultConDetalleResolver() {
        FaultConDetalleResolver resolver = new FaultConDetalleResolver();
        resolver.setOrder(-1); // antes que el resolver por defecto de Spring-WS
        return resolver;
    }

    /** Convención de JAX-WS: GET /ws/cine?wsdl devuelve el WSDL, igual que /ws/cine.wsdl. */
    @Bean
    public FilterRegistrationBean<OncePerRequestFilter> filtroWsdl() {
        OncePerRequestFilter filtro = new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain cadena)
                    throws ServletException, IOException {
                String consulta = req.getQueryString();
                if ("GET".equals(req.getMethod()) && consulta != null && consulta.equalsIgnoreCase("wsdl")
                        && req.getRequestURI().equals("/ws/cine")) {
                    req.getRequestDispatcher("/ws/cine.wsdl").forward(req, res);
                    return;
                }
                cadena.doFilter(req, res);
            }
        };
        FilterRegistrationBean<OncePerRequestFilter> registro = new FilterRegistrationBean<>(filtro);
        registro.addUrlPatterns("/ws/*");
        return registro;
    }
}
