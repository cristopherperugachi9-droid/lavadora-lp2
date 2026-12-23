package edu.uio.cine.lavadora.repository;

import edu.uio.cine.comun.AccesoDatosException;
import edu.uio.cine.comun.RestriccionesBd;
import edu.uio.cine.lavadora.model.Bahia;
import edu.uio.cine.lavadora.model.EstadoTurno;
import edu.uio.cine.lavadora.model.Turno;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * SQL de la tabla turno. JdbcClient usa PreparedStatement por dentro (los :parametros nunca se concatenan)
 * y toma la conexión de la transacción que abrió @Transactional en el Service.
 */
@Repository
public class JdbcTurnoRepository implements TurnoRepository {

    private static final String SELECT = """
            SELECT t.id, t.codigo, t.placa, t.cliente_nombre, t.fecha_ingreso, t.minutos, t.estado,
                   b.id AS bahia_id, b.nombre AS bahia_nombre, b.tarifa AS bahia_tarifa
            FROM turno t JOIN bahia b ON b.id = t.bahia_id
            """;

    private static final RowMapper<Turno> FILA = (rs, n) -> new Turno(
            rs.getLong("id"), rs.getString("codigo"), rs.getString("placa"), rs.getString("cliente_nombre"),
            rs.getObject("fecha_ingreso", LocalDateTime.class), rs.getInt("minutos"),
            EstadoTurno.valueOf(rs.getString("estado")),
            new Bahia(rs.getLong("bahia_id"), rs.getString("bahia_nombre"), rs.getBigDecimal("bahia_tarifa")));

    private final JdbcClient jdbc;

    public JdbcTurnoRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Turno> listar() {
        return ejecutar("listar los turnos",
                () -> jdbc.sql(SELECT + "ORDER BY t.fecha_ingreso DESC, t.id DESC").query(FILA).list());
    }

    @Override
    public Optional<Turno> buscarPorId(long id) {
        return ejecutar("buscar el turno",
                () -> jdbc.sql(SELECT + "WHERE t.id = :id").param("id", id).query(FILA).optional());
    }

    @Override
    public Optional<Turno> buscarPorCodigo(String codigo) {
        return ejecutar("buscar el turno",
                () -> jdbc.sql(SELECT + "WHERE t.codigo = :codigo").param("codigo", codigo).query(FILA).optional());
    }

    @Override
    public boolean existeEnProceso(long bahiaId, Long turnoId) {
        // Los ids empiezan en 1, así que 0 significa "no excluir ninguno" (turno nuevo).
        return ejecutar("revisar la bahía", () -> jdbc.sql("""
                        SELECT EXISTS (SELECT 1 FROM turno
                                       WHERE bahia_id = :bahiaId AND estado = 'EN_PROCESO' AND id <> :turnoId)""")
                .param("bahiaId", bahiaId)
                .param("turnoId", turnoId == null ? 0L : turnoId)
                .query(Boolean.class).single());
    }

    @Override
    public long insertar(Turno t) {
        return ejecutar("guardar el turno", () -> conDatos(jdbc.sql("""
                INSERT INTO turno (codigo, placa, cliente_nombre, fecha_ingreso, minutos, estado, bahia_id)
                VALUES (:codigo, :placa, :cliente, :ingreso, :minutos, :estado, :bahiaId)
                RETURNING id"""), t).query(Long.class).single());
    }

    @Override
    public void actualizar(Turno t) {
        ejecutar("actualizar el turno", () -> conDatos(jdbc.sql("""
                UPDATE turno SET codigo = :codigo, placa = :placa, cliente_nombre = :cliente,
                       fecha_ingreso = :ingreso, minutos = :minutos, estado = :estado, bahia_id = :bahiaId
                WHERE id = :id"""), t).param("id", t.id()).update());
    }

    @Override
    public boolean eliminar(long id) {
        return ejecutar("eliminar el turno",
                () -> jdbc.sql("DELETE FROM turno WHERE id = :id").param("id", id).update()) > 0;
    }

    private static JdbcClient.StatementSpec conDatos(JdbcClient.StatementSpec sql, Turno t) {
        return sql.param("codigo", t.codigo())
                .param("placa", t.placa())
                .param("cliente", t.clienteNombre())
                .param("ingreso", t.fechaIngreso())
                .param("minutos", t.minutos())
                .param("estado", t.estado().name())
                .param("bahiaId", t.bahia().id());
    }

    /**
     * Ejecuta el SQL y traduce los errores: una violación de UNIQUE, CHECK o FK sale como
     * ConflictoException (409); cualquier otra falla de la base, como AccesoDatosException (500).
     */
    private static <T> T ejecutar(String accion, Supplier<T> sql) {
        try {
            return sql.get();
        } catch (DataAccessException e) {
            RuntimeException negocio = e.getMostSpecificCause() instanceof SQLException s
                    ? RestriccionesBd.traducir(s) : null;
            throw negocio != null ? negocio : new AccesoDatosException("No se pudo " + accion, e);
        }
    }
}
