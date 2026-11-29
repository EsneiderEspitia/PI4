package com.sigeiv.controlador;

import com.sigeiv.dao.MovimientoInventarioDAO;
import com.sigeiv.modelo.DetalleMovimiento;
import com.sigeiv.modelo.MovimientoInventario;
import com.sigeiv.modelo.Usuario;

import java.util.List;

/**
 * Controlador de Logica de Negocio para el Subsistema de Movimientos de Inventario,
 * Documentos Soporte y Bandeja de Autorizaciones (Fase 2 / Fase 3 - OE2, OE3, RNF-05).
 */
public class MovimientoInventarioController {

    private final MovimientoInventarioDAO movimientoDAO = new MovimientoInventarioDAO();

    public static class ResultadoOperacion {
        private final boolean exito;
        private final String mensaje;

        private ResultadoOperacion(boolean exito, String mensaje) {
            this.exito = exito;
            this.mensaje = mensaje;
        }

        public static ResultadoOperacion ok(String mensaje) {
            return new ResultadoOperacion(true, mensaje);
        }

        public static ResultadoOperacion error(String mensaje) {
            return new ResultadoOperacion(false, mensaje);
        }

        public boolean isExito() {
            return exito;
        }

        public String getMensaje() {
            return mensaje;
        }
    }

    public List<MovimientoInventario> listarPendientes() {
        return movimientoDAO.listarPendientes();
    }

    public List<MovimientoInventario> listarHistorialReciente(int limite) {
        return movimientoDAO.listarHistorialMovimientos(limite);
    }

    public List<DetalleMovimiento> obtenerDetalles(int idMovimiento) {
        return movimientoDAO.listarDetalles(idMovimiento);
    }

    public String sugerirNumeroSoporte(String prefijo) {
        return movimientoDAO.generarNumeroSoporteSugerido(prefijo);
    }

    /**
     * RF-05: Radica Entrada por Lote de Produccion (ENT_PROD).
     * Actores facultados para radicar: Admin (1), Jefe Produccion (2), Almacen (3).
     */
    public ResultadoOperacion radicarEntradaProduccion(String numDoc, Usuario usuario, String observaciones,
                                                       List<DetalleMovimiento> detalles) {
        if (usuario == null || (usuario.getIdRol() != 1 && usuario.getIdRol() != 2 && usuario.getIdRol() != 3)) {
            return ResultadoOperacion.error("Acceso denegado: Solo Almacén, Producción o Gerencia pueden radicar lotes de producción.");
        }
        return radicarDocumentoInterno("ENT_PROD", numDoc, usuario, observaciones, detalles,
            "Orden de Entrada por Lote de Producción radicada en estado PENDIENTE.\n" +
            "Requiere aprobación del Jefe de Producción / Calidad en la Bandeja de Autorizaciones.");
    }

    /**
     * RF-07: Radica Devolucion de Cliente con Dictamen (DEV_CLIE).
     * Actores facultados: Admin (1), Jefe Produccion (2), Almacen (3), Asesor Comercial (4).
     */
    public ResultadoOperacion radicarDevolucionCliente(String numDoc, Usuario usuario, String observaciones,
                                                       List<DetalleMovimiento> detalles) {
        if (usuario == null || usuario.getIdRol() == 5) {
            return ResultadoOperacion.error("Acceso denegado: El rol Auditor es de solo consulta.");
        }
        return radicarDocumentoInterno("DEV_CLIE", numDoc, usuario, observaciones, detalles,
            "Solicitud de Devolución radicada en estado PENDIENTE.\n" +
            "Requiere dictamen técnico y aprobación del Jefe de Producción / Calidad.");
    }

    /**
     * RF-09: Radica Baja por Merma Tecnica / Averia (BAJ_MERM).
     * Actores facultados: Admin (1), Jefe Produccion (2), Almacen (3).
     */
    public ResultadoOperacion radicarBajaMerma(String numDoc, Usuario usuario, String observaciones,
                                               List<DetalleMovimiento> detalles) {
        if (usuario == null || (usuario.getIdRol() != 1 && usuario.getIdRol() != 2 && usuario.getIdRol() != 3)) {
            return ResultadoOperacion.error("Acceso denegado: Solo Producción, Almacén o Gerencia pueden solicitar bajas técnicas.");
        }
        if (observaciones == null || observaciones.trim().length() < 8) {
            return ResultadoOperacion.error("Debe especificar la causal técnica detallada de la baja (mínimo 8 caracteres).");
        }
        return radicarDocumentoInterno("BAJ_MERM", numDoc, usuario, observaciones, detalles,
            "Acta de Baja por Merma radicada en estado PENDIENTE.\n" +
            "Requiere aprobación indelegable del Administrador / Gerente General.");
    }

