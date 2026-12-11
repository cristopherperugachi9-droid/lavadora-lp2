package edu.uio.cine.pelicula.repository;

import edu.uio.cine.comun.AccesoDatosException;
import edu.uio.cine.comun.RestriccionesBd;
import edu.uio.cine.pelicula.model.Pelicula;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Acceso a la tabla pelicula con JDBC y PreparedStatement.
 * PreparedStatement envía los valores aparte del SQL, así un texto como "' OR 1=1 --" nunca se ejecuta (evita inyección SQL).
 */
@Repository
public class JdbcPeliculaRepository implements PeliculaRepository {

    private static final String SELECT = """
            SELECT l.id, l.codigo, l.titulo, l.director_id, a.nombre AS director_nombre, l.anio_estreno, l.genero,
                   l.precio_entrada, l.boletos_total, l.boletos_disponibles, l.origen, l.creado_en
            FROM pelicula l JOIN director a ON a.id = l.director_id
            """;

    // Filtro opcional: si el parámetro es NULL, la condición no filtra nada.
    private static final String FILTRO = """
            WHERE (CAST(? AS TEXT) IS NULL
                   OR lower(l.titulo) LIKE '%' || lower(?) || '%'
                   OR l.codigo LIKE '%' || ? || '%'
                   OR lower(a.nombre) LIKE '%' || lower(?) || '%')
              AND (CAST(? AS TEXT) IS NULL OR l.genero = ?)
            """;

    private final DataSource dataSource;

    public JdbcPeliculaRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Pelicula> buscar(String texto, String genero, int desde, int cantidad) {
        String sql = SELECT + FILTRO + " ORDER BY l.titulo, l.id LIMIT ? OFFSET ?";
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            int i = ponerFiltro(ps, texto, genero);
            ps.setInt(i++, cantidad);
            ps.setInt(i, desde);
            try (ResultSet rs = ps.executeQuery()) {
                List<Pelicula> peliculas = new ArrayList<>();
                while (rs.next()) {
                    peliculas.add(mapear(rs));
                }
                return peliculas;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo listar las películas", e);
        }
    }

    @Override
    public long contar(String texto, String genero) {
        String sql = "SELECT COUNT(*) FROM pelicula l JOIN director a ON a.id = l.director_id " + FILTRO;
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ponerFiltro(ps, texto, genero);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo contar las películas", e);
        }
    }

    @Override
    public Optional<Pelicula> buscarPorId(long id) {
        return buscarUno(SELECT + " WHERE l.id = ?", id);
    }

    @Override
    public Optional<Pelicula> buscarPorCodigo(String codigo) {
        return buscarUno(SELECT + " WHERE l.codigo = ?", codigo);
    }

    @Override
    public boolean existeCodigo(String codigo, Long excluirId) {
        String sql = "SELECT EXISTS (SELECT 1 FROM pelicula WHERE codigo = ? AND (CAST(? AS BIGINT) IS NULL OR id <> ?))";
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, codigo);
            ps.setObject(2, excluirId);
            ps.setObject(3, excluirId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBoolean(1);
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo verificar el código", e);
        }
    }

    @Override
    public Pelicula insertar(Pelicula l) {
        String sql = """
                INSERT INTO pelicula (codigo, titulo, director_id, anio_estreno, genero, precio_entrada,
                                   boletos_total, boletos_disponibles, origen)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id""";
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, l.codigo());
            ps.setString(2, l.titulo());
            ps.setLong(3, l.directorId());
            ps.setInt(4, l.anioEstreno());
            ps.setString(5, l.genero());
            ps.setBigDecimal(6, l.precioEntrada());
            ps.setInt(7, l.boletosTotal());
            ps.setInt(8, l.boletosDisponibles());
            ps.setString(9, l.origen().name());
            long id;
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                id = rs.getLong(1);
            }
            return buscarPorId(id).orElseThrow();
        } catch (SQLException e) {
            throw traducir(e, "No se pudo guardar la película");
        }
    }

    @Override
    public void actualizar(Pelicula l) {
        String sql = """
                UPDATE pelicula SET codigo = ?, titulo = ?, director_id = ?, anio_estreno = ?, genero = ?,
                                 precio_entrada = ?, boletos_total = ?, boletos_disponibles = ?
                WHERE id = ?""";
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, l.codigo());
            ps.setString(2, l.titulo());
            ps.setLong(3, l.directorId());
            ps.setInt(4, l.anioEstreno());
            ps.setString(5, l.genero());
            ps.setBigDecimal(6, l.precioEntrada());
            ps.setInt(7, l.boletosTotal());
            ps.setInt(8, l.boletosDisponibles());
            ps.setLong(9, l.id());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw traducir(e, "No se pudo actualizar la película " + l.id());
        }
    }

    @Override
    public boolean eliminar(long id) {
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement("DELETE FROM pelicula WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw traducir(e, "No se pudo eliminar la película " + id);
        }
    }

    @Override
    public boolean tieneReservas(long id) {
        String sql = "SELECT EXISTS (SELECT 1 FROM reserva_detalle WHERE pelicula_id = ?)";
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBoolean(1);
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo revisar las reservas de la película", e);
        }
    }

    private int ponerFiltro(PreparedStatement ps, String texto, String genero) throws SQLException {
        ps.setString(1, texto);
        ps.setString(2, texto);
        ps.setString(3, texto);
        ps.setString(4, texto);
        ps.setString(5, genero);
        ps.setString(6, genero);
        return 7;
    }

    private Optional<Pelicula> buscarUno(String sql, Object parametro) {
        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setObject(1, parametro);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo buscar la película", e);
        }
    }

    private RuntimeException traducir(SQLException e, String mensaje) {
        RuntimeException negocio = RestriccionesBd.traducir(e);
        return negocio != null ? negocio : new AccesoDatosException(mensaje, e);
    }

    static Pelicula mapear(ResultSet rs) throws SQLException {
        return new Pelicula(
                rs.getLong("id"),
                rs.getString("codigo"),
                rs.getString("titulo"),
                rs.getLong("director_id"),
                rs.getString("director_nombre"),
                rs.getInt("anio_estreno"),
                rs.getString("genero"),
                rs.getBigDecimal("precio_entrada"),
                rs.getInt("boletos_total"),
                rs.getInt("boletos_disponibles"),
                Pelicula.Origen.valueOf(rs.getString("origen")),
                rs.getTimestamp("creado_en").toLocalDateTime());
    }
}
