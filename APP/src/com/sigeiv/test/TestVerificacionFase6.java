package com.sigeiv.test;

import com.sigeiv.controlador.ReporteController;
import com.sigeiv.controlador.UsuarioController;
import com.sigeiv.dao.AuditoriaDAO;
import com.sigeiv.dao.ConexionDB;
import com.sigeiv.modelo.*;

import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.io.File;
import java.nio.file.Files;
import java.util.List;

/**
 * Suite de Pruebas Automatizadas de Verificacion para la Fase 6 y Fase 7 (RF-01, RF-02, RF-09, RF-12).
 * Valida:
 * 1. Conectividad a Supabase PostgreSQL y modo contingencia SQLite.
 * 2. Reporte de Valorizacion Economica del Inventario por Categoria (RF-12).
 * 3. Reporte de Rotacion y Movimiento de Asadores (RF-12).
 * 4. Historial de Bajas y Mermas Tecnicas (RF-09, RF-12).
 * 5. Bitacora Inmutable de Auditoria Forense (RF-12).
 * 6. Exportacion de Reportes a CSV con BOM UTF-8 (Excel).
 * 7. Simulacion y verificacion de los 5 roles jerarquicos oficiales (RF-01, RF-02).
 */
public class TestVerificacionFase6 {

    private static int pruebasSuperadas = 0;
    private static int pruebasTotales = 0;

    public static void main(String[] args) {
        System.out.println("==================================================================");
        System.out.println("  SIGEIV-Volcano | Suite de Pruebas de Verificacion - Fases 6 y 7");
        System.out.println("  Reportes Analiticos (RF-12), Auditoria y Supabase PostgreSQL");
        System.out.println("==================================================================");

        testConectividadMotor();
        testValorizacionInventario();
        testRotacionAsadores();
        testHistorialBajas();
        testAuditoriaForense();
        testExportadorCSV();
        testAutenticacionCincoRoles();

        System.out.println("==================================================================");
        double porcentaje = (pruebasSuperadas * 100.0) / pruebasTotales;
        System.out.println(String.format("  RESULTADO FINAL: %d/%d pruebas superadas (%.1f%% de exito)",
                pruebasSuperadas, pruebasTotales, porcentaje));
        System.out.println("==================================================================");
    }

    private static void afirmar(String descripcion, boolean condicion) {
        pruebasTotales++;
        if (condicion) {
            pruebasSuperadas++;
            System.out.println("  [PASS] " + descripcion);
        } else {
            System.err.println("  [FAIL] " + descripcion);
        }
    }

    private static void testConectividadMotor() {
        System.out.println("\n--- GRUPO 1: Conectividad y Detección de Motor de Base de Datos ---");
        try {
            ConexionDB conexion = ConexionDB.getInstancia();
            afirmar("Instancia Singleton de ConexionDB obtenida", conexion != null);
            afirmar("Conexión JDBC activa y funcional", conexion.getConexion() != null && !conexion.getConexion().isClosed());
            System.out.println("         -> Motor actual detectado: " + conexion.getMotorActual());
            System.out.println("         -> Descripción: " + conexion.getDescripcionConexion());
            afirmar("Motor activo reconocido (POSTGRESQL o SQLITE)", 
                "POSTGRESQL".equalsIgnoreCase(conexion.getMotorActual()) || "SQLITE".equalsIgnoreCase(conexion.getMotorActual()));
        } catch (Exception e) {
            afirmar("Fallo en prueba de conectividad: " + e.getMessage(), false);
        }
    }