    /**
     * RF-08: Solicita Ajuste por Inventario Fisico mediante el Stored Procedure sp_solicitar_ajuste_inventario.
     * Actores facultados: Admin (1), Encargado de Almacen (3).
     */
    public ResultadoOperacion radicarAjusteFisico(int idProducto, int conteoFisico, Usuario usuario,
                                                  String observaciones, String numDocOpcional) {
        if (usuario == null || (usuario.getIdRol() != 1 && usuario.getIdRol() != 3)) {
            return ResultadoOperacion.error("Control Interno: Solo Encargado de Almacén o Administrador pueden radicar actas de conteo físico.");
        }
        if (idProducto <= 0) {
            return ResultadoOperacion.error("Debe seleccionar un producto válido.");
        }
        if (conteoFisico < 0) {
            return ResultadoOperacion.error("El conteo físico no puede ser negativo.");
        }
        if (observaciones == null || observaciones.trim().length() < 6) {
            return ResultadoOperacion.error("Debe documentar la justificación de causa raíz del descuadre físico.");
        }
        try {
            String[] res = movimientoDAO.solicitarAjusteViaSP(idProducto, conteoFisico, usuario.getIdUsuario(), observaciones, numDocOpcional);
            return ResultadoOperacion.ok(
                "¡ACTA DE AJUSTE RADICADA MEDIANTE PROCEDIMIENTO ALMACENADO!\n\n" +
                "Documento Soporte: " + res[1] + "\n" +
                "Clasificación Automática: " + res[2] + " de " + res[3] + " unidades.\n" +
                "Estado: PENDIENTE (congelado hasta aprobación indelegable de Gerencia General)."
            );
        } catch (Exception e) {
            return ResultadoOperacion.error("No se pudo radicar el ajuste físico:\n" + e.getMessage());
        }
    }

    private ResultadoOperacion radicarDocumentoInterno(String codigoTipo, String numDoc, Usuario usuario,
                                                       String observaciones, List<DetalleMovimiento> detalles,
                                                       String mensajeExito) {
        if (numDoc == null || numDoc.trim().isEmpty()) {
            return ResultadoOperacion.error("El número de documento soporte es obligatorio.");
        }
        if (detalles == null || detalles.isEmpty()) {
            return ResultadoOperacion.error("Debe incluir al menos un asador/producto en el detalle.");
        }
        try {
            movimientoDAO.registrarMovimientoPendiente(codigoTipo, numDoc.trim(), usuario.getIdUsuario(), observaciones, detalles);
            return ResultadoOperacion.ok("Documento Soporte " + numDoc.trim() + " registrado.\n\n" + mensajeExito);
        } catch (Exception e) {
            return ResultadoOperacion.error("Error al radicar documento:\n" + e.getMessage());
        }
    }

    /**
     * Valida permisos jerarquicos y autoriza formalmente un documento soporte mediante Stored Procedure.
     */
    public ResultadoOperacion autorizarMovimiento(int idMovimiento, Usuario usuarioLogueado) {
        if (usuarioLogueado == null) {
            return ResultadoOperacion.error("No hay una sesion de usuario activa.");
        }

        MovimientoInventario mov = movimientoDAO.buscarPorId(idMovimiento);
        if (mov == null) {
            return ResultadoOperacion.error("El movimiento seleccionado no existe en la base de datos.");
        }

        if (!mov.isPendiente()) {
            return ResultadoOperacion.error("El documento ya se encuentra en estado: " + mov.getEstadoAutorizacion());
        }

        String codTipo = mov.getCodigoTipoMovimiento();
        int rolUsuario = usuarioLogueado.getIdRol();
        boolean esAdmin = (rolUsuario == 1);
        boolean puedeAutorizar = usuarioLogueado.isPuedeAutorizar() || esAdmin;

        if (!puedeAutorizar) {
            return ResultadoOperacion.error("Tu cuenta de usuario no tiene facultades de autorizacion (puede_autorizar = false).");
        }

        String rolRequeridoTexto;
        boolean rolValido;

        if ("ENT_PROD".equalsIgnoreCase(codTipo) || "DEV_CLIE".equalsIgnoreCase(codTipo)) {
            rolValido = esAdmin || (rolUsuario == 2);
            rolRequeridoTexto = "Jefe de Produccion y Calidad o Administrador";
        } else if ("AJU_FISI".equalsIgnoreCase(codTipo) || "BAJ_MERM".equalsIgnoreCase(codTipo)) {
            rolValido = esAdmin;
            rolRequeridoTexto = "Administrador / Gerente General (Autorizacion Indelegable)";
        } else if ("SAL_VENT".equalsIgnoreCase(codTipo)) {
            rolValido = esAdmin || (rolUsuario == 4);
            rolRequeridoTexto = "Asesor Comercial / Ventas o Administrador";
        } else {
            rolValido = esAdmin;
            rolRequeridoTexto = "Administrador / Gerente General";
        }

        if (!rolValido) {
            return ResultadoOperacion.error(
                "ACCESO DENEGADO POR CONTROL INTERNO:\n\n" +
                "El documento soporte " + mov.getNumeroDocumentoSoporte() + " (" + mov.getNombreTipoMovimiento() + ")\n" +
                "requiere autorizacion exclusiva de: " + rolRequeridoTexto + ".\n\n" +
                "Tu rol actual es: " + obtenerNombreRol(rolUsuario) + "."
            );
        }

        try {
            boolean exito = movimientoDAO.autorizarMovimiento(idMovimiento, usuarioLogueado.getIdUsuario());
            if (exito) {
                return ResultadoOperacion.ok(
                    "¡DOCUMENTO AUTORIZADO EXITOSAMENTE!\n\n" +
                    "Documento Soporte: " + mov.getNumeroDocumentoSoporte() + "\n" +
                    "Tipo: " + mov.getNombreTipoMovimiento() + "\n" +
                    "Autorizado por: " + usuarioLogueado.getNombreUsuario() + " [" + obtenerNombreRol(rolUsuario) + "]\n\n" +
                    "El stock fisico en bodega ha sido actualizado, el asiento oficial en Kardex\n" +
                    "y la pista en Auditoria Forense han quedado sellados en PostgreSQL."
                );
            } else {
                return ResultadoOperacion.error("No fue posible completar la autorizacion del documento.");
            }
        } catch (Exception e) {
            return ResultadoOperacion.error("Error durante la autorizacion transaccional:\n" + e.getMessage());
        }
    }

