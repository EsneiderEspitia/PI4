package com.sigeiv.dao;

import com.sigeiv.modelo.Compra;
import com.sigeiv.modelo.DetalleCompra;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object para la entidad Compra.
 * Implementa operaciones CRUD, compras transaccionales ACID y trazabilidad en Kardex/Auditoria.
 */
public class CompraDAO {

    private final ConexionDB conexionDB = ConexionDB.getInstancia();

    public boolean insertar(Compra c) {
        String sql = "INSERT INTO compra (fecha, total, id_proveedor, id_usuario) VALUES (?, ?, ?, ?)";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setTimestamp(1, new Timestamp(c.getFecha().getTime()));
            ps.setDouble(2, c.getTotal());
            ps.setInt(3, c.getIdProveedor());
            ps.setInt(4, c.getIdUsuario());
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) c.setIdCompra(rs.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public boolean actualizar(Compra c) {
        String sql = "UPDATE compra SET fecha=?, total=?, id_proveedor=?, id_usuario=? WHERE id_compra=?";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, new Timestamp(c.getFecha().getTime()));
            ps.setDouble(2, c.getTotal());
            ps.setInt(3, c.getIdProveedor());
            ps.setInt(4, c.getIdUsuario());
            ps.setInt(5, c.getIdCompra());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public boolean eliminar(int id) {
        String sql = "DELETE FROM compra WHERE id_compra = ?";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public Compra buscarPorId(int id) {
        String sql = "SELECT * FROM compra WHERE id_compra = ?";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public List<Compra> listarTodos() {
        List<Compra> lista = new ArrayList<>();
        String sql = "SELECT * FROM compra ORDER BY fecha DESC";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return lista;
    }

    public List<Compra> buscarPorFechas(java.util.Date inicio, java.util.Date fin) {
        List<Compra> lista = new ArrayList<>();
        String sql = "SELECT * FROM compra WHERE fecha BETWEEN ? AND ? ORDER BY fecha DESC";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, new Timestamp(inicio.getTime()));
            ps.setTimestamp(2, new Timestamp(fin.getTime()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return lista;
    }

    public double totalComprasPorFechas(java.util.Date inicio, java.util.Date fin) {
        String sql = "SELECT COALESCE(SUM(total), 0) AS total FROM compra WHERE fecha BETWEEN ? AND ?";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, new Timestamp(inicio.getTime()));
            ps.setTimestamp(2, new Timestamp(fin.getTime()));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getDouble("total");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    private Compra mapear(ResultSet rs) throws SQLException {
        return new Compra(
            rs.getInt("id_compra"),
            rs.getTimestamp("fecha"),
            rs.getDouble("total"),
            rs.getInt("id_proveedor"),
            rs.getInt("id_usuario")
        );
    }

    /**
     * Registra una compra completa con sus detalles, incrementa el stock de inventario,
     * asienta trazabilidad en Kardex y registra evento en Auditoria de forma atomica (ACID).
     */
    public boolean registrarCompraTransaccional(Compra c, List<DetalleCompra> detalles) {
        if (detalles == null || detalles.isEmpty()) return false;

        String sqlCompra = "INSERT INTO compra (fecha, total, id_proveedor, id_usuario) VALUES (?, ?, ?, ?)";
        String sqlDetalle = "INSERT INTO detalle_compra (id_compra, id_producto, cantidad, precio_unitario) VALUES (?, ?, ?, ?)";
        String sqlStock = "UPDATE producto SET stock_actual = stock_actual + ? WHERE id_producto = ? RETURNING stock_actual";

        try (Connection conn = conexionDB.getConexion()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            try {
                conn.setAutoCommit(false);

                // 1. Insertar cabecera de compra
                int idCompraGenerada;
                try (PreparedStatement psCompra = conn.prepareStatement(sqlCompra, Statement.RETURN_GENERATED_KEYS)) {
                    psCompra.setTimestamp(1, new Timestamp(c.getFecha().getTime()));
                    psCompra.setDouble(2, c.getTotal());
                    psCompra.setInt(3, c.getIdProveedor());
                    psCompra.setInt(4, c.getIdUsuario());
                    int filas = psCompra.executeUpdate();
                    if (filas == 0) {
                        conn.rollback();
                        return false;
                    }
                    try (ResultSet rs = psCompra.getGeneratedKeys()) {
                        if (rs.next()) {
                            idCompraGenerada = rs.getInt(1);
                            c.setIdCompra(idCompraGenerada);
                        } else {
                            conn.rollback();
                            return false;
                        }
                    }
                }

                // 2. Documento de entrada por abastecimiento en movimiento_inventario
                Integer idTipoEntrada = null;
                try (PreparedStatement psTipo = conn.prepareStatement("SELECT id_tipo_movimiento FROM tipo_movimiento WHERE codigo_movimiento = 'ENT_PROD' LIMIT 1");
                     ResultSet rsTipo = psTipo.executeQuery()) {
                    if (rsTipo.next()) idTipoEntrada = rsTipo.getInt(1);
                }

                Integer idMovimientoGenerado = null;
                String numDocCompra = "COMP-ENT-" + idCompraGenerada;
                if (idTipoEntrada != null) {
                    String sqlMov = "INSERT INTO movimiento_inventario (numero_documento_soporte, fecha_hora, id_tipo_movimiento, id_usuario_creador, id_usuario_autorizador, estado_autorizacion, fecha_autorizacion, observaciones) " +
                                    "VALUES (?, CURRENT_TIMESTAMP, ?, ?, ?, 'APROBADO', CURRENT_TIMESTAMP, ?)";
                    try (PreparedStatement psMov = conn.prepareStatement(sqlMov, Statement.RETURN_GENERATED_KEYS)) {
                        psMov.setString(1, numDocCompra);
                        psMov.setInt(2, idTipoEntrada);
                        psMov.setInt(3, c.getIdUsuario());
                        psMov.setInt(4, c.getIdUsuario());
                        psMov.setString(5, "Ingreso a bodega por Orden de Compra #" + idCompraGenerada);
                        psMov.executeUpdate();
                        try (ResultSet rsMov = psMov.getGeneratedKeys()) {
                            if (rsMov.next()) idMovimientoGenerado = rsMov.getInt(1);
                        }
                    }
                }

                String sqlDetMov = "INSERT INTO detalle_movimiento (id_movimiento, id_producto, cantidad, costo_unitario, saldo_resultante) VALUES (?, ?, ?, ?, ?)";
                String sqlKardex = "INSERT INTO kardex (id_producto, fecha_hora, id_movimiento, tipo_evento, numero_soporte, cantidad_entrada, cantidad_salida, saldo_stock, costo_unitario, costo_total_saldo) " +
                                   "VALUES (?, CURRENT_TIMESTAMP, ?, 'ENT_COMP', ?, ?, 0, ?, ?, ?)";

                // 3. Insertar detalles e incrementar stock + Kardex
                try (PreparedStatement psDetalle = conn.prepareStatement(sqlDetalle);
                     PreparedStatement psStock = conn.prepareStatement(sqlStock);
                     PreparedStatement psDetMov = idMovimientoGenerado != null ? conn.prepareStatement(sqlDetMov) : null;
                     PreparedStatement psKardex = idMovimientoGenerado != null ? conn.prepareStatement(sqlKardex) : null) {

                    for (DetalleCompra det : detalles) {
                        det.setIdCompra(idCompraGenerada);
                        psDetalle.setInt(1, idCompraGenerada);
                        psDetalle.setInt(2, det.getIdProducto());
                        psDetalle.setInt(3, det.getCantidad());
                        psDetalle.setDouble(4, det.getPrecioUnitario());
                        psDetalle.executeUpdate();

                        psStock.setInt(1, det.getCantidad());
                        psStock.setInt(2, det.getIdProducto());

                        int nuevoStock = 0;
                        try (ResultSet rsStk = psStock.executeQuery()) {
                            if (rsStk.next()) nuevoStock = rsStk.getInt("stock_actual");
                        }

                        if (idMovimientoGenerado != null) {
                            psDetMov.setInt(1, idMovimientoGenerado);
                            psDetMov.setInt(2, det.getIdProducto());
                            psDetMov.setInt(3, det.getCantidad());
                            psDetMov.setDouble(4, det.getPrecioUnitario());
                            psDetMov.setInt(5, nuevoStock);
                            psDetMov.executeUpdate();

                            psKardex.setInt(1, det.getIdProducto());
                            psKardex.setInt(2, idMovimientoGenerado);
                            psKardex.setString(3, numDocCompra);
                            psKardex.setInt(4, det.getCantidad());
                            psKardex.setInt(5, nuevoStock);
                            psKardex.setDouble(6, det.getPrecioUnitario());
                            psKardex.setDouble(7, nuevoStock * det.getPrecioUnitario());
                            psKardex.executeUpdate();
                        }
                    }
                }

                String sqlAud = "INSERT INTO auditoria (fecha_hora, id_usuario, accion, tabla_afectada, id_registro_afectado, detalle) " +
                                "VALUES (CURRENT_TIMESTAMP, ?, 'COMPRA', 'compra', ?, ?)";
                try (PreparedStatement psAud = conn.prepareStatement(sqlAud)) {
                    psAud.setInt(1, c.getIdUsuario());
                    psAud.setInt(2, idCompraGenerada);
                    psAud.setString(3, "Compra #" + idCompraGenerada + " registrada por $" + String.format("%,.0f", c.getTotal()) +
                        " (" + numDocCompra + ") con ingreso en Kardex.");
                    psAud.executeUpdate();
                }

                conn.commit();
                return true;
            } catch (SQLException e) {
                try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
                e.printStackTrace();
                return false;
            } finally {
                try { conn.setAutoCommit(originalAutoCommit); } catch (SQLException e) { e.printStackTrace(); }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