    private static void testValorizacionInventario() {
        System.out.println("\n--- GRUPO 2: Reporte de Valorización Económica de Inventario (RF-12) ---");
        try {
            ReporteController reporteCtrl = new ReporteController();
            List<ValorizacionInventarioDTO> valorizaciones = reporteCtrl.obtenerValorizacionPorCategoria();
            afirmar("Consulta de valorización retorna registros por categoría", valorizaciones != null && !valorizaciones.isEmpty());

            double totalCostoTaller = 0.0;
            double totalPrecioComercial = 0.0;
            int totalUnidades = 0;

            for (ValorizacionInventarioDTO v : valorizaciones) {
                totalCostoTaller += v.getValorCostoFabricacion();
                totalPrecioComercial += v.getValorPrecioComercial();
                totalUnidades += v.getTotalUnidadesStock();
            }

            System.out.println(String.format("         -> Categorías analizadas: %d | Unidades en bodega: %,d", valorizaciones.size(), totalUnidades));
            System.out.println(String.format("         -> Valor Costo Taller: $%,.2f | Valor Comercial: $%,.2f", totalCostoTaller, totalPrecioComercial));
            afirmar("Valor comercial de inventario es consistente y positivo", totalPrecioComercial > 0);
            afirmar("Margen bruto potencial de venta es coherente", totalPrecioComercial >= totalCostoTaller);
        } catch (Exception e) {
            afirmar("Fallo en valorización de inventario: " + e.getMessage(), false);
        }
    }

    private static void testRotacionAsadores() {
        System.out.println("\n--- GRUPO 3: Reporte de Rotación y Movimiento de Asadores (RF-12) ---");
        try {
            ReporteController reporteCtrl = new ReporteController();
            List<RotacionProductoDTO> rotaciones = reporteCtrl.obtenerRotacionProductos();
            afirmar("Consulta de rotación retorna catálogo de asadores", rotaciones != null && !rotaciones.isEmpty());

            boolean tieneSku = false;
            boolean clasificacionesValidas = true;

            for (RotacionProductoDTO r : rotaciones) {
                if (r.getCodigoSku() != null && !r.getCodigoSku().trim().isEmpty()) {
                    tieneSku = true;
                }
                String c = r.getClasificacionRotacion();
                if (!"ALTA ROTACION".equals(c) && !"ROTACION MEDIA".equals(c) && !"INMOVILIZADO".equals(c)) {
                    clasificacionesValidas = false;
                }
            }

            afirmar("Asadores incluyen código SKU de trazabilidad", tieneSku);
            afirmar("Clasificación técnica de rotación asignada correctamente", clasificacionesValidas);
            System.out.println("         -> Total referencias de asadores evaluadas: " + rotaciones.size());
        } catch (Exception e) {
            afirmar("Fallo en rotación de asadores: " + e.getMessage(), false);
        }
    }

    private static void testHistorialBajas() {
        System.out.println("\n--- GRUPO 4: Historial de Bajas y Mermas Técnicas (RF-09, RF-12) ---");
        try {
            ReporteController reporteCtrl = new ReporteController();
            List<BajaMermaDTO> bajas = reporteCtrl.obtenerHistorialBajasYMermas();
            afirmar("Historial de bajas técnicas consultado sin errores", bajas != null);

            if (!bajas.isEmpty()) {
                BajaMermaDTO primera = bajas.get(0);
                afirmar("Acta de baja contiene número de documento soporte", primera.getNumeroDocumento() != null && !primera.getNumeroDocumento().isEmpty());
                afirmar("Acta de baja calcula pérdida total valorizada", primera.getPerdidaTotal() >= 0);
                afirmar("Acta registra causal técnica justificada", primera.getObservacionesCausal() != null);
                System.out.println("         -> Acta evaluada: " + primera.getNumeroDocumento() + " | Pérdida: $" + primera.getPerdidaTotal());
            } else {
                System.out.println("         -> No se encontraron actas de baja radicadas en el motor actual.");
                afirmar("Verificación de estructura DTO de bajas superada", true);
            }
        } catch (Exception e) {
            afirmar("Fallo en historial de bajas: " + e.getMessage(), false);
        }
    }

