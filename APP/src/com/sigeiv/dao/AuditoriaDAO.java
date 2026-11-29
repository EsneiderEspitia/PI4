package com.sigeiv.dao;

import com.sigeiv.modelo.Auditoria;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object para la Bitacora Inmutable de Auditoria Forense (Fase 6 - RF-12).
 * Registra y consulta operaciones sensibles del sistema garantizando trazabilidad total.
 */
public class AuditoriaDAO {

    private final ConexionDB conexionDB = ConexionDB.getInstancia();

    /**
     * Inserta un nuevo registro en la bitacora de auditoria.
     */
    public boolean insertar(Auditoria a) {
        String sql = "INSERT INTO auditoria (fecha_hora, id_usuario, accion, tabla_afectada, id_registro_afectado, detalle) " +
                     "VALUES (CURRENT_TIMESTAMP, ?, ?, ?, ?, ?)";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, a.getIdUsuario());
            ps.setString(2, a.getAccion());
            ps.setString(3, a.getTablaAfectada());
            ps.setInt(4, a.getIdRegistroAfectado());
            ps.setString(5, a.getDetalle());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Lista los ultimos eventos de auditoria ordenados descendentemente.
     */
    public List<Auditoria> listarAuditoria(int limite) {
        List<Auditoria> lista = new ArrayList<>();
        if (limite <= 0) limite = 100;

        String sql = "SELECT a.id_auditoria, a.fecha_hora, a.id_usuario, u.nombre_usuario, " +
                     "       a.accion, a.tabla_afectada, a.id_registro_afectado, a.detalle " +
                     "FROM auditoria a " +
                     "LEFT JOIN usuario u ON a.id_usuario = u.id_usuario " +
                     "ORDER BY a.id_auditoria DESC " +
                     "LIMIT ?";

        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Auditoria a = new Auditoria();
                    a.setIdAuditoria(rs.getInt("id_auditoria"));
                    a.setFechaHora(rs.getString("fecha_hora"));
                    a.setIdUsuario(rs.getInt("id_usuario"));
                    a.setNombreUsuario(rs.getString("nombre_usuario") != null ? rs.getString("nombre_usuario") : "Usuario #" + a.getIdUsuario());
                    a.setAccion(rs.getString("accion"));
                    a.setTablaAfectada(rs.getString("tabla_afectada"));
                    a.setIdRegistroAfectado(rs.getInt("id_registro_afectado"));
                    a.setDetalle(rs.getString("detalle"));
                    lista.add(a);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    /**
     * Cuenta el total de eventos registrados en la bitacora.
     */
    public int contarEventos() {
        String sql = "SELECT COUNT(*) FROM auditoria";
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
