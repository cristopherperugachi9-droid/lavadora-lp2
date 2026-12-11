package edu.uio.cine.reserva.repository;

import edu.uio.cine.comun.AccesoDatosException;
import edu.uio.cine.comun.ConflictoException;
import edu.uio.cine.comun.RestriccionesBd;
import edu.uio.cine.comun.ValidacionException;
import edu.uio.cine.reserva.dto.ReservaRequest;
import edu.uio.cine.reserva.dto.ReservaResponse;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class JdbcReservaRepository implements ReservaRepository {

    private static final String SELECT = """
            SELECT p.id, p.cliente_id, le.nombre || ' ' || le.apellido AS cliente_nombre, le.cedula,
                   p.fecha_reserva, p.fecha_funcion, p.fecha_cancelacion, p.estado, p.recargo
            FROM reserva p JOIN cliente le ON le.id = p.cliente_id
            """;

    private final DataSource dataSource;

    public JdbcReservaRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public long registrar(ReservaRequest datos) {
        String insertarReserva = "INSERT INTO reserva (cliente_id, fecha_funcion) VALUES (?, ?) RETURNING id";
        String insertarDetalle = "INSERT INTO reserva_detalle (reserva_id, pelicula_id, cantidad) VALUES (?, ?, ?)";
        // Descuento atómico: solo resta si alcanza. Si no alcanza, no actualiza ninguna fila.
        String descontar = """
                UPDATE pelicula SET boletos_disponibles = boletos_disponibles - ?
                WHERE id = ? AND boletos_disponibles >= ?""";

        try (Connection cn = dataSource.getConnection()) {
            cn.setAutoCommit(false); // A partir de aquí nada se guarda hasta el commit.
            try (PreparedStatement psReserva = cn.prepareStatement(insertarReserva);
                 PreparedStatement psDetalle = cn.prepareStatement(insertarDetalle);
                 PreparedStatement psDescontar = cn.prepareStatement(descontar)) {

                psReserva.setLong(1, datos.clienteId());
                psReserva.setDate(2, Date.valueOf(datos.fechaFuncion()));
                long id;
                try (ResultSet rs = psReserva.executeQuery()) {
                    rs.next();
                    id = rs.getLong(1);
                }

                for (int i = 0; i < datos.detalles().size(); i++) {
                    ReservaRequest.Detalle d = datos.detalles().get(i);
                    psDescontar.setInt(1, d.cantidad());
                    psDescontar.setLong(2, d.peliculaId());
                    psDescontar.setInt(3, d.cantidad());
                    if (psDescontar.executeUpdate() == 0) {
                        // No alcanzan los boletos (o la película no existe): se deshace TODO lo anterior.
                        cn.rollback();
                        throw sinBoletos(cn, i, d);
                    }
                    psDetalle.setLong(1, id);
                    psDetalle.setLong(2, d.peliculaId());
                    psDetalle.setInt(3, d.cantidad());
                    psDetalle.executeUpdate();
                }

                cn.commit(); // Reserva, detalles y descuentos se guardan juntos.
                return id;
            } catch (SQLException | RuntimeException e) {
                cn.rollback();
                throw e;
            } finally {
                cn.setAutoCommit(true); // La conexión vuelve al pool en su estado normal.
            }
        } catch (SQLException e) {
            RuntimeException negocio = RestriccionesBd.traducir(e);
            throw negocio != null ? negocio : new AccesoDatosException("No se pudo registrar la reserva", e);
        }
    }

    @Override
    public boolean registrarCancelacion(long id, LocalDate fecha, BigDecimal recargo) {
        String cerrar = """
                UPDATE reserva SET estado = 'CANCELADA', fecha_cancelacion = ?, recargo = ?
                WHERE id = ? AND estado = 'ACTIVA'""";
        String reponer = """
                UPDATE pelicula l SET boletos_disponibles = l.boletos_disponibles + d.cantidad
                FROM reserva_detalle d WHERE d.reserva_id = ? AND d.pelicula_id = l.id""";
        try (Connection cn = dataSource.getConnection()) {
            cn.setAutoCommit(false);
            try (PreparedStatement psCerrar = cn.prepareStatement(cerrar);
                 PreparedStatement psReponer = cn.prepareStatement(reponer)) {
                psCerrar.setDate(1, Date.valueOf(fecha));
                psCerrar.setBigDecimal(2, recargo);
                psCerrar.setLong(3, id);
                if (psCerrar.executeUpdate() == 0) {
                    cn.rollback();
                    return false;
                }
                psReponer.setLong(1, id);
                psReponer.executeUpdate();
                cn.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                cn.rollback();
                throw e;
            } finally {
                cn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            RuntimeException negocio = RestriccionesBd.traducir(e);
            throw negocio != null ? negocio : new AccesoDatosException("No se pudo registrar la cancelación", e);
        }
    }

    @Override
    public List<ReservaResponse> listar(String estado) {
        String sql = SELECT + " WHERE (CAST(? AS TEXT) IS NULL OR p.estado = ?) ORDER BY p.fecha_reserva DESC, p.id DESC";
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, estado);
            ps.setString(2, estado);
            Map<Long, Fila> filas = new LinkedHashMap<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.put(rs.getLong("id"), leerFila(rs));
                }
            }
            Map<Long, List<ReservaResponse.Detalle>> detalles = detallesDe(cn, filas.keySet().stream().toList());
            return filas.values().stream().map(f -> f.armar(detalles.getOrDefault(f.id, List.of()))).toList();
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo listar las reservas", e);
        }
    }

    @Override
    public Optional<ReservaResponse> buscarPorId(long id) {
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(SELECT + " WHERE p.id = ?")) {
            ps.setLong(1, id);
            Fila fila;
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                fila = leerFila(rs);
            }
            return Optional.of(fila.armar(detallesDe(cn, List.of(id)).getOrDefault(id, List.of())));
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo buscar la reserva", e);
        }
    }

    @Override
    public int contarActivos(long clienteId) {
        String sql = "SELECT COUNT(*) FROM reserva WHERE cliente_id = ? AND estado = 'ACTIVA'";
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, clienteId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo contar las reservas del cliente", e);
        }
    }

    /** Arma el error de la fila i del FormArray: película inexistente (400) o sin boletos (409). */
    private RuntimeException sinBoletos(Connection cn, int i, ReservaRequest.Detalle d) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("SELECT titulo, boletos_disponibles FROM pelicula WHERE id = ?")) {
            ps.setLong(1, d.peliculaId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return new ValidacionException("detalles[" + i + "].peliculaId", "La película elegida no existe.");
                }
                int quedan = rs.getInt(2);
                String cuantos = quedan == 0 ? "No quedan boletos" : quedan == 1 ? "Solo queda 1 boleto"
                        : "Solo quedan " + quedan + " boletos";
                return new ConflictoException("detalles[" + i + "].cantidad", cuantos + " de «" + rs.getString(1) + "».");
            }
        }
    }

    private Map<Long, List<ReservaResponse.Detalle>> detallesDe(Connection cn, List<Long> ids) throws SQLException {
        Map<Long, List<ReservaResponse.Detalle>> mapa = new LinkedHashMap<>();
        if (ids.isEmpty()) {
            return mapa;
        }
        String sql = """
                SELECT d.reserva_id, d.pelicula_id, l.codigo, l.titulo, d.cantidad
                FROM reserva_detalle d JOIN pelicula l ON l.id = d.pelicula_id
                WHERE d.reserva_id = ANY (?) ORDER BY d.id""";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setArray(1, cn.createArrayOf("bigint", ids.toArray()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    mapa.computeIfAbsent(rs.getLong("reserva_id"), k -> new ArrayList<>())
                            .add(new ReservaResponse.Detalle(rs.getLong("pelicula_id"), rs.getString("codigo"),
                                    rs.getString("titulo"), rs.getInt("cantidad")));
                }
            }
        }
        return mapa;
    }

    private record Fila(long id, long clienteId, String clienteNombre, String cedula, LocalDate reserva,
                        LocalDate prevista, LocalDate real, String estado, BigDecimal recargo) {
        ReservaResponse armar(List<ReservaResponse.Detalle> detalles) {
            boolean vencida = "ACTIVA".equals(estado) && prevista.isBefore(LocalDate.now());
            return new ReservaResponse(id, clienteId, clienteNombre, cedula, reserva, prevista, real, estado, recargo,
                    vencida, detalles);
        }
    }

    private Fila leerFila(ResultSet rs) throws SQLException {
        Date real = rs.getDate("fecha_cancelacion");
        return new Fila(rs.getLong("id"), rs.getLong("cliente_id"), rs.getString("cliente_nombre"), rs.getString("cedula"),
                rs.getDate("fecha_reserva").toLocalDate(), rs.getDate("fecha_funcion").toLocalDate(),
                real == null ? null : real.toLocalDate(), rs.getString("estado"), rs.getBigDecimal("recargo"));
    }
}
