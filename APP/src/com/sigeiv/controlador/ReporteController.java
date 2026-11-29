package com.sigeiv.controlador;

import com.sigeiv.dao.AuditoriaDAO;
import com.sigeiv.dao.ClienteDAO;
import com.sigeiv.dao.DetalleVentaDAO;
import com.sigeiv.dao.ProductoDAO;
import com.sigeiv.dao.ReporteDAO;
import com.sigeiv.dao.VentaDAO;
import com.sigeiv.modelo.*;

import javax.swing.JTable;
import javax.swing.table.TableModel;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

/**
 * Controlador de logica de negocio para Reportes Comerciales, Analiticos y Forenses (Fase 6 - RF-12).
 * Consume DAOs especializados desacoplando la capa de presentacion Swing del acceso a datos.
 */
public class ReporteController {

    private final VentaDAO ventaDAO;
    private final DetalleVentaDAO detalleVentaDAO;
    private final ProductoDAO productoDAO;
    private final ClienteDAO clienteDAO;
    private final ReporteDAO reporteDAO;
    private final AuditoriaDAO auditoriaDAO;

    public ReporteController() {
        this.ventaDAO = new VentaDAO();
        this.detalleVentaDAO = new DetalleVentaDAO();
        this.productoDAO = new ProductoDAO();
        this.clienteDAO = new ClienteDAO();
        this.reporteDAO = new ReporteDAO();
        this.auditoriaDAO = new AuditoriaDAO();
    }

    // =========================================================================
    // 1. REPORTES DE VENTAS COMERCIALES (EXISTENTES)
    // =========================================================================

    public List<Venta> obtenerVentasPorRango(Date inicio, Date fin) {
        if (inicio == null || fin == null) return ventaDAO.listarTodos();
        return ventaDAO.buscarPorFechas(inicio, fin);
    }

    public double calcularTotalIngresos(Date inicio, Date fin) {
        return ventaDAO.totalVentasPorFechas(inicio, fin);
    }

    public int contarTotalVentas(Date inicio, Date fin) {
        return ventaDAO.contarVentasPorFechas(inicio, fin);
    }

    public double calcularTicketPromedio(Date inicio, Date fin) {
        int cantidad = contarTotalVentas(inicio, fin);
        if (cantidad <= 0) return 0.0;
        double total = calcularTotalIngresos(inicio, fin);
        return total / cantidad;
    }

    public List<Object[]> obtenerTopProductos(int limite) {
        if (limite <= 0) limite = 10;
        return detalleVentaDAO.productosMasVendidos(limite);
    }

    // =========================================================================
    // 2. REPORTES ANALÍTICOS Y GERENCIALES (FASE 6 - RF-12)
    // =========================================================================

    /**
     * Consulta la valorización económica consolidada del inventario por categoría.
     */
    public List<ValorizacionInventarioDTO> obtenerValorizacionPorCategoria() {
        return reporteDAO.obtenerValorizacionPorCategoria();
    }

    /**
     * Consulta el análisis de rotación de asadores y productos terminados.
     */
    public List<RotacionProductoDTO> obtenerRotacionProductos() {
        return reporteDAO.obtenerRotacionProductos();
    }

    /**
     * Consulta el historial detallado de bajas por mermas y averías técnicas.
     */
    public List<BajaMermaDTO> obtenerHistorialBajasYMermas() {
        return reporteDAO.obtenerHistorialBajasYMermas();
    }

    /**
     * Consulta la bitácora inmutable de auditoría forense.
     */
    public List<Auditoria> obtenerBitacoraAuditoria(int limite) {
        return auditoriaDAO.listarAuditoria(limite);
    }

    public int contarEventosAuditoria() {
        return auditoriaDAO.contarEventos();
    }

    // =========================================================================
    // 3. EXPORTACIÓN DE REPORTES (CSV / EXCEL COMPATIBLE)
    // =========================================================================

    /**
     * Exporta el contenido completo de un JTable a un archivo CSV delimitado por comas.
     * Compatible con Microsoft Excel, LibreOffice Calc y visores de datos.
     */
    public boolean exportarTablaACSV(JTable tabla, File archivoDestino) throws Exception {
        if (tabla == null || archivoDestino == null) return false;

        TableModel modelo = tabla.getModel();
        int columnas = modelo.getColumnCount();
        int filas = modelo.getRowCount();

        try (BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(archivoDestino), StandardCharsets.UTF_8))) {

            // Escribir BOM UTF-8 para que Excel reconozca tildes y caracteres especiales
            bw.write("\uFEFF");

            // Escribir encabezados
            for (int c = 0; c < columnas; c++) {
                String nombreCol = modelo.getColumnName(c);
                bw.write("\"" + nombreCol.replace("\"", "\"\"") + "\"");
                if (c < columnas - 1) bw.write(";");
            }
            bw.newLine();

            // Escribir filas
            for (int f = 0; f < filas; f++) {
                for (int c = 0; c < columnas; c++) {
                    Object val = modelo.getValueAt(f, c);
                    String texto = val != null ? val.toString() : "";
                    bw.write("\"" + texto.replace("\"", "\"\"") + "\"");
                    if (c < columnas - 1) bw.write(";");
                }
                bw.newLine();
            }
            bw.flush();
            return true;
        }
    }
}
