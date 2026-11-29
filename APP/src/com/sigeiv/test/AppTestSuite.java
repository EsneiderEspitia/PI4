package com.sigeiv.test;

import com.sigeiv.controlador.*;
import com.sigeiv.dao.ConexionDB;
import com.sigeiv.modelo.*;
import com.sigeiv.util.HashUtil;

import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.io.File;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Suite Maestra de Pruebas Automatizadas para el sistema SIGEIV-Volcano (Fases 1 a 7).
 * Valida la integridad arquitectónica MVC, conectividad a base de datos (Supabase PostgreSQL),
 * reglas de negocio de Kardex, segregación de roles y reportes analíticos de gerencia.
 */
public class AppTestSuite {

    private static int pruebasPasadas = 0;
    private static int pruebasTotales = 0;

    public static void main(String[] args) {
        System.out.println("==================================================================");
        System.out.println("   SIGEIV-Volcano: Suite Integral de Pruebas Automatizadas");
        System.out.println("   Validación Fases 1 a 7 (UNIAJC - Nivel Relacional 5.0)");
        System.out.println("==================================================================");

        testHashUtil();
        testConexionDB();
        testUsuarioController();
        testAutenticacionCincoRoles();
        testProductoController();
        testInventarioController();
        testKardexController();
        testVentaControllerTransaccional();
        testReportesAnaliticos();

        System.out.println("==================================================================");
        double porcentaje = (pruebasPasadas * 100.0) / pruebasTotales;
        System.out.println(String.format(" Resultado Final: %d/%d pruebas superadas (%.1f%% de éxito)",
                pruebasPasadas, pruebasTotales, porcentaje));
        System.out.println("==================================================================");
    }

    private static void afirmar(String nombrePrueba, boolean condicion) {
        pruebasTotales++;
        if (condicion) {
            pruebasPasadas++;
            System.out.println("  [OK] " + nombrePrueba);
        } else {
            System.err.println("  [FAIL] " + nombrePrueba);
        }
    }

    private static void testHashUtil() {
        System.out.println("\n--- 1. Pruebas de Criptografía (HashUtil) ---");
        String texto = "admin123";
        String hashEsperado = "240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9";
        String hashGenerado = HashUtil.sha256(texto);
        afirmar("Generación SHA-256 coincide con el vector de prueba", hashEsperado.equalsIgnoreCase(hashGenerado));
        afirmar("Hash de texto vacío genera 64 caracteres hex", HashUtil.sha256("").length() == 64);
    }

    private static void testConexionDB() {
        System.out.println("\n--- 2. Pruebas de Conexión a Base de Datos (Supabase Cloud PostgreSQL) ---");
        try {
            ConexionDB conInstancia = ConexionDB.getInstancia();
            afirmar("Obtención de instancia Singleton ConexionDB", conInstancia != null);
            Connection conn = conInstancia.getConexion();
            afirmar("Conexión JDBC activa y no cerrada", conn != null && !conn.isClosed());
            System.out.println("       -> Motor activo: " + conInstancia.getMotorActual() + " (" + conInstancia.getDescripcionConexion() + ")");
        } catch (Exception e) {
            afirmar("Excepción en ConexionDB: " + e.getMessage(), false);
        }
    }

    private static void testUsuarioController() {
        System.out.println("\n--- 3. Pruebas de Controlador de Usuarios ---");
        UsuarioController ctrl = new UsuarioController();

        Usuario admin = ctrl.autenticar("admin", "admin123");
        afirmar("Autenticación exitosa con credenciales válidas de admin", admin != null && admin.getIdRol() == 1);
        afirmar("Verificación de rol esAdmin()", ctrl.esAdmin());

        Usuario fallo = ctrl.autenticar("admin", "clave_invalida_xyz");
        afirmar("Rechazo de credenciales incorrectas", fallo == null);

        Usuario vacio = ctrl.autenticar("", "");
        afirmar("Rechazo de credenciales vacías", vacio == null);
    }

    private static void testAutenticacionCincoRoles() {
        System.out.println("\n--- 4. Validación de los 5 Roles Jerárquicos Oficiales (RF-01, RF-02) ---");
        UsuarioController ctrl = new UsuarioController();

        String[][] cuentas = {
            {"admin", "admin123", "1", "Administrador / Gerente General"},
            {"mauricio", "vendedor123", "2", "Jefe de Producción y Calidad"},
            {"ana.garcia", "vendedor123", "3", "Encargado de Almacén y Bodega"},
            {"pedro.lopez", "vendedor123", "4", "Asesor Comercial / Ventas"},
            {"juan.r", "consultor123", "5", "Auditor / Consultor Externo"}
        };

        for (String[] c : cuentas) {
            String u = c[0];
            String p = c[1];
            int rolEsp = Integer.parseInt(c[2]);
            String nom = c[3];

            Usuario user = ctrl.autenticar(u, p);
            afirmar("Inicio de sesión exitoso para " + nom + " (" + u + ")", user != null && user.getIdRol() == rolEsp);
        }
    }

