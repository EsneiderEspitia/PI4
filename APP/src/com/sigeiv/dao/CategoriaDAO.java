package com.sigeiv.dao;

import com.sigeiv.modelo.Categoria;
import java.sql.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Data Access Object para la entidad Categoria con cache en memoria para alto rendimiento.
 * Reduce latencia de red a 0ms en combos y catalogos repetitivos.
 */
public class CategoriaDAO {

    private final ConexionDB conexionDB = ConexionDB.getInstancia();
    private static volatile List<Categoria> cacheCategorias = null;

    public static void invalidarCache() {
        cacheCategorias = null;
    }

    public boolean insertar(Categoria c) {
        String sql = "INSERT INTO categoria (nombre_categoria, descripcion) VALUES (?, ?)";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, c.getNombreCategoria());
            ps.setString(2, c.getDescripcion());
            int filas = ps.executeUpdate();
            if (filas > 0) {
                ResultSet rs = ps.getGeneratedKeys();
                if (rs.next()) c.setIdCategoria(rs.getInt(1));
                invalidarCache();
                return true;
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public boolean actualizar(Categoria c) {
        String sql = "UPDATE categoria SET nombre_categoria=?, descripcion=? WHERE id_categoria=?";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, c.getNombreCategoria());
            ps.setString(2, c.getDescripcion());
            ps.setInt(3, c.getIdCategoria());
            boolean ok = ps.executeUpdate() > 0;
            if (ok) invalidarCache();
            return ok;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public boolean eliminar(int id) {
        String sql = "DELETE FROM categoria WHERE id_categoria = ?";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            boolean ok = ps.executeUpdate() > 0;
            if (ok) invalidarCache();
            return ok;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public Categoria buscarPorId(int id) {
        if (cacheCategorias != null) {
            for (Categoria c : cacheCategorias) {
                if (c.getIdCategoria() == id) return c;
            }
        }
        String sql = "SELECT * FROM categoria WHERE id_categoria = ?";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapear(rs);
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public List<Categoria> listarTodos() {
        if (cacheCategorias != null) {
            return new ArrayList<>(cacheCategorias);
        }
        List<Categoria> lista = new ArrayList<>();
        String sql = "SELECT * FROM categoria ORDER BY nombre_categoria";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
            cacheCategorias = Collections.unmodifiableList(new ArrayList<>(lista));
        } catch (SQLException e) { e.printStackTrace(); }
        return lista;
    }

    private Categoria mapear(ResultSet rs) throws SQLException {
        return new Categoria(
            rs.getInt("id_categoria"),
            rs.getString("nombre_categoria"),
            rs.getString("descripcion")
        );
    }
}
