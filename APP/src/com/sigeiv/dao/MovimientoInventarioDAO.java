package com.sigeiv.dao;

import com.sigeiv.modelo.DetalleMovimiento;
import com.sigeiv.modelo.MovimientoInventario;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object para la gestion transaccional de Movimientos de Inventario,
 * Documentos Soporte, Stored Procedures y Asentamiento en Kardex (Fase 2 / Fase 3 - OE2, OE3, RNF-04, RNF-06).
 */
public class MovimientoInventarioDAO {

    private final ConexionDB conexionDB = ConexionDB.getInstancia();

    private String limpiarMensajePostgres(SQLException e) {
        String msg = e.getMessage();
        if (msg == null) return "Error desconocido de base de datos.";
        if (msg.startsWith("ERROR: ")) {
            msg = msg.substring(7);
        }
        int whereIdx = msg.indexOf("\n  Where:");
        if (whereIdx < 0) whereIdx = msg.indexOf("Where:");
        if (whereIdx > 0) {
            msg = msg.substring(0, whereIdx);
        }
        return msg.trim();
    }

    /**
     * Lista todos los movimientos de inventario que estan en estado 'PENDIENTE'.
     */
    public List<MovimientoInventario> listarPendientes() {
        List<MovimientoInventario> lista = new ArrayList<>();
        String sql = "SELECT m.id_movimiento, m.numero_documento_soporte, m.fecha_hora, m.id_tipo_movimiento, " +
                     "       t.codigo_movimiento, t.descripcion AS desc_tipo, t.naturaleza_afectacion, t.rol_autorizador_requerido, " +
                     "       m.id_usuario_creador, u.nombre_usuario AS creador_nombre, " +
                     "       m.id_usuario_autorizador, m.estado_autorizacion, m.fecha_autorizacion, m.observaciones " +
                     "FROM movimiento_inventario m " +
                     "JOIN tipo_movimiento t ON m.id_tipo_movimiento = t.id_tipo_movimiento " +
                     "JOIN usuario u ON m.id_usuario_creador = u.id_usuario " +
                     "WHERE m.estado_autorizacion = 'PENDIENTE' " +
                     "ORDER BY m.fecha_hora DESC, m.id_movimiento DESC";

        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(mapearMovimiento(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    /**
     * Lista el historial reciente de todos los documentos soporte (PENDIENTE, APROBADO, RECHAZADO).
     */
    public List<MovimientoInventario> listarHistorialMovimientos(int limite) {
        List<MovimientoInventario> lista = new ArrayList<>();
        String sql = "SELECT m.id_movimiento, m.numero_documento_soporte, m.fecha_hora, m.id_tipo_movimiento, " +
                     "       t.codigo_movimiento, t.descripcion AS desc_tipo, t.naturaleza_afectacion, t.rol_autorizador_requerido, " +
                     "       m.id_usuario_creador, u.nombre_usuario AS creador_nombre, " +
                     "       m.id_usuario_autorizador, COALESCE(ua.nombre_usuario, '') AS autorizador_nombre, " +
                     "       m.estado_autorizacion, m.fecha_autorizacion, m.observaciones " +
                     "FROM movimiento_inventario m " +
                     "JOIN tipo_movimiento t ON m.id_tipo_movimiento = t.id_tipo_movimiento " +
                     "JOIN usuario u ON m.id_usuario_creador = u.id_usuario " +
                     "LEFT JOIN usuario ua ON m.id_usuario_autorizador = ua.id_usuario " +
                     "ORDER BY m.id_movimiento DESC LIMIT ?";

        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(limite, 10));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MovimientoInventario m = mapearMovimiento(rs);
                    String autNom = rs.getString("autorizador_nombre");
                    if (autNom != null && !autNom.isEmpty()) {
                        m.setObservaciones((m.getObservaciones() != null ? m.getObservaciones() : "") +
                            " | Autorizador: " + autNom);
                    }
                    lista.add(m);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    private MovimientoInventario mapearMovimiento(ResultSet rs) throws SQLException {
        MovimientoInventario m = new MovimientoInventario();
        m.setIdMovimiento(rs.getInt("id_movimiento"));
        m.setNumeroDocumentoSoporte(rs.getString("numero_documento_soporte"));
        m.setFechaHora(rs.getString("fecha_hora"));
        m.setIdTipoMovimiento(rs.getInt("id_tipo_movimiento"));
        m.setCodigoTipoMovimiento(rs.getString("codigo_movimiento"));
        m.setNombreTipoMovimiento(rs.getString("desc_tipo"));
        m.setNaturalezaAfectacion(rs.getString("naturaleza_afectacion"));
        m.setRolAutorizadorRequerido(rs.getString("rol_autorizador_requerido"));
        m.setIdUsuarioCreador(rs.getInt("id_usuario_creador"));
        m.setNombreUsuarioCreador(rs.getString("creador_nombre"));
        m.setIdUsuarioAutorizador((Integer) rs.getObject("id_usuario_autorizador"));
        m.setEstadoAutorizacion(rs.getString("estado_autorizacion"));
        m.setFechaAutorizacion(rs.getString("fecha_autorizacion"));
        m.setObservaciones(rs.getString("observaciones"));
        return m;
    }

    /**
     * Lista los renglones (detalles) de productos de un movimiento especifico.
     */
    public List<DetalleMovimiento> listarDetalles(int idMovimiento) {
        List<DetalleMovimiento> lista = new ArrayList<>();
        String sql = "SELECT d.id_detalle_movimiento, d.id_movimiento, d.id_producto, " +
                     "       p.nombre_producto, p.codigo_sku, p.stock_actual, " +
                     "       d.cantidad, d.costo_unitario, d.saldo_resultante " +
                     "FROM detalle_movimiento d " +
                     "JOIN producto p ON d.id_producto = p.id_producto " +
                     "WHERE d.id_movimiento = ? " +
                     "ORDER BY d.id_detalle_movimiento ASC";

        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idMovimiento);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DetalleMovimiento det = new DetalleMovimiento();
                    det.setIdDetalleMovimiento(rs.getInt("id_detalle_movimiento"));
                    det.setIdMovimiento(rs.getInt("id_movimiento"));
                    det.setIdProducto(rs.getInt("id_producto"));
                    det.setNombreProducto(rs.getString("nombre_producto"));
                    det.setCodigoSku(rs.getString("codigo_sku"));
                    det.setStockActualBodega(rs.getInt("stock_actual"));
                    det.setCantidad(rs.getInt("cantidad"));
                    det.setCostoUnitario(rs.getDouble("costo_unitario"));
                    det.setSaldoResultante(rs.getInt("saldo_resultante"));
                    lista.add(det);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    /**
     * Busca un movimiento por su ID con sus datos de cabecera completos.
     */
    public MovimientoInventario buscarPorId(int idMovimiento) {
        String sql = "SELECT m.id_movimiento, m.numero_documento_soporte, m.fecha_hora, m.id_tipo_movimiento, " +
                     "       t.codigo_movimiento, t.descripcion AS desc_tipo, t.naturaleza_afectacion, t.rol_autorizador_requerido, " +
                     "       m.id_usuario_creador, u.nombre_usuario AS creador_nombre, " +
                     "       m.id_usuario_autorizador, m.estado_autorizacion, m.fecha_autorizacion, m.observaciones " +
                     "FROM movimiento_inventario m " +
                     "JOIN tipo_movimiento t ON m.id_tipo_movimiento = t.id_tipo_movimiento " +
                     "JOIN usuario u ON m.id_usuario_creador = u.id_usuario " +
                     "WHERE m.id_movimiento = ?";

        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idMovimiento);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    MovimientoInventario m = mapearMovimiento(rs);
                    m.setDetalles(listarDetalles(idMovimiento));
                    return m;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Genera un numero consecutivo sugerido para un prefijo de documento soporte (ej. OP-2026-0006).
     */
    public String generarNumeroSoporteSugerido(String prefijo) {
        String sql = "SELECT COUNT(*) + 1 FROM movimiento_inventario WHERE numero_documento_soporte ILIKE ?";
        int anio = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR);
        String base = prefijo + "-" + anio + "-";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, base + "%");
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int seq = rs.getInt(1);
                    String candidato = String.format("%s%04d", base, seq);
                    // Evitar colisiones por documentos borrados o manuales
                    while (existeNumeroDocumento(candidato)) {
                        seq++;
                        candidato = String.format("%s%04d", base, seq);
                    }
                    return candidato;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return base + String.format("%04d", (int)(System.currentTimeMillis() % 10000));
    }

    public boolean existeNumeroDocumento(String numDoc) {
        if (numDoc == null || numDoc.trim().isEmpty()) return false;
        String sql = "SELECT 1 FROM movimiento_inventario WHERE UPPER(numero_documento_soporte) = UPPER(?) LIMIT 1";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, numDoc.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Radica un nuevo documento soporte (ENT_PROD, DEV_CLIE, BAJ_MERM) en estado PENDIENTE
     * mediante transaccion ACID (sin modificar el stock hasta ser aprobado en la bandeja).
     */
    public int registrarMovimientoPendiente(String codigoTipoMovimiento, String numeroDocumentoSoporte,
                                            int idUsuarioCreador, String observaciones,
                                            List<DetalleMovimiento> detalles) throws Exception {
        if (detalles == null || detalles.isEmpty()) {
            throw new Exception("Debe agregar al menos un producto al documento soporte.");
        }
        if (numeroDocumentoSoporte == null || numeroDocumentoSoporte.trim().isEmpty()) {
            throw new Exception("El numero de documento soporte es obligatorio.");
        }
        String docTrim = numeroDocumentoSoporte.trim();
        if (existeNumeroDocumento(docTrim)) {
            throw new Exception("Ya existe un documento soporte registrado con el numero: " + docTrim);
        }

        try (Connection conn = conexionDB.getConexion()) {
            boolean autoCommitOriginal = conn.getAutoCommit();
            try {
                conn.setAutoCommit(false);

                int idTipo;
                String sqlTipo = "SELECT id_tipo_movimiento FROM tipo_movimiento WHERE UPPER(codigo_movimiento) = UPPER(?)";
                try (PreparedStatement psTipo = conn.prepareStatement(sqlTipo)) {
                    psTipo.setString(1, codigoTipoMovimiento);
                    try (ResultSet rs = psTipo.executeQuery()) {
                        if (!rs.next()) {
                            throw new Exception("Tipo de movimiento '" + codigoTipoMovimiento + "' no existe.");
                        }
                        idTipo = rs.getInt(1);
                    }
                }

                // Si es baja por merma, validar preventivamente que no exceda el stock en bodega
                if ("BAJ_MERM".equalsIgnoreCase(codigoTipoMovimiento)) {
                    String sqlStock = "SELECT stock_actual, nombre_producto FROM producto WHERE id_producto = ?";
                    try (PreparedStatement psStk = conn.prepareStatement(sqlStock)) {
                        for (DetalleMovimiento det : detalles) {
                            psStk.setInt(1, det.getIdProducto());
                            try (ResultSet rs = psStk.executeQuery()) {
                                if (rs.next()) {
                                    int disp = rs.getInt("stock_actual");
                                    if (det.getCantidad() > disp) {
                                        throw new Exception("No puede solicitar baja de " + det.getCantidad() +
                                            " uds. para " + rs.getString("nombre_producto") +
                                            " (Stock disponible en bodega: " + disp + ").");
                                    }
                                }
                            }
                        }
                    }
                }

                int idMovimientoCreado;
                String sqlCab = "INSERT INTO movimiento_inventario (numero_documento_soporte, fecha_hora, id_tipo_movimiento, id_usuario_creador, estado_autorizacion, observaciones) " +
                                "VALUES (?, CURRENT_TIMESTAMP, ?, ?, 'PENDIENTE', ?)";
                try (PreparedStatement psCab = conn.prepareStatement(sqlCab, Statement.RETURN_GENERATED_KEYS)) {
                    psCab.setString(1, docTrim);
                    psCab.setInt(2, idTipo);
                    psCab.setInt(3, idUsuarioCreador);
                    psCab.setString(4, observaciones != null ? observaciones.trim() : "");
                    psCab.executeUpdate();
                    try (ResultSet rs = psCab.getGeneratedKeys()) {
                        if (!rs.next()) throw new Exception("No se pudo generar el ID del documento soporte.");
                        idMovimientoCreado = rs.getInt(1);
                    }
                }

                String sqlDet = "INSERT INTO detalle_movimiento (id_movimiento, id_producto, cantidad, costo_unitario, saldo_resultante) VALUES (?, ?, ?, ?, 0)";
                try (PreparedStatement psDet = conn.prepareStatement(sqlDet)) {
                    for (DetalleMovimiento det : detalles) {
                        psDet.setInt(1, idMovimientoCreado);
                        psDet.setInt(2, det.getIdProducto());
                        psDet.setInt(3, det.getCantidad());
                        psDet.setDouble(4, det.getCostoUnitario());
                        psDet.executeUpdate();
                    }
                }

                String sqlAud = "INSERT INTO auditoria (fecha_hora, id_usuario, accion, tabla_afectada, id_registro_afectado, detalle) " +
                                "VALUES (CURRENT_TIMESTAMP, ?, 'CREACION', 'movimiento_inventario', ?, ?)";
                try (PreparedStatement psAud = conn.prepareStatement(sqlAud)) {
                    psAud.setInt(1, idUsuarioCreador);
                    psAud.setInt(2, idMovimientoCreado);
                    psAud.setString(3, "Radicacion de documento soporte " + docTrim + " (" + codigoTipoMovimiento + "). Estado: PENDIENTE.");
                    psAud.executeUpdate();
                }

                conn.commit();
                return idMovimientoCreado;
            } catch (Exception e) {
                try { conn.rollback(); } catch (SQLException ignored) {}
                throw e;
            } finally {
                try { conn.setAutoCommit(autoCommitOriginal); } catch (SQLException ignored) {}
            }
        }
    }

    /**
     * Invoca al Procedimiento Almacenado sp_solicitar_ajuste_inventario (SCE2.19 - PDF S4).
     * Retorna [idMovimientoCreado, numeroDocGenerado, tipoAjuste, discrepancia].
     */
    public String[] solicitarAjusteViaSP(int idProducto, int conteoFisico, int idUsuarioCreador,
                                         String observaciones, String numeroDocOpcional) throws Exception {
        String sql = "SELECT id_movimiento_creado, numero_documento_generado, tipo_ajuste, discrepancia " +
                     "FROM sp_solicitar_ajuste_inventario(?, ?, ?, ?, ?)";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProducto);
            ps.setInt(2, conteoFisico);
            ps.setInt(3, idUsuarioCreador);
            ps.setString(4, observaciones != null ? observaciones.trim() : "");
            if (numeroDocOpcional == null || numeroDocOpcional.trim().isEmpty()) {
                ps.setNull(5, Types.VARCHAR);
            } else {
                ps.setString(5, numeroDocOpcional.trim());
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new String[]{
                        String.valueOf(rs.getInt("id_movimiento_creado")),
                        rs.getString("numero_documento_generado"),
                        rs.getString("tipo_ajuste"),
                        String.valueOf(rs.getInt("discrepancia"))
                    };
                }
            }
        } catch (SQLException e) {
            throw new Exception(limpiarMensajePostgres(e), e);
        }
        throw new Exception("El procedimiento almacenado no devolvio resultado.");
    }

    /**
     * Ejecuta la autorizacion ACID llamando al Procedimiento Almacenado oficial
     * sp_autorizar_movimiento_inventario en PostgreSQL (el cual impacta stock, asienta Kardex
     * y dispara automaticamente el trigger trg_auditoria_autorizaciones).
     */
    public boolean autorizarMovimiento(int idMovimiento, int idUsuarioAutorizador) throws Exception {
        String sql = "SELECT sp_autorizar_movimiento_inventario(?, ?)";
        try (Connection conn = conexionDB.getConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMovimiento);
            ps.setInt(2, idUsuarioAutorizador);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        } catch (SQLException e) {
            throw new Exception(limpiarMensajePostgres(e), e);
        }
    }

    /**
     * Rechaza un documento soporte con justificacion tecnica obligatoria.
     * Al actualizar estado_autorizacion a 'RECHAZADO', el trigger trg_auditoria_autorizaciones
     * asienta automaticamente el registro inmutable en la bitacora de AUDITORIA.
     */
    public boolean rechazarMovimiento(int idMovimiento, int idUsuarioAutorizador, String motivoRechazo) throws Exception {
        try (Connection conn = conexionDB.getConexion()) {
            boolean autoCommitOriginal = conn.getAutoCommit();
            try {
                conn.setAutoCommit(false);

                String sqlCheck = "SELECT estado_autorizacion, numero_documento_soporte FROM movimiento_inventario WHERE id_movimiento = ? FOR UPDATE";
                String numDoc;
                try (PreparedStatement psCheck = conn.prepareStatement(sqlCheck)) {
                    psCheck.setInt(1, idMovimiento);
                    try (ResultSet rs = psCheck.executeQuery()) {
                        if (!rs.next()) throw new Exception("El movimiento N.° " + idMovimiento + " no existe.");
                        String est = rs.getString("estado_autorizacion");
                        numDoc = rs.getString("numero_documento_soporte");
                        if (!"PENDIENTE".equalsIgnoreCase(est)) {
                            throw new Exception("El documento " + numDoc + " ya no se encuentra PENDIENTE.");
                        }
                    }
                }

                // Actualizar a RECHAZADO (dispara trg_auditoria_autorizaciones automaticamente)
                String sqlUpd = "UPDATE movimiento_inventario " +
                                "SET estado_autorizacion = 'RECHAZADO', " +
                                "    id_usuario_autorizador = ?, " +
                                "    fecha_autorizacion = CURRENT_TIMESTAMP, " +
                                "    observaciones = coalesce(observaciones, '') || ' [DICTAMEN RECHAZO: ' || ? || ']' " +
                                "WHERE id_movimiento = ?";
                try (PreparedStatement psUpd = conn.prepareStatement(sqlUpd)) {
                    psUpd.setInt(1, idUsuarioAutorizador);
                    psUpd.setString(2, motivoRechazo.trim());
                    psUpd.setInt(3, idMovimiento);
                    psUpd.executeUpdate();
                }

                conn.commit();
                return true;

            } catch (Exception e) {
                try { conn.rollback(); } catch (SQLException ignored) {}
                throw e;
            } finally {
                try { conn.setAutoCommit(autoCommitOriginal); } catch (SQLException ignored) {}
            }
        }
    }
}