    private static void testProductoController() {
        System.out.println("\n--- 5. Pruebas de Controlador de Productos (RF-04) ---");
        ProductoController prodCtrl = new ProductoController();

        List<Producto> lista = prodCtrl.listarTodos();
        afirmar("Listado de productos no es nulo ni vacío", lista != null && !lista.isEmpty());

        Producto p = prodCtrl.buscarPorId(1);
        afirmar("Búsqueda de producto ID #1 existente con SKU", p != null && p.getIdProducto() == 1 && p.getCodigoSku() != null);

        List<Producto> busqueda = prodCtrl.buscarPorNombre("Barril");
        afirmar("Filtro por nombre 'Barril' retorna coincidencias", busqueda != null && !busqueda.isEmpty());

        // Validación defensiva
        Producto pInvalido = new Producto(0, "", -100, -5, -1, 0, 0, null);
        afirmar("Rechazo preventivo de producto con datos negativos o vacíos", !prodCtrl.guardar(pInvalido));
    }

    private static void testInventarioController() {
        System.out.println("\n--- 6. Pruebas de Controlador de Inventario y Semaforización (RF-11) ---");
        InventarioController invCtrl = new InventarioController();

        int total = invCtrl.obtenerTotalProductos();
        afirmar("Conteo total de productos mayor a 0", total > 0);

        double valorTotal = invCtrl.calcularValorTotalInventario();
        afirmar("Valorización de inventario es positiva", valorTotal > 0);

        List<Producto> bajo = invCtrl.listarInventario(true);
        afirmar("Consulta de lista de stock bajo no nula", bajo != null);

        // Semaforización tricolor
        Producto pOptimo = new Producto(999, "ASAD-TEST", "Asador Test", "Dim", 100000, 200000, 50, 10, 1, 1, null, true);
        afirmar("Evaluación semáforo ÓPTIMO (Stock > 1.5 * Min)", "OPTIMO".equals(invCtrl.determinarEstadoSemaforo(pOptimo)));

        Producto pCritico = new Producto(998, "ASAD-TEST2", "Asador Test 2", "Dim", 100000, 200000, 5, 10, 1, 1, null, true);
        afirmar("Evaluación semáforo CRÍTICO (Stock <= Min)", "CRITICO".equals(invCtrl.determinarEstadoSemaforo(pCritico)));
    }

    private static void testKardexController() {
        System.out.println("\n--- 7. Pruebas de Controlador de Kardex y Trazabilidad (RF-10) ---");
        KardexController kardexCtrl = new KardexController();

        List<Producto> prods = kardexCtrl.listarProductosDisponibles();
        afirmar("Listado de productos para visor de Kardex disponible", prods != null && !prods.isEmpty());

        List<Kardex> busqueda = kardexCtrl.buscarPorSkuONombre("");
        afirmar("Búsqueda general de asientos de Kardex no nula", busqueda != null);
    }

    private static void testVentaControllerTransaccional() {
        System.out.println("\n--- 8. Pruebas de Venta Transaccional y Validación de Stock ---");
        VentaController ventaCtrl = new VentaController();
        ProductoController prodCtrl = new ProductoController();

        List<Producto> productos = prodCtrl.listarTodos();
        if (!productos.isEmpty()) {
            Producto primerProd = productos.get(0);

            // Intento de venta con cantidad que EXCEDE el stock disponible
            Venta ventaInvalida = new Venta(0, new Date(), 1, 1, 999999999.0);
            List<DetalleVenta> detallesInvalidos = new ArrayList<>();
            detallesInvalidos.add(new DetalleVenta(0, 0, primerProd.getIdProducto(), primerProd.getStockActual() + 99999, primerProd.getPrecio(), 999999999.0));

            boolean resultadoFallo = ventaCtrl.procesarVenta(ventaInvalida, detallesInvalidos);
            afirmar("Venta rechazada preventivamente por stock insuficiente", !resultadoFallo);
        }
    }

    private static void testReportesAnaliticos() {
        System.out.println("\n--- 9. Pruebas de Reportes Analíticos, Auditoría y Exportación (RF-12) ---");
        try {
            ReporteController reporteCtrl = new ReporteController();

            // Valorización
            List<ValorizacionInventarioDTO> vals = reporteCtrl.obtenerValorizacionPorCategoria();
            afirmar("Reporte de Valorización Económica consultado exitosamente", vals != null && !vals.isEmpty());

            // Rotación
            List<RotacionProductoDTO> rots = reporteCtrl.obtenerRotacionProductos();
            afirmar("Reporte de Rotación de Asadores consultado exitosamente", rots != null && !rots.isEmpty());

            // Bajas y mermas
            List<BajaMermaDTO> bajas = reporteCtrl.obtenerHistorialBajasYMermas();
            afirmar("Reporte de Historial de Bajas y Mermas consultado", bajas != null);

            // Bitácora de auditoría
            List<Auditoria> audits = reporteCtrl.obtenerBitacoraAuditoria(50);
            afirmar("Bitácora de Auditoría Forense consultada", audits != null);

            // Exportación CSV
            String[] cols = {"SKU", "Modelo", "Stock"};
            DefaultTableModel modelo = new DefaultTableModel(cols, 0);
            modelo.addRow(new Object[]{"ASAD-CLA-200L", "Barril Clásico 200L", 25});
            JTable tabla = new JTable(modelo);

            File fTemp = File.createTempFile("test_csv_", ".csv");
            boolean exp = reporteCtrl.exportarTablaACSV(tabla, fTemp);
            afirmar("Exportación de reporte a archivo CSV completada", exp && fTemp.exists());
            fTemp.deleteOnExit();

        } catch (Exception e) {
            afirmar("Fallo en reportes analíticos: " + e.getMessage(), false);
        }
    }
}
