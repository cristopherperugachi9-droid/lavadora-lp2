package edu.uio.cine.lavadora.repository;

import edu.uio.cine.comun.AccesoDatosException;
import edu.uio.cine.lavadora.model.Bahia;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JdbcBahiaRepository implements BahiaRepository {

    private static final RowMapper<Bahia> FILA = (rs, n) ->
            new Bahia(rs.getLong("id"), rs.getString("nombre"), rs.getBigDecimal("tarifa"));

    private final JdbcClient jdbc;

    public JdbcBahiaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Bahia> listar() {
        try {
            return jdbc.sql("SELECT id, nombre, tarifa FROM bahia ORDER BY nombre").query(FILA).list();
        } catch (DataAccessException e) {
            throw new AccesoDatosException("No se pudo listar las bahías", e);
        }
    }

    @Override
    public Optional<Bahia> buscarYBloquear(long id) {
        try {
            return jdbc.sql("SELECT id, nombre, tarifa FROM bahia WHERE id = :id FOR UPDATE")
                    .param("id", id).query(FILA).optional();
        } catch (DataAccessException e) {
            throw new AccesoDatosException("No se pudo buscar la bahía", e);
        }
    }
}
