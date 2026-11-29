package com.sigeiv.dao;

import com.sigeiv.modelo.Kardex;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object para el Libro Mayor de Kardex (Fase 5 - RF-10, RNF-04).
 * Consume la vista analitica oficial vw_kardex_con_autorizaciones en PostgreSQL.
 */
public class KardexDAO {

    private final ConexionDB conexionDB = ConexionDB.getInstancia();

    private static final String BASE_SELECT =
        "SELECT id_kardex, id_producto, nombre_producto, codigo_sku, " +
        "       fecha_hora, id_movimiento, tipo_evento, numero_soporte, " +
        "       cantidad_entrada, cantidad_salida, saldo_stock, " +
        "       costo_unitario, costo_total_saldo, " +
        "       registrado_por, autorizado_por " +
        "FROM vw_kardex_con_autorizaciones ";

    private Kardex mapearKardex(ResultSet rs) throws SQLException {
        Kardex k = new Kardex();
        k.setIdKardex(rs.getInt("id_kardex"));
        k.setIdProducto(rs.getInt("id_producto"));
        k.setNombreProducto(rs.getString("nombre_producto"));
        k.setCodigoSku(rs.getString("codigo_sku"));
        k.setFechaHora(rs.getString("fecha_hora"));
        k.setIdMovimiento(rs.getInt("id_movimiento"));
        k.setTipoEvento(rs.getString("tipo_evento"));
        k.setNumeroSoporte(rs.getString("numero_soporte"));
        k.setCantidadEntrada(rs.getInt("cantidad_entrada"));
        k.setCantidadSalida(rs.getInt("cantidad_salida"));
        k.setSaldoStock(rs.getInt("saldo_stock"));
        k.setCostoUnitario(rs.getDouble("costo_unitario"));
        k.setCostoTotalSaldo(rs.getDouble("costo_total_saldo"));
        k.setRegistradoPor(rs.getString("registrado_por"));
        k.setAutorizadoPor(rs.getString("autorizado_por"));
        return k;
    }

    /**
     * Obtiene el historial cronológico completo de asientos Kardex de un producto específico (RF-10).
     */
    public List<Kardex> listarKardexPorProducto(int idProducto) {
        List<Kardex> lista = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE id_producto = ? ORDER BY id_kardex ASC";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProducto);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearKardex(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    /**
     * Lista todos los asientos de Kardex de todos los productos en orden descendente.
     */
    public List<Kardex> listarTodoKardex() {
        List<Kardex> lista = new ArrayList<>();
        String sql = BASE_SELECT + "ORDER BY id_kardex DESC";
        try (Connection conn = conexionDB.getConexion();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                lista.add(mapearKardex(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    /**
     * Filtra los asientos del Kardex por coincidencia case-insensitive en SKU, Nombre de Producto o Soporte.
     */
    public List<Kardex> buscarPorSkuONombre(String filtro) {
        List<Kardex> lista = new ArrayList<>();
        String sql = BASE_SELECT +
                     "WHERE codigo_sku ILIKE ? OR nombre_producto ILIKE ? OR numero_soporte ILIKE ? " +
                     "ORDER BY id_kardex DESC";
        String pattern = "%" + (filtro != null ? filtro.trim() : "") + "%";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearKardex(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    public int obtenerTotalEntradas(int idProducto) {
        String sql = "SELECT COALESCE(SUM(cantidad_entrada), 0) FROM kardex WHERE id_producto = ?";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProducto);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public int obtenerTotalSalidas(int idProducto) {
        String sql = "SELECT COALESCE(SUM(cantidad_salida), 0) FROM kardex WHERE id_producto = ?";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProducto);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public int contarAsientosTotales() {
        String sql = "SELECT COUNT(*) FROM kardex";
        try (Connection conn = conexionDB.getConexion();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }
}
