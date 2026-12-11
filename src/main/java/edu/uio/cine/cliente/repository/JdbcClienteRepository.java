package edu.uio.cine.cliente.repository;

import edu.uio.cine.comun.AccesoDatosException;
import edu.uio.cine.comun.RestriccionesBd;
import edu.uio.cine.cliente.dto.ClienteResponse;
import edu.uio.cine.cliente.model.Cliente;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class JdbcClienteRepository implements ClienteRepository {

    private final DataSource dataSource;

    public JdbcClienteRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<ClienteResponse> listar(String texto) {
        String sql = """
                SELECT le.id, le.cedula, le.nombre, le.apellido, le.correo, le.telefono, le.fecha_registro,
                       COUNT(p.id) FILTER (WHERE p.estado = 'ACTIVA') AS activos
                FROM cliente le LEFT JOIN reserva p ON p.cliente_id = le.id
                WHERE CAST(? AS TEXT) IS NULL
                   OR lower(le.nombre || ' ' || le.apellido) LIKE '%' || lower(?) || '%'
                   OR le.cedula LIKE '%' || ? || '%'
                GROUP BY le.id
                ORDER BY le.apellido, le.nombre""";
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, texto);
            ps.setString(2, texto);
            ps.setString(3, texto);
            try (ResultSet rs = ps.executeQuery()) {
                List<ClienteResponse> lista = new ArrayList<>();
                while (rs.next()) {
                    lista.add(ClienteResponse.de(mapear(rs), rs.getInt("activos")));
                }
                return lista;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo listar los clientes", e);
        }
    }

    @Override
    public Optional<Cliente> buscarPorId(long id) {
        String sql = "SELECT id, cedula, nombre, apellido, correo, telefono, fecha_registro FROM cliente WHERE id = ?";
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo buscar el cliente", e);
        }
    }

    @Override
    public boolean existeCedula(String cedula) {
        return existe("SELECT EXISTS (SELECT 1 FROM cliente WHERE cedula = ?)", cedula);
    }

    @Override
    public boolean existeCorreo(String correo) {
        return existe("SELECT EXISTS (SELECT 1 FROM cliente WHERE lower(correo) = lower(?))", correo);
    }

    @Override
    public Cliente insertar(Cliente l) {
        String sql = """
                INSERT INTO cliente (cedula, nombre, apellido, correo, telefono)
                VALUES (?, ?, ?, ?, ?) RETURNING id, fecha_registro""";
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, l.cedula());
            ps.setString(2, l.nombre());
            ps.setString(3, l.apellido());
            ps.setString(4, l.correo());
            ps.setString(5, l.telefono());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new Cliente(rs.getLong(1), l.cedula(), l.nombre(), l.apellido(), l.correo(), l.telefono(),
                        rs.getDate(2).toLocalDate());
            }
        } catch (SQLException e) {
            RuntimeException negocio = RestriccionesBd.traducir(e);
            throw negocio != null ? negocio : new AccesoDatosException("No se pudo guardar el cliente", e);
        }
    }

    private boolean existe(String sql, String valor) {
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, valor);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBoolean(1);
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo verificar el cliente", e);
        }
    }

    private Cliente mapear(ResultSet rs) throws SQLException {
        return new Cliente(rs.getLong("id"), rs.getString("cedula"), rs.getString("nombre"), rs.getString("apellido"),
                rs.getString("correo"), rs.getString("telefono"), rs.getDate("fecha_registro").toLocalDate());
    }
}
