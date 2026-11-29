package com.sigeiv.dao;

import com.sigeiv.modelo.Venta;
import com.sigeiv.modelo.DetalleVenta;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object para la entidad Venta.
 * Implementa operaciones CRUD, consultas de reportes y venta transaccional ACID
 * integrada con Kardex, documento de despacho (SAL_VENT) y auditoria forense.
 */
public class VentaDAO {

    private final ConexionDB conexionDB = ConexionDB.getInstancia();

    public boolean insertar(Venta v) {
        String sql = "INSERT INTO venta (fecha, id_cliente, id_usuario, total) VALUES (?, ?, ?, ?)";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setTimestamp(1, new Timestamp(v.getFecha().getTime()));
            ps.setInt(2, v.getIdCliente());
            ps.setInt(3, v.getIdUsuario());
            ps.setDouble(4, v.getTotal());
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) v.setIdVenta(rs.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public boolean actualizar(Venta v) {
        String sql = "UPDATE venta SET fecha=?, id_cliente=?, id_usuario=?, total=? WHERE id_venta=?";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, new Timestamp(v.getFecha().getTime()));
            ps.setInt(2, v.getIdCliente());
            ps.setInt(3, v.getIdUsuario());
            ps.setDouble(4, v.getTotal());
            ps.setInt(5, v.getIdVenta());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public boolean eliminar(int id) {
        String sql = "DELETE FROM venta WHERE id_venta = ?";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public Venta buscarPorId(int id) {
        String sql = "SELECT * FROM venta WHERE id_venta = ?";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public List<Venta> listarTodos() {
        List<Venta> lista = new ArrayList<>();
        String sql = "SELECT * FROM venta ORDER BY fecha DESC";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return lista;
    }

    public List<Venta> buscarPorFechas(java.util.Date inicio, java.util.Date fin) {
        List<Venta> lista = new ArrayList<>();
        String sql = "SELECT * FROM venta WHERE fecha BETWEEN ? AND ? ORDER BY fecha DESC";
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

    public double totalVentasPorFechas(java.util.Date inicio, java.util.Date fin) {
        String sql = "SELECT COALESCE(SUM(total), 0) AS total FROM venta WHERE fecha BETWEEN ? AND ?";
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

    public int contarVentasPorFechas(java.util.Date inicio, java.util.Date fin) {
        String sql = "SELECT COUNT(*) AS cantidad FROM venta WHERE fecha BETWEEN ? AND ?";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, new Timestamp(inicio.getTime()));
            ps.setTimestamp(2, new Timestamp(fin.getTime()));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("cantidad");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    private Venta mapear(ResultSet rs) throws SQLException {
        return new Venta(
            rs.getInt("id_venta"),
            rs.getTimestamp("fecha"),
            rs.getInt("id_cliente"),
            rs.getInt("id_usuario"),
            rs.getDouble("total")
        );
    }

    /**
     * Registra una venta completa con sus detalles, descuenta el stock de inventario,
     * emite su documento soporte de despacho (SAL_VENT), asienta en Kardex y sella Auditoria
     * de forma atomica dentro de una transaccion ACID.
     */
    public boolean registrarVentaTransaccional(Venta v, List<DetalleVenta> detalles) {
        if (detalles == null || detalles.isEmpty()) return false;

        String sqlVenta = "INSERT INTO venta (fecha, id_cliente, id_usuario, total) VALUES (?, ?, ?, ?)";
        String sqlDetalle = "INSERT INTO detalle_venta (id_venta, id_producto, cantidad, precio_unitario, subtotal) VALUES (?, ?, ?, ?, ?)";
        String sqlStock = "UPDATE producto SET stock_actual = stock_actual - ? WHERE id_producto = ? AND stock_actual >= ? RETURNING stock_actual, costo_estandar";

        try (Connection conn = conexionDB.getConexion()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            try {
                conn.setAutoCommit(false);

                // 1. Insertar cabecera de venta
                int idVentaGenerada;
                try (PreparedStatement psVenta = conn.prepareStatement(sqlVenta, Statement.RETURN_GENERATED_KEYS)) {
                    psVenta.setTimestamp(1, new Timestamp(v.getFecha().getTime()));
                    psVenta.setInt(2, v.getIdCliente());
                    psVenta.setInt(3, v.getIdUsuario());
                    psVenta.setDouble(4, v.getTotal());
                    int filasVenta = psVenta.executeUpdate();
                    if (filasVenta == 0) {
                        conn.rollback();
                        return false;
                    }
                    try (ResultSet rs = psVenta.getGeneratedKeys()) {
                        if (rs.next()) {
                            idVentaGenerada = rs.getInt(1);
                            v.setIdVenta(idVentaGenerada);
                        } else {
                            conn.rollback();
                            return false;
                        }
                    }
                }

                // 2. Crear documento soporte de despacho (SAL_VENT) sincronizado
                Integer idTipoVenta = null;
                try (PreparedStatement psTipo = conn.prepareStatement("SELECT id_tipo_movimiento FROM tipo_movimiento WHERE codigo_movimiento = 'SAL_VENT' LIMIT 1");
                     ResultSet rsTipo = psTipo.executeQuery()) {
                    if (rsTipo.next()) idTipoVenta = rsTipo.getInt(1);
                }

                Integer idMovimientoGenerado = null;
                String numRemision = "REM-VTA-" + idVentaGenerada;
                if (idTipoVenta != null) {
                    String sqlMov = "INSERT INTO movimiento_inventario (numero_documento_soporte, fecha_hora, id_tipo_movimiento, id_usuario_creador, id_usuario_autorizador, estado_autorizacion, fecha_autorizacion, observaciones) " +
                                    "VALUES (?, CURRENT_TIMESTAMP, ?, ?, ?, 'APROBADO', CURRENT_TIMESTAMP, ?)";
                    try (PreparedStatement psMov = conn.prepareStatement(sqlMov, Statement.RETURN_GENERATED_KEYS)) {
                        psMov.setString(1, numRemision);
                        psMov.setInt(2, idTipoVenta);
                        psMov.setInt(3, v.getIdUsuario());
                        psMov.setInt(4, v.getIdUsuario());
                        psMov.setString(5, "Remision de despacho por Venta #" + idVentaGenerada + " (RF-06)");
                        psMov.executeUpdate();
                        try (ResultSet rsMov = psMov.getGeneratedKeys()) {
                            if (rsMov.next()) idMovimientoGenerado = rsMov.getInt(1);
                        }
                    }
                }

                // 3. Insertar detalles, descontar stock y asentar Kardex
                String sqlDetMov = "INSERT INTO detalle_movimiento (id_movimiento, id_producto, cantidad, costo_unitario, saldo_resultante) VALUES (?, ?, ?, ?, ?)";
                String sqlKardex = "INSERT INTO kardex (id_producto, fecha_hora, id_movimiento, tipo_evento, numero_soporte, cantidad_entrada, cantidad_salida, saldo_stock, costo_unitario, costo_total_saldo) " +
                                   "VALUES (?, CURRENT_TIMESTAMP, ?, 'SAL_VENT', ?, 0, ?, ?, ?, ?)";

                try (PreparedStatement psDetalle = conn.prepareStatement(sqlDetalle);
                     PreparedStatement psStock = conn.prepareStatement(sqlStock);
                     PreparedStatement psDetMov = idMovimientoGenerado != null ? conn.prepareStatement(sqlDetMov) : null;
                     PreparedStatement psKardex = idMovimientoGenerado != null ? conn.prepareStatement(sqlKardex) : null) {

                    for (DetalleVenta det : detalles) {
                        det.setIdVenta(idVentaGenerada);
                        psDetalle.setInt(1, idVentaGenerada);
                        psDetalle.setInt(2, det.getIdProducto());
                        psDetalle.setInt(3, det.getCantidad());
                        psDetalle.setDouble(4, det.getPrecioUnitario());
                        psDetalle.setDouble(5, det.getSubtotal());
                        psDetalle.executeUpdate();

                        psStock.setInt(1, det.getCantidad());
                        psStock.setInt(2, det.getIdProducto());
                        psStock.setInt(3, det.getCantidad());

                        int nuevoStock;
                        double costoEstandar;
                        try (ResultSet rsStock = psStock.executeQuery()) {
                            if (!rsStock.next()) {
                                conn.rollback();
                                return false;
                            }
                            nuevoStock = rsStock.getInt("stock_actual");
                            costoEstandar = rsStock.getDouble("costo_estandar");
                        }

                        if (idMovimientoGenerado != null) {
                            psDetMov.setInt(1, idMovimientoGenerado);
                            psDetMov.setInt(2, det.getIdProducto());
                            psDetMov.setInt(3, det.getCantidad());
                            psDetMov.setDouble(4, costoEstandar);
                            psDetMov.setInt(5, nuevoStock);
                            psDetMov.executeUpdate();

                            psKardex.setInt(1, det.getIdProducto());
                            psKardex.setInt(2, idMovimientoGenerado);
                            psKardex.setString(3, numRemision);
                            psKardex.setInt(4, det.getCantidad());
                            psKardex.setInt(5, nuevoStock);
                            psKardex.setDouble(6, costoEstandar);
                            psKardex.setDouble(7, nuevoStock * costoEstandar);
                            psKardex.executeUpdate();
                        }
                    }
                }

                // 4. Registrar en Auditoria Forense
                String sqlAud = "INSERT INTO auditoria (fecha_hora, id_usuario, accion, tabla_afectada, id_registro_afectado, detalle) " +
                                "VALUES (CURRENT_TIMESTAMP, ?, 'VENTA', 'venta', ?, ?)";
                try (PreparedStatement psAud = conn.prepareStatement(sqlAud)) {
                    psAud.setInt(1, v.getIdUsuario());
                    psAud.setInt(2, idVentaGenerada);
                    psAud.setString(3, "Venta #" + idVentaGenerada + " facturada por $" + String.format("%,.0f", v.getTotal()) +
                        " con remision " + numRemision + " asentada en Kardex.");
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
