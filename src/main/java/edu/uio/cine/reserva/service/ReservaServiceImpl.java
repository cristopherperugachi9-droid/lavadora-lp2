package edu.uio.cine.reserva.service;

import edu.uio.cine.comun.ConflictoException;
import edu.uio.cine.comun.RecursoNoEncontradoException;
import edu.uio.cine.comun.ValidacionException;
import edu.uio.cine.cliente.repository.ClienteRepository;
import edu.uio.cine.reserva.dto.ReservaRequest;
import edu.uio.cine.reserva.dto.ReservaResponse;
import edu.uio.cine.reserva.repository.ReservaRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class ReservaServiceImpl implements ReservaService {

    static final int PLAZO_MAXIMO_DIAS = 30;
    static final int RESERVAS_ACTIVAS_MAXIMAS = 3;
    static final BigDecimal RECARGO_UN_DIA = new BigDecimal("1.00");
    static final BigDecimal RECARGO_MISMO_DIA = new BigDecimal("2.50");

    private final ReservaRepository reservas;
    private final ClienteRepository clientes;

    public ReservaServiceImpl(ReservaRepository reservas, ClienteRepository clientes) {
        this.reservas = reservas;
        this.clientes = clientes;
    }

    @Override
    public List<ReservaResponse> listar(String estado) {
        String e = estado == null || estado.isBlank() ? null : estado.trim().toUpperCase(Locale.ROOT);
        if (e != null && !e.equals("ACTIVA") && !e.equals("CANCELADA")) {
            throw new ValidacionException("estado", "El estado debe ser ACTIVA o CANCELADA.");
        }
        return reservas.listar(e);
    }

    @Override
    public ReservaResponse buscarPorId(long id) {
        return reservas.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe una reserva con id " + id + "."));
    }

    @Override
    public ReservaResponse registrar(ReservaRequest datos) {
        if (clientes.buscarPorId(datos.clienteId()).isEmpty()) {
            throw new ValidacionException("clienteId", "El cliente elegido no existe.");
        }
        LocalDate limite = LocalDate.now().plusDays(PLAZO_MAXIMO_DIAS);
        if (datos.fechaFuncion().isAfter(limite)) {
            throw new ValidacionException("fechaFuncion",
                    "El plazo máximo es de " + PLAZO_MAXIMO_DIAS + " días (hasta el " + limite + ").");
        }
        Set<Long> vistos = new HashSet<>();
        for (int i = 0; i < datos.detalles().size(); i++) {
            if (!vistos.add(datos.detalles().get(i).peliculaId())) {
                throw new ValidacionException("detalles[" + i + "].peliculaId",
                        "Esa película ya está en la reserva; cambia la cantidad en su fila.");
            }
        }
        if (reservas.contarActivos(datos.clienteId()) >= RESERVAS_ACTIVAS_MAXIMAS) {
            throw new ConflictoException("clienteId",
                    "El cliente ya tiene " + RESERVAS_ACTIVAS_MAXIMAS + " reservas activas; debe cancelar una antes.");
        }
        long id = reservas.registrar(datos);
        return buscarPorId(id);
    }

    @Override
    public ReservaResponse registrarCancelacion(long id) {
        ReservaResponse actual = buscarPorId(id);
        if (!"ACTIVA".equals(actual.estado())) {
            throw new ConflictoException("La reserva ya fue cancelada.");
        }
        LocalDate hoy = LocalDate.now();
        BigDecimal recargo = calcularRecargo(actual.fechaFuncion(), hoy);
        if (!reservas.registrarCancelacion(id, hoy, recargo)) {
            throw new ConflictoException("La reserva ya fue cancelada.");
        }
        return buscarPorId(id);
    }

    /**
     * Recargo por cancelación tardía: sin costo con 2 días o más de anticipación,
     * 1,00 si se cancela el día anterior a la función y 2,50 el mismo día (o después).
     */
    static BigDecimal calcularRecargo(LocalDate funcion, LocalDate cancelacion) {
        long anticipacion = ChronoUnit.DAYS.between(cancelacion, funcion);
        if (anticipacion >= 2) {
            return new BigDecimal("0.00");
        }
        return anticipacion == 1 ? RECARGO_UN_DIA : RECARGO_MISMO_DIA;
    }
}