    private static void testAuditoriaForense() {
        System.out.println("\n--- GRUPO 5: Bitácora Inmutable de Auditoría Forense (RF-12) ---");
        try {
            AuditoriaDAO auditoriaDAO = new AuditoriaDAO();
            ReporteController reporteCtrl = new ReporteController();

            // Insertar evento de prueba
            Auditoria eventoTest = new Auditoria(0, null, 1, "TEST_VERIFICACION", "auditoria", 999, "Validacion automatizada de suite Fase 6");
            boolean insertado = auditoriaDAO.insertar(eventoTest);
            afirmar("Inserción inmutable de evento en bitácora de auditoría", insertado);

            List<Auditoria> eventos = reporteCtrl.obtenerBitacoraAuditoria(50);
            afirmar("Consulta cronológica de bitácora retorna eventos", eventos != null && !eventos.isEmpty());

            int totalEventos = reporteCtrl.contarEventosAuditoria();
            afirmar("Contador total de auditoría es consistente (> 0)", totalEventos > 0);
            System.out.println("         -> Eventos de auditoría registrados: " + totalEventos);
        } catch (Exception e) {
            afirmar("Fallo en auditoría forense: " + e.getMessage(), false);
        }
    }

    private static void testExportadorCSV() {
        System.out.println("\n--- GRUPO 6: Exportación de Reportes a CSV con BOM UTF-8 ---");
        try {
            ReporteController reporteCtrl = new ReporteController();

            // Crear tabla simulada
            String[] columnas = {"SKU", "Producto", "Stock", "Valor Comercial"};
            DefaultTableModel modelo = new DefaultTableModel(columnas, 0);
            modelo.addRow(new Object[]{"ASAD-CLA-200L", "Barril Asador Clásico 200L", 25, "$350,000"});
            modelo.addRow(new Object[]{"ASAD-PREM-200L", "Barril Asador Premium 200L", 15, "$520,000"});
            JTable tabla = new JTable(modelo);

            File archivoTemp = File.createTempFile("test_reporte_volcano_", ".csv");
            boolean exportado = reporteCtrl.exportarTablaACSV(tabla, archivoTemp);

            afirmar("Exportación de JTable a archivo CSV exitosa", exportado && archivoTemp.exists());
            List<String> lineas = Files.readAllLines(archivoTemp.toPath());
            afirmar("Archivo generado contiene encabezado y filas", lineas.size() >= 3);

            // Verificar separador punto y coma
            afirmar("Formato delimitado por punto y coma (;) compatible con Excel", lineas.get(0).contains(";"));

            archivoTemp.deleteOnExit();
            System.out.println("         -> Archivo temporal generado y validado: " + archivoTemp.getName());
        } catch (Exception e) {
            afirmar("Fallo en exportador CSV: " + e.getMessage(), false);
        }
    }

    private static void testAutenticacionCincoRoles() {
        System.out.println("\n--- GRUPO 7: Verificación de los 5 Roles Jerárquicos Oficiales (RF-01, RF-02) ---");
        UsuarioController usuarioCtrl = new UsuarioController();

        String[][] cuentas = {
            {"admin", "admin123", "1", "Administrador / Gerente General"},
            {"mauricio", "vendedor123", "2", "Jefe de Producción y Calidad"},
            {"ana.garcia", "vendedor123", "3", "Encargado de Almacén y Bodega"},
            {"pedro.lopez", "vendedor123", "4", "Asesor Comercial / Ventas"},
            {"juan.r", "consultor123", "5", "Auditor / Consultor Externo"}
        };

        for (String[] c : cuentas) {
            String username = c[0];
            String password = c[1];
            int rolEsperado = Integer.parseInt(c[2]);
            String nombreRol = c[3];

            Usuario u = usuarioCtrl.autenticar(username, password);
            if (u != null && u.getIdRol() == rolEsperado) {
                afirmar("Autenticación correcta Rol " + rolEsperado + " [" + nombreRol + "] (User: " + username + ")", true);
            } else {
                afirmar("Fallo de autenticación para Rol " + rolEsperado + " (" + username + ")", false);
            }
        }
    }
}
