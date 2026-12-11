package edu.uio.cine.director.repository;

import edu.uio.cine.director.dto.DirectorResponse;
import edu.uio.cine.director.model.Director;
import edu.uio.cine.comun.AccesoDatosException;
import edu.uio.cine.comun.RestriccionesBd;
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
public class JdbcDirectorRepository implements DirectorRepository {

    private final DataSource dataSource;

    public JdbcDirectorRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<DirectorResponse> listarConTotales() {
        String sql = """
                SELECT a.id, a.nombre, a.nacionalidad, COUNT(l.id) AS total_peliculas
                FROM director a LEFT JOIN pelicula l ON l.director_id = a.id
                GROUP BY a.id, a.nombre, a.nacionalidad
                ORDER BY a.nombre""";
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<DirectorResponse> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(new DirectorResponse(rs.getLong("id"), rs.getString("nombre"),
                        rs.getString("nacionalidad"), rs.getInt("total_peliculas")));
            }
            return lista;
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo listar los directores", e);
        }
    }

    @Override
    public Optional<Director> buscarPorId(long id) {
        return buscarUno("SELECT id, nombre, nacionalidad FROM director WHERE id = ?", ps -> ps.setLong(1, id));
    }

    @Override
    public Optional<Director> buscarPorNombre(String nombre) {
        return buscarUno("SELECT id, nombre, nacionalidad FROM director WHERE lower(nombre) = lower(?)",
                ps -> ps.setString(1, nombre.trim()));
    }

    @Override
    public Director guardar(Director a) {
        String sql = "INSERT INTO director (nombre, nacionalidad) VALUES (?, ?) RETURNING id";
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, a.nombre());
            ps.setString(2, a.nacionalidad());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new Director(rs.getLong(1), a.nombre(), a.nacionalidad());
            }
        } catch (SQLException e) {
            RuntimeException negocio = RestriccionesBd.traducir(e);
            throw negocio != null ? negocio : new AccesoDatosException("No se pudo guardar el director", e);
        }
    }

    private interface Parametros {
        void aplicar(PreparedStatement ps) throws SQLException;
    }

    private Optional<Director> buscarUno(String sql, Parametros parametros) {
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            parametros.aplicar(ps);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next()
                        ? Optional.of(new Director(rs.getLong("id"), rs.getString("nombre"), rs.getString("nacionalidad")))
                        : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo buscar el director", e);
        }
    }
}
