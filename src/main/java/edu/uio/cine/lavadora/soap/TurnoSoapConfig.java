package edu.uio.cine.lavadora.soap;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

import java.io.IOException;

/**
 * Publica el WSDL de los turnos. El servlet SOAP (/ws/*) es el que ya registra SoapConfig del proyecto base.
 *
 *   Endpoint: POST http://localhost:8095/ws/turnos   (Content-Type: text/xml, con el token JWT)
 *   WSDL:     GET  http://localhost:8095/ws/turnos?wsdl
 */
@Configuration
public class TurnoSoapConfig {

    public static final String NAMESPACE = "http://cine.uio.edu/lavadora";
    public static final String RUTA = "/ws/turnos";

    @Bean
    public XsdSchema esquemaTurnos() {
        return new SimpleXsdSchema(new ClassPathResource("wsdl/turnos.xsd"));
    }

    /** El nombre del bean ("turnos") define la URL propia de Spring-WS: /ws/turnos.wsdl */
    @Bean(name = "turnos")
    public DefaultWsdl11Definition wsdlTurnos(XsdSchema esquemaTurnos) {
        DefaultWsdl11Definition wsdl = new DefaultWsdl11Definition();
        wsdl.setPortTypeName("TurnosPort");
        wsdl.setServiceName("TurnosService");
        wsdl.setLocationUri(RUTA);
        wsdl.setTargetNamespace(NAMESPACE);
        wsdl.setSchema(esquemaTurnos);
        return wsdl;
    }

    /** Spring-WS solo atiende /ws/turnos.wsdl; esto hace que también responda /ws/turnos?wsdl. */
    @Bean
    public FilterRegistrationBean<OncePerRequestFilter> filtroWsdlTurnos() {
        FilterRegistrationBean<OncePerRequestFilter> registro = new FilterRegistrationBean<>(new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain cadena)
                    throws ServletException, IOException {
                if ("GET".equals(req.getMethod()) && "wsdl".equalsIgnoreCase(req.getQueryString())) {
                    req.getRequestDispatcher(RUTA + ".wsdl").forward(req, res);
                } else {
                    cadena.doFilter(req, res);
                }
            }
        });
        registro.addUrlPatterns(RUTA);
        return registro;
    }
}