    /**
     * Valida permisos jerarquicos y rechaza un documento soporte con causal obligatoria.
     */
    public ResultadoOperacion rechazarMovimiento(int idMovimiento, Usuario usuarioLogueado, String motivoRechazo) {
        if (usuarioLogueado == null) {
            return ResultadoOperacion.error("No hay una sesion de usuario activa.");
        }

        if (motivoRechazo == null || motivoRechazo.trim().isEmpty()) {
            return ResultadoOperacion.error("Debe proporcionar una justificacion tecnica obligatoria para el rechazo.");
        }

        MovimientoInventario mov = movimientoDAO.buscarPorId(idMovimiento);
        if (mov == null) {
            return ResultadoOperacion.error("El movimiento seleccionado no existe.");
        }

        if (!mov.isPendiente()) {
            return ResultadoOperacion.error("El documento ya no esta en estado PENDIENTE.");
        }

        int rolUsuario = usuarioLogueado.getIdRol();
        boolean esAdmin = (rolUsuario == 1);
        boolean puedeAutorizar = usuarioLogueado.isPuedeAutorizar() || esAdmin;

        if (!puedeAutorizar) {
            return ResultadoOperacion.error("Tu cuenta no cuenta con permisos para rechazar o emitir dictamenes de documentos soporte.");
        }

        // Control de jerarquia por tipo de documento tambien al rechazar
        String codTipo = mov.getCodigoTipoMovimiento();
        boolean rolValido;
        if ("ENT_PROD".equalsIgnoreCase(codTipo) || "DEV_CLIE".equalsIgnoreCase(codTipo)) {
            rolValido = esAdmin || (rolUsuario == 2);
        } else if ("SAL_VENT".equalsIgnoreCase(codTipo)) {
            rolValido = esAdmin || (rolUsuario == 4);
        } else {
            rolValido = esAdmin;
        }
        if (!rolValido) {
            return ResultadoOperacion.error("Tu rol (" + obtenerNombreRol(rolUsuario) + ") no tiene facultad sobre este tipo de documento soporte.");
        }

        try {
            boolean exito = movimientoDAO.rechazarMovimiento(idMovimiento, usuarioLogueado.getIdUsuario(), motivoRechazo.trim());
            if (exito) {
                return ResultadoOperacion.ok(
                    "El documento soporte " + mov.getNumeroDocumentoSoporte() + " ha sido RECHAZADO.\n\n" +
                    "Causal tecnica registrada en auditoria: \"" + motivoRechazo.trim() + "\"\n" +
                    "No se alteraron las existencias del inventario."
                );
            } else {
                return ResultadoOperacion.error("No se pudo completar el rechazo del documento.");
            }
        } catch (Exception e) {
            return ResultadoOperacion.error("Error al procesar el rechazo:\n" + e.getMessage());
        }
    }

    private String obtenerNombreRol(int idRol) {
        switch (idRol) {
            case 1: return "Administrador / Gerente";
            case 2: return "Jefe de Produccion";
            case 3: return "Encargado de Almacen";
            case 4: return "Asesor Comercial";
            case 5: return "Auditor / Consultor";
            default: return "Rol " + idRol;
        }
    }
}
