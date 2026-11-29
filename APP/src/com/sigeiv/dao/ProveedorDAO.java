package com.sigeiv.dao;

import com.sigeiv.modelo.Proveedor;
import java.sql.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Data Access Object para la entidad Proveedor con cache en memoria para alto rendimiento.
 * Elimina latencias repetitivas de red en combos y catalogos.
 */
public class ProveedorDAO {

    private final ConexionDB conexionDB = ConexionDB.getInstancia();
    private static volatile List<Proveedor> cacheProveedores = null;

    public static void invalidarCache() {
        cacheProveedores = null;
    }

    public boolean insertar(Proveedor p) {
        String sql = "INSERT INTO proveedor (empresa, contacto, telefono) VALUES (?, ?, ?)";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getEmpresa());
            ps.setString(2, p.getContacto());
            ps.setString(3, p.getTelefono());
            int filas = ps.executeUpdate();
            if (filas > 0) {
                ResultSet rs = ps.getGeneratedKeys();
                if (rs.next()) p.setIdProveedor(rs.getInt(1));
                invalidarCache();
                return true;
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public boolean actualizar(Proveedor p) {
        String sql = "UPDATE proveedor SET empresa=?, contacto=?, telefono=? WHERE id_proveedor=?";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getEmpresa());
            ps.setString(2, p.getContacto());
            ps.setString(3, p.getTelefono());
            ps.setInt(4, p.getIdProveedor());
            boolean ok = ps.executeUpdate() > 0;
            if (ok) invalidarCache();
            return ok;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public boolean eliminar(int id) {
        String sql = "DELETE FROM proveedor WHERE id_proveedor = ?";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            boolean ok = ps.executeUpdate() > 0;
            if (ok) invalidarCache();
            return ok;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public Proveedor buscarPorId(int id) {
        if (cacheProveedores != null) {
            for (Proveedor p : cacheProveedores) {
                if (p.getIdProveedor() == id) return p;
            }
        }
        String sql = "SELECT * FROM proveedor WHERE id_proveedor = ?";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapear(rs);
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public List<Proveedor> listarTodos() {
        if (cacheProveedores != null) {
            return new ArrayList<>(cacheProveedores);
        }
        List<Proveedor> lista = new ArrayList<>();
        String sql = "SELECT * FROM proveedor ORDER BY empresa";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
            cacheProveedores = Collections.unmodifiableList(new ArrayList<>(lista));
        } catch (SQLException e) { e.printStackTrace(); }
        return lista;
    }

    public List<Proveedor> buscarPorNombre(String nombre) {
        List<Proveedor> lista = new ArrayList<>();
        String sql = "SELECT * FROM proveedor WHERE empresa ILIKE ? OR contacto ILIKE ? ORDER BY empresa";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + nombre + "%");
            ps.setString(2, "%" + nombre + "%");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return lista;
    }

    private Proveedor mapear(ResultSet rs) throws SQLException {
        return new Proveedor(
            rs.getInt("id_proveedor"),
            rs.getString("empresa"),
            rs.getString("contacto"),
            rs.getString("telefono")
        );
    }
}
