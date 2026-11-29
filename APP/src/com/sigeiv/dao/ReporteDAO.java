package com.sigeiv.dao;

import com.sigeiv.modelo.BajaMermaDTO;
import com.sigeiv.modelo.RotacionProductoDTO;
import com.sigeiv.modelo.ValorizacionInventarioDTO;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object para los Reportes Analiticos y Gerenciales de Inventario (Fase 6 - RF-12).
 * Ejecuta consultas agregadas multiplataforma (PostgreSQL y SQLite) sobre existencias, rotacion,
 * mermas tecnicas y valorizacion contable de producto terminado.
 */
public class ReporteDAO {

    private final ConexionDB conexionDB = ConexionDB.getInstancia();

    /**
     * Consulta la valorizacion economica consolidada del inventario por linea/categoria.
     * Calcula total de unidades, valorizacion a costo estandar de taller, valor a precio comercial
     * y margen bruto potencial.
     */
    public List<ValorizacionInventarioDTO> obtenerValorizacionPorCategoria() {
        List<ValorizacionInventarioDTO> lista = new ArrayList<>();
        String sql = "SELECT c.id_categoria, c.nombre_categoria, " +
                     "       COUNT(p.id_producto) AS total_referencias, " +
                     "       COALESCE(SUM(p.stock_actual), 0) AS total_unidades, " +
                     "       COALESCE(SUM(p.stock_actual * p.costo_estandar), 0) AS valor_costo_fabricacion, " +
                     "       COALESCE(SUM(p.stock_actual * p.precio), 0) AS valor_precio_comercial, " +
                     "       COALESCE(SUM(p.stock_actual * (p.precio - p.costo_estandar)), 0) AS margen_bruto " +
                     "FROM categoria c " +
                     "LEFT JOIN producto p ON c.id_categoria = p.id_categoria " +
                     "GROUP BY c.id_categoria, c.nombre_categoria " +
                     "ORDER BY valor_precio_comercial DESC";

        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                ValorizacionInventarioDTO dto = new ValorizacionInventarioDTO();
                dto.setIdCategoria(rs.getInt("id_categoria"));
                dto.setNombreCategoria(rs.getString("nombre_categoria"));
                dto.setTotalReferencias(rs.getInt("total_referencias"));
                dto.setTotalUnidadesStock(rs.getInt("total_unidades"));
                dto.setValorCostoFabricacion(rs.getDouble("valor_costo_fabricacion"));
                dto.setValorPrecioComercial(rs.getDouble("valor_precio_comercial"));
                dto.setMargenBrutoPotencial(rs.getDouble("margen_bruto"));
                lista.add(dto);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    /**
     * Consulta la rotacion de asadores y productos terminados.
     * Cruza el catalogo con los movimientos registrados en Kardex para clasificar referencias
     * de mayor rotacion vs modelos inmovilizados.
     */
    public List<RotacionProductoDTO> obtenerRotacionProductos() {
        List<RotacionProductoDTO> lista = new ArrayList<>();
        String sql = "SELECT p.id_producto, p.codigo_sku, p.nombre_producto, c.nombre_categoria, " +
                     "       p.stock_actual, p.stock_minimo, " +
                     "       COALESCE(SUM(k.cantidad_salida), 0) AS total_salidas, " +
                     "       COALESCE(SUM(k.cantidad_entrada), 0) AS total_entradas, " +
                     "       MAX(k.fecha_hora) AS ultimo_movimiento " +
                     "FROM producto p " +
                     "JOIN categoria c ON p.id_categoria = c.id_categoria " +
                     "LEFT JOIN kardex k ON p.id_producto = k.id_producto " +
                     "GROUP BY p.id_producto, p.codigo_sku, p.nombre_producto, c.nombre_categoria, p.stock_actual, p.stock_minimo " +
                     "ORDER BY total_salidas DESC, p.stock_actual ASC";

        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                RotacionProductoDTO dto = new RotacionProductoDTO(
                    rs.getInt("id_producto"),
                    rs.getString("codigo_sku") != null ? rs.getString("codigo_sku") : "",
                    rs.getString("nombre_producto"),
                    rs.getString("nombre_categoria"),
                    rs.getInt("stock_actual"),
                    rs.getInt("stock_minimo"),
                    rs.getInt("total_salidas"),
                    rs.getInt("total_entradas"),
                    rs.getString("ultimo_movimiento")
                );
                lista.add(dto);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    /**
     * Consulta el historial detallado de bajas tecnicas y mermas por averias (RF-09, RF-12).
     */
    public List<BajaMermaDTO> obtenerHistorialBajasYMermas() {
        List<BajaMermaDTO> lista = new ArrayList<>();
        String sql = "SELECT m.id_movimiento, m.numero_documento_soporte, m.fecha_hora, " +
                     "       p.codigo_sku, p.nombre_producto, " +
                     "       d.cantidad, d.costo_unitario, (d.cantidad * d.costo_unitario) AS perdida_total, " +
                     "       m.observaciones, " +
                     "       u_cre.nombre_usuario AS solicitado_por, " +
                     "       COALESCE(u_aut.nombre_usuario, 'Pendiente / En revision') AS autorizado_por, " +
                     "       m.estado_autorizacion " +
                     "FROM movimiento_inventario m " +
                     "JOIN tipo_movimiento t ON m.id_tipo_movimiento = t.id_tipo_movimiento " +
                     "JOIN detalle_movimiento d ON m.id_movimiento = d.id_movimiento " +
                     "JOIN producto p ON d.id_producto = p.id_producto " +
                     "JOIN usuario u_cre ON m.id_usuario_creador = u_cre.id_usuario " +
                     "LEFT JOIN usuario u_aut ON m.id_usuario_autorizador = u_aut.id_usuario " +
                     "WHERE t.codigo_movimiento = 'BAJ_MERM' " +
                     "ORDER BY m.fecha_hora DESC";

        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                BajaMermaDTO dto = new BajaMermaDTO(
                    rs.getInt("id_movimiento"),
                    rs.getString("numero_documento_soporte"),
                    rs.getString("fecha_hora"),
                    rs.getString("codigo_sku") != null ? rs.getString("codigo_sku") : "",
                    rs.getString("nombre_producto"),
                    rs.getInt("cantidad"),
                    rs.getDouble("costo_unitario"),
                    rs.getDouble("perdida_total"),
                    rs.getString("observaciones"),
                    rs.getString("solicitado_por"),
                    rs.getString("autorizado_por"),
                    rs.getString("estado_autorizacion")
                );
                lista.add(dto);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }
}
