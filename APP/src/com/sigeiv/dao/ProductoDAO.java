package com.sigeiv.dao;

import com.sigeiv.modelo.Producto;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object para la entidad Producto.
 * Implementa operaciones CRUD, validacion de SKU unico, borrado logico (activo=false)
 * y busquedas case-insensitive (ILIKE) sobre la tabla 'producto' en PostgreSQL.
 */
public class ProductoDAO {

    private final ConexionDB conexionDB = ConexionDB.getInstancia();

    public boolean insertar(Producto p) {
        String sql = "INSERT INTO producto (codigo_sku, nombre_producto, dimensiones, costo_estandar, precio, stock_actual, stock_minimo, id_categoria, id_proveedor, img_url, activo) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getCodigoSku() != null ? p.getCodigoSku().trim() : "");
            ps.setString(2, p.getNombreProducto());
            ps.setString(3, p.getDimensiones() != null ? p.getDimensiones().trim() : "");
            ps.setDouble(4, p.getCostoEstandar());
            ps.setDouble(5, p.getPrecio());
            ps.setInt(6, p.getStockActual());
            ps.setInt(7, p.getStockMinimo());
            ps.setInt(8, p.getIdCategoria());
            ps.setInt(9, p.getIdProveedor());
            ps.setString(10, p.getImgUrl());
            ps.setBoolean(11, p.isActivo());
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) p.setIdProducto(rs.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public boolean actualizar(Producto p) {
        String sql = "UPDATE producto SET codigo_sku=?, nombre_producto=?, dimensiones=?, costo_estandar=?, precio=?, stock_actual=?, stock_minimo=?, id_categoria=?, id_proveedor=?, img_url=?, activo=? WHERE id_producto=?";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getCodigoSku() != null ? p.getCodigoSku().trim() : "");
            ps.setString(2, p.getNombreProducto());
            ps.setString(3, p.getDimensiones() != null ? p.getDimensiones().trim() : "");
            ps.setDouble(4, p.getCostoEstandar());
            ps.setDouble(5, p.getPrecio());
            ps.setInt(6, p.getStockActual());
            ps.setInt(7, p.getStockMinimo());
            ps.setInt(8, p.getIdCategoria());
            ps.setInt(9, p.getIdProveedor());
            ps.setString(10, p.getImgUrl());
            ps.setBoolean(11, p.isActivo());
            ps.setInt(12, p.getIdProducto());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    /**
     * Verifica si un codigo SKU ya existe en otro producto (RF-04).
     */
    public boolean existeSku(String sku, int idExcluir) {
        if (sku == null || sku.trim().isEmpty()) return false;
        String sql = "SELECT 1 FROM producto WHERE UPPER(codigo_sku) = UPPER(?) AND id_producto <> ? LIMIT 1";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sku.trim());
            ps.setInt(2, idExcluir);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    /**
     * Borrado logico del producto (RF-04): activo = false.
     */
    public boolean eliminar(int id) {
        String sql = "UPDATE producto SET activo = ? WHERE id_producto = ?";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, false);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public Producto buscarPorId(int id) {
        String sql = "SELECT * FROM producto WHERE id_producto = ?";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public List<Producto> listarTodos() {
        List<Producto> lista = new ArrayList<>();
        String sql = "SELECT * FROM producto WHERE activo = TRUE ORDER BY nombre_producto";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return lista;
    }

    /** Busca productos activos por nombre o codigo SKU (case-insensitive) */
    public List<Producto> buscarPorNombre(String nombre) {
        List<Producto> lista = new ArrayList<>();
        String sql = "SELECT * FROM producto WHERE activo = TRUE AND (nombre_producto ILIKE ? OR codigo_sku ILIKE ?) ORDER BY nombre_producto";
        String patron = "%" + (nombre != null ? nombre.trim() : "") + "%";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, patron);
            ps.setString(2, patron);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return lista;
    }

    /** Filtra productos activos por categoria */
    public List<Producto> buscarPorCategoria(int idCategoria) {
        List<Producto> lista = new ArrayList<>();
        String sql = "SELECT * FROM producto WHERE activo = TRUE AND id_categoria = ? ORDER BY nombre_producto";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCategoria);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return lista;
    }

    /** Filtra productos activos por proveedor */
    public List<Producto> buscarPorProveedor(int idProveedor) {
        List<Producto> lista = new ArrayList<>();
        String sql = "SELECT * FROM producto WHERE activo = TRUE AND id_proveedor = ? ORDER BY nombre_producto";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProveedor);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return lista;
    }

    /** Lista productos activos con stock bajo (stock_actual <= stock_minimo) */
    public List<Producto> productosStockBajo() {
        List<Producto> lista = new ArrayList<>();
        String sql = "SELECT * FROM producto WHERE activo = TRUE AND stock_actual <= stock_minimo ORDER BY stock_actual ASC";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return lista;
    }

    /** Actualiza el stock de un producto (descuenta cantidad vendida) */
    public boolean actualizarStock(int idProducto, int cantidadVendida) {
        String sql = "UPDATE producto SET stock_actual = stock_actual - ? WHERE id_producto = ? AND stock_actual >= ?";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cantidadVendida);
            ps.setInt(2, idProducto);
            ps.setInt(3, cantidadVendida);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    /** Incrementa el stock de un producto (agrega cantidad comprada) */
    public boolean actualizarStockCompra(int idProducto, int cantidadComprada) {
        String sql = "UPDATE producto SET stock_actual = stock_actual + ? WHERE id_producto = ?";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cantidadComprada);
            ps.setInt(2, idProducto);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    private Producto mapear(ResultSet rs) throws SQLException {
        String codigoSku = "";
        String dimensiones = "";
        double costoEstandar = 0.0;
        boolean activo = true;

        try { codigoSku = rs.getString("codigo_sku"); if (codigoSku == null) codigoSku = ""; } catch (SQLException ignored) {}
        try { dimensiones = rs.getString("dimensiones"); if (dimensiones == null) dimensiones = ""; } catch (SQLException ignored) {}
        try { costoEstandar = rs.getDouble("costo_estandar"); } catch (SQLException ignored) {}
        try { activo = rs.getBoolean("activo"); } catch (SQLException ignored) {}

        return new Producto(
            rs.getInt("id_producto"),
            codigoSku,
            rs.getString("nombre_producto"),
            dimensiones,
            costoEstandar,
            rs.getDouble("precio"),
            rs.getInt("stock_actual"),
            rs.getInt("stock_minimo"),
            rs.getInt("id_categoria"),
            rs.getInt("id_proveedor"),
            rs.getString("img_url"),
            activo
        );
    }
}
