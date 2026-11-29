package com.sigeiv.vista;

import com.sigeiv.controlador.ClienteController;
import com.sigeiv.controlador.ReporteController;
import com.sigeiv.controlador.UsuarioController;
import com.sigeiv.dao.ConexionDB;
import com.sigeiv.dao.UsuarioDAO;
import com.sigeiv.modelo.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;

/**
 * Panel de Reportes Analiticos, Financieros y Auditoria Forense (Fase 6 - RF-12, RNF-05).
 * Dispone de 5 modulos especializados en pestanas oscuras con exportacion de datos a CSV/Excel:
 * 1. Reporte de Ventas Comerciales y Top Productos
 * 2. Valorizacion Economica del Inventario por Linea de Fabricacion
 * 3. Rotacion y Movimiento de Asadores (Alta, Media e Inmovilizados)
 * 4. Historial de Bajas Tecnicas y Mermas por Averia (RF-09)
 * 5. Bitacora Inmutable de Auditoria Forense
 */
public class ReportePanel extends JPanel implements Refrescable {

    private final UsuarioController usuarioCtrl;
    private final ReporteController reporteCtrl = new ReporteController();
    private final ClienteController clienteCtrl = new ClienteController();
    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    private JTabbedPane tabbedPane;
    private boolean inicializadoDatos = false;

    // Componentes Pestana 1: Ventas
    private JTable tablaVentas, tablaTopProductos;
    private DefaultTableModel modeloVentas, modeloTop;
    private JLabel lblTotalVentas, lblCantidadVentas, lblPromedioVenta;
    private JComboBox<String> cmbPeriodo;
    private JTextField txtFechaInicio, txtFechaFin;

    // Componentes Pestana 2: Valorizacion
    private JTable tablaValorizacion;
    private DefaultTableModel modeloValorizacion;
    private JLabel lblValUnidades, lblValCosto, lblValComercial, lblValMargen;

    // Componentes Pestana 3: Rotacion
    private JTable tablaRotacion;
    private DefaultTableModel modeloRotacion;
    private JComboBox<String> cmbFiltroRotacion;
    private JLabel lblRotTotal, lblRotAlta, lblRotInmovilizados;

    // Componentes Pestana 4: Bajas y Mermas
    private JTable tablaBajas;
    private DefaultTableModel modeloBajas;
    private JLabel lblBajasCantidad, lblBajasUnidades, lblBajasPerdida;

    // Componentes Pestana 5: Auditoria Forense
    private JTable tablaAuditoria;
    private DefaultTableModel modeloAuditoria;
    private JLabel lblAuditTotal, lblAuditMotor, lblAuditEstado;

    public ReportePanel(UsuarioController ctrl) {
        this.usuarioCtrl = ctrl;
        setBackground(MainFrame.COLOR_FONDO);
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(16, 16, 16, 16));
        inicializar();
    }

    private void inicializar() {
        // Encabezado Superior General
        JPanel panelEncabezado = new JPanel(new BorderLayout());
        panelEncabezado.setOpaque(false);
        panelEncabezado.setBorder(new EmptyBorder(0, 0, 8, 0));

        JPanel panelTitulos = new JPanel();
        panelTitulos.setLayout(new BoxLayout(panelTitulos, BoxLayout.Y_AXIS));
        panelTitulos.setOpaque(false);

        JLabel lblTitulo = new JLabel("Centro de Reportes Analíticos y Auditoría (RF-12)");
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblTitulo.setForeground(MainFrame.COLOR_TEXTO);
        panelTitulos.add(lblTitulo);

        String motor = ConexionDB.getInstancia().getDescripcionConexion();
        JLabel lblSubtitulo = new JLabel("Motor de Datos: " + motor + " | Trazabilidad Transaccional ACID");
        lblSubtitulo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSubtitulo.setForeground(MainFrame.COLOR_PRIMARIO);
        panelTitulos.add(lblSubtitulo);

        panelEncabezado.add(panelTitulos, BorderLayout.WEST);

        JPanel panelAccionesHeader = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        panelAccionesHeader.setOpaque(false);

        JButton btnRefrescar = ProductoPanel.crearBoton("Actualizar", MainFrame.COLOR_CAMPO);
        btnRefrescar.setBorder(new LineBorder(MainFrame.COLOR_BORDE, 1, true));
        btnRefrescar.setPreferredSize(new Dimension(110, 34));
        btnRefrescar.addActionListener(e -> refrescarPestanaSeleccionada());
        panelAccionesHeader.add(btnRefrescar);

        JButton btnExportarPestanaActual = ProductoPanel.crearBoton("Exportar Pestaña a CSV", MainFrame.COLOR_EXITO);
        btnExportarPestanaActual.setPreferredSize(new Dimension(180, 34));
        btnExportarPestanaActual.addActionListener(e -> exportarPestanaActiva());
        panelAccionesHeader.add(btnExportarPestanaActual);

        panelEncabezado.add(panelAccionesHeader, BorderLayout.EAST);
        add(panelEncabezado, BorderLayout.NORTH);

        // Contenedor de Pestanas con Tema Oscuro Nativo (elimina fondo blanco Windows L&F)
        tabbedPane = new JTabbedPane();
        ProductoPanel.estilizarTabbedPane(tabbedPane);

        tabbedPane.addTab("1. Ventas Comerciales", crearPanelVentas());
        tabbedPane.addTab("2. Valorización de Inventario", crearPanelValorizacion());
        tabbedPane.addTab("3. Rotación de Asadores", crearPanelRotacion());
        tabbedPane.addTab("4. Historial de Bajas (RF-09)", crearPanelBajas());
        tabbedPane.addTab("5. Auditoría Forense", crearPanelAuditoria());

        tabbedPane.addChangeListener(e -> refrescarPestanaSeleccionada());

        add(tabbedPane, BorderLayout.CENTER);
    }

    @Override
    public void refrescarDatos() {
        if (!inicializadoDatos) {
            cargarTodosLosReportes();
            inicializadoDatos = true;
        } else {
            refrescarPestanaSeleccionada();
        }
    }

    // =========================================================================
    // PESTANA 1: VENTAS COMERCIALES
    // =========================================================================
    private JPanel crearPanelVentas() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(true);
        panel.setBackground(MainFrame.COLOR_FONDO);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        // Filtros superiores
        JPanel panelFiltros = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        panelFiltros.setOpaque(false);

        JLabel lblPeriodo = new JLabel("Periodo:");
        lblPeriodo.setForeground(MainFrame.COLOR_TEXTO_SEC);
        lblPeriodo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        panelFiltros.add(lblPeriodo);

        cmbPeriodo = new JComboBox<>(new String[]{
            "Todo el Historial", "Último Año", "Último Trimestre", "Último Mes", "Última Semana", "Hoy", "Personalizado"
        });
        ProductoPanel.estilizarCombo(cmbPeriodo);
        cmbPeriodo.setPreferredSize(new Dimension(160, 30));

        JLabel lblDesde = new JLabel("Desde:");
        lblDesde.setForeground(MainFrame.COLOR_TEXTO_SEC);
        lblDesde.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtFechaInicio = new JTextField("2026-01-01", 9);
        ProductoPanel.estilizarCampo(txtFechaInicio);
        txtFechaInicio.setEnabled(false);

        JLabel lblHasta = new JLabel("Hasta:");
        lblHasta.setForeground(MainFrame.COLOR_TEXTO_SEC);
        lblHasta.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtFechaFin = new JTextField(new SimpleDateFormat("yyyy-MM-dd").format(new Date()), 9);
        ProductoPanel.estilizarCampo(txtFechaFin);
        txtFechaFin.setEnabled(false);

        cmbPeriodo.addActionListener(e -> {
            boolean custom = cmbPeriodo.getSelectedIndex() == 6;
            txtFechaInicio.setEnabled(custom);
            txtFechaFin.setEnabled(custom);
            if (!custom) {
                sincronizarFechasVisibles();
                generarReporteVentas();
            }
        });

        JButton btnGenerar = ProductoPanel.crearBoton("Generar", MainFrame.COLOR_PRIMARIO);
        btnGenerar.setPreferredSize(new Dimension(95, 30));
        btnGenerar.addActionListener(e -> generarReporteVentas());

        panelFiltros.add(cmbPeriodo);
        panelFiltros.add(lblDesde); panelFiltros.add(txtFechaInicio);
        panelFiltros.add(lblHasta); panelFiltros.add(txtFechaFin);
        panelFiltros.add(btnGenerar);

        // Tarjetas
        JPanel panelCards = new JPanel(new GridLayout(1, 3, 12, 0));
        panelCards.setOpaque(false);
        panelCards.setPreferredSize(new Dimension(0, 75));
        lblCantidadVentas = crearTarjeta(panelCards, "Ventas Realizadas", "0", MainFrame.COLOR_PRIMARIO);
        lblTotalVentas = crearTarjeta(panelCards, "Total Ingresos", "$0", MainFrame.COLOR_EXITO);
        lblPromedioVenta = crearTarjeta(panelCards, "Promedio por Venta", "$0", MainFrame.COLOR_ALERTA);

        JPanel panelNorte = new JPanel(new BorderLayout(0, 6));
        panelNorte.setOpaque(false);
        panelNorte.add(panelCards, BorderLayout.NORTH);
        panelNorte.add(panelFiltros, BorderLayout.SOUTH);
        panel.add(panelNorte, BorderLayout.NORTH);

        // Tablas divididas (Centro: Ventas, Este: Top Productos)
        JPanel panelTablas = new JPanel(new BorderLayout(12, 0));
        panelTablas.setOpaque(false);

        String[] colsVentas = {"ID", "Fecha/Hora", "Cliente", "Vendedor", "Total Venta"};
        modeloVentas = new DefaultTableModel(colsVentas, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaVentas = new JTable(modeloVentas);
        ProductoPanel.estilizarTabla(tablaVentas);
        JScrollPane scrollVentas = new JScrollPane(tablaVentas);
        ProductoPanel.estilizarScroll(scrollVentas);
        scrollVentas.setBorder(new LineBorder(MainFrame.COLOR_BORDE, 1, true));
        panelTablas.add(scrollVentas, BorderLayout.CENTER);

        JPanel panelDer = new JPanel(new BorderLayout(0, 8));
        panelDer.setBackground(MainFrame.COLOR_PANEL);
        panelDer.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(MainFrame.COLOR_BORDE, 1, true), new EmptyBorder(10, 10, 10, 10)));
        panelDer.setPreferredSize(new Dimension(300, 0));

        JLabel lblTop = new JLabel("Top 10 Productos Más Vendidos");
        lblTop.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblTop.setForeground(MainFrame.COLOR_PRIMARIO);
        panelDer.add(lblTop, BorderLayout.NORTH);

        String[] colsTop = {"Producto", "Unidades", "Total"};
        modeloTop = new DefaultTableModel(colsTop, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaTopProductos = new JTable(modeloTop);
        ProductoPanel.estilizarTabla(tablaTopProductos);
        JScrollPane scrollTop = new JScrollPane(tablaTopProductos);
        ProductoPanel.estilizarScroll(scrollTop);
        scrollTop.setBorder(BorderFactory.createEmptyBorder());
        panelDer.add(scrollTop, BorderLayout.CENTER);

        panelTablas.add(panelDer, BorderLayout.EAST);
        panel.add(panelTablas, BorderLayout.CENTER);

        return panel;
    }

    // =========================================================================
    // PESTANA 2: VALORIZACION DE INVENTARIO (RF-12)
    // =========================================================================
    private JPanel crearPanelValorizacion() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(true);
        panel.setBackground(MainFrame.COLOR_FONDO);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel panelCards = new JPanel(new GridLayout(1, 4, 12, 0));
        panelCards.setOpaque(false);
        panelCards.setPreferredSize(new Dimension(0, 75));
        lblValUnidades = crearTarjeta(panelCards, "Unidades en Bodega", "0", MainFrame.COLOR_TEXTO);
        lblValCosto = crearTarjeta(panelCards, "Valor Costo Taller", "$0", MainFrame.COLOR_ALERTA);
        lblValComercial = crearTarjeta(panelCards, "Valor Precio Venta", "$0", MainFrame.COLOR_PRIMARIO);
        lblValMargen = crearTarjeta(panelCards, "Margen Bruto Potencial", "$0", MainFrame.COLOR_EXITO);
        panel.add(panelCards, BorderLayout.NORTH);

        String[] cols = {"ID", "Línea / Categoría", "Ref. Activas", "Stock Total", "Costo Fabricación Total", "Valor Comercial Venta", "Margen Bruto ($)", "% Margen"};
        modeloValorizacion = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaValorizacion = new JTable(modeloValorizacion);
        ProductoPanel.estilizarTabla(tablaValorizacion);

        JScrollPane scroll = new JScrollPane(tablaValorizacion);
        ProductoPanel.estilizarScroll(scroll);
        scroll.setBorder(new LineBorder(MainFrame.COLOR_BORDE, 1, true));
        panel.add(scroll, BorderLayout.CENTER);

        return panel;
    }

    // =========================================================================
    // PESTANA 3: ROTACION DE ASADORES (RF-12)
    // =========================================================================
    private JPanel crearPanelRotacion() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(true);
        panel.setBackground(MainFrame.COLOR_FONDO);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel panelNorte = new JPanel(new BorderLayout(0, 8));
        panelNorte.setOpaque(false);

        JPanel panelCards = new JPanel(new GridLayout(1, 3, 12, 0));
        panelCards.setOpaque(false);
        panelCards.setPreferredSize(new Dimension(0, 75));
        lblRotTotal = crearTarjeta(panelCards, "Modelos Evaluados", "0", MainFrame.COLOR_PRIMARIO);
        lblRotAlta = crearTarjeta(panelCards, "Alta Rotación", "0", MainFrame.COLOR_EXITO);
        lblRotInmovilizados = crearTarjeta(panelCards, "Modelos Inmovilizados", "0", MainFrame.COLOR_ERROR);
        panelNorte.add(panelCards, BorderLayout.NORTH);

        JPanel panelFiltro = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        panelFiltro.setOpaque(false);
        JLabel lblFiltro = new JLabel("Filtrar por Nivel de Rotación:");
        lblFiltro.setForeground(MainFrame.COLOR_TEXTO_SEC);
        lblFiltro.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        panelFiltro.add(lblFiltro);

        cmbFiltroRotacion = new JComboBox<>(new String[]{"TODOS", "ALTA ROTACION", "ROTACION MEDIA", "INMOVILIZADO"});
        ProductoPanel.estilizarCombo(cmbFiltroRotacion);
        cmbFiltroRotacion.setPreferredSize(new Dimension(170, 28));
        cmbFiltroRotacion.addActionListener(e -> generarReporteRotacion());
        panelFiltro.add(cmbFiltroRotacion);
        panelNorte.add(panelFiltro, BorderLayout.SOUTH);

        panel.add(panelNorte, BorderLayout.NORTH);

        String[] cols = {"SKU", "Nombre del Asador / Modelo", "Línea / Categoría", "Stock Actual", "Stock Mínimo", "Despachos (Salidas)", "Entradas", "Clasificación", "Último Movimiento"};
        modeloRotacion = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaRotacion = new JTable(modeloRotacion);
        ProductoPanel.estilizarTabla(tablaRotacion);

        // Renderer con colores y fondo oscuro explicito para evitar parches blancos
        tablaRotacion.getColumnModel().getColumn(7).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                l.setOpaque(true);
                l.setBackground(isSelected ? table.getSelectionBackground() : MainFrame.COLOR_PANEL);
                l.setFont(new Font("Segoe UI", Font.BOLD, 12));
                l.setHorizontalAlignment(SwingConstants.CENTER);
                String val = value != null ? value.toString() : "";
                if ("ALTA ROTACION".equalsIgnoreCase(val)) {
                    l.setForeground(MainFrame.COLOR_EXITO);
                } else if ("ROTACION MEDIA".equalsIgnoreCase(val)) {
                    l.setForeground(MainFrame.COLOR_PRIMARIO);
                } else {
                    l.setForeground(MainFrame.COLOR_ERROR);
                }
                return l;
            }
        });

        JScrollPane scroll = new JScrollPane(tablaRotacion);
        ProductoPanel.estilizarScroll(scroll);
        scroll.setBorder(new LineBorder(MainFrame.COLOR_BORDE, 1, true));
        panel.add(scroll, BorderLayout.CENTER);

        return panel;
    }

    // =========================================================================
    // PESTANA 4: HISTORIAL DE BAJAS Y MERMAS (RF-09, RF-12)
    // =========================================================================
    private JPanel crearPanelBajas() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(true);
        panel.setBackground(MainFrame.COLOR_FONDO);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel panelCards = new JPanel(new GridLayout(1, 3, 12, 0));
        panelCards.setOpaque(false);
        panelCards.setPreferredSize(new Dimension(0, 75));
        lblBajasCantidad = crearTarjeta(panelCards, "Actas de Baja Radicadas", "0", MainFrame.COLOR_PRIMARIO);
        lblBajasUnidades = crearTarjeta(panelCards, "Asadores Dados de Baja", "0", MainFrame.COLOR_ALERTA);
        lblBajasPerdida = crearTarjeta(panelCards, "Pérdida Económica Total", "$0", MainFrame.COLOR_ERROR);
        panel.add(panelCards, BorderLayout.NORTH);

        String[] cols = {"N.° Acta Soporte", "Fecha/Hora", "SKU", "Asador / Producto", "Cant.", "Costo Est.", "Pérdida Valorizada", "Solicitado Por", "Autorizado Por", "Estado", "Dictamen Técnico / Causal"};
        modeloBajas = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaBajas = new JTable(modeloBajas);
        ProductoPanel.estilizarTabla(tablaBajas);

        JScrollPane scroll = new JScrollPane(tablaBajas);
        ProductoPanel.estilizarScroll(scroll);
        scroll.setBorder(new LineBorder(MainFrame.COLOR_BORDE, 1, true));
        panel.add(scroll, BorderLayout.CENTER);

        return panel;
    }

    // =========================================================================
    // PESTANA 5: AUDITORIA FORENSE INMUTABLE (RF-12)
    // =========================================================================
    private JPanel crearPanelAuditoria() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(true);
        panel.setBackground(MainFrame.COLOR_FONDO);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel panelCards = new JPanel(new GridLayout(1, 3, 12, 0));
        panelCards.setOpaque(false);
        panelCards.setPreferredSize(new Dimension(0, 75));
        lblAuditTotal = crearTarjeta(panelCards, "Eventos Registrados", "0", MainFrame.COLOR_PRIMARIO);
        lblAuditMotor = crearTarjeta(panelCards, "Motor Activo", ConexionDB.getInstancia().getMotorActual(), MainFrame.COLOR_EXITO);
        lblAuditEstado = crearTarjeta(panelCards, "Segregación y Seguridad", "Inmutable (Trigger BD)", MainFrame.COLOR_TEXTO_SEC);
        panel.add(panelCards, BorderLayout.NORTH);

        String[] cols = {"ID", "Fecha y Hora", "Usuario Responsable", "Acción Ejecutada", "Tabla Afectada", "ID Registro", "Detalle Forense de la Operación"};
        modeloAuditoria = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaAuditoria = new JTable(modeloAuditoria);
        ProductoPanel.estilizarTabla(tablaAuditoria);

        JScrollPane scroll = new JScrollPane(tablaAuditoria);
        ProductoPanel.estilizarScroll(scroll);
        scroll.setBorder(new LineBorder(MainFrame.COLOR_BORDE, 1, true));
        panel.add(scroll, BorderLayout.CENTER);

        return panel;
    }

    // =========================================================================
    // GENERACION Y CARGA DE DATOS
    // =========================================================================
    private void cargarTodosLosReportes() {
        sincronizarFechasVisibles();
        generarReporteVentas();
        generarReporteValorizacion();
        generarReporteRotacion();
        generarReporteBajas();
        generarReporteAuditoria();
    }

    private void refrescarPestanaSeleccionada() {
        if (tabbedPane == null) return;
        int idx = tabbedPane.getSelectedIndex();
        switch (idx) {
            case 0: generarReporteVentas(); break;
            case 1: generarReporteValorizacion(); break;
            case 2: generarReporteRotacion(); break;
            case 3: generarReporteBajas(); break;
            case 4: generarReporteAuditoria(); break;
        }
    }

    private void sincronizarFechasVisibles() {
        Date[] rango = calcularRango();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        txtFechaInicio.setText(sdf.format(rango[0]));
        txtFechaFin.setText(sdf.format(rango[1]));
    }

    private void generarReporteVentas() {
        Date[] rango = calcularRango();
        Date inicio = rango[0], fin = rango[1];

        List<Venta> ventas = reporteCtrl.obtenerVentasPorRango(inicio, fin);
        modeloVentas.setRowCount(0);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm");

        List<Cliente> clientes = clienteCtrl.listarTodos();
        List<Usuario> usuarios = usuarioDAO.listarTodos();

        double totalIngresos = 0;
        for (Venta v : ventas) {
            String clienteNombre = clientes.stream()
                .filter(c -> c.getIdCliente() == v.getIdCliente())
                .map(Cliente::getNombreCliente).findFirst().orElse("-");
            String vendedorNombre = usuarios.stream()
                .filter(u -> u.getIdUsuario() == v.getIdUsuario())
                .map(Usuario::getNombreUsuario).findFirst().orElse("-");

            modeloVentas.addRow(new Object[]{
                v.getIdVenta(),
                sdf.format(v.getFecha()),
                clienteNombre,
                vendedorNombre,
                String.format("$%,.2f", v.getTotal())
            });
            totalIngresos += v.getTotal();
        }

        lblCantidadVentas.setText(String.valueOf(ventas.size()));
        lblTotalVentas.setText("$" + String.format("%,.0f", totalIngresos));
        lblPromedioVenta.setText("$" + String.format("%,.0f", ventas.isEmpty() ? 0 : totalIngresos / ventas.size()));

        modeloTop.setRowCount(0);
        List<Object[]> topProductos = reporteCtrl.obtenerTopProductos(10);
        for (Object[] row : topProductos) {
            modeloTop.addRow(new Object[]{
                row[0],
                row[1],
                String.format("$%,.2f", (double) row[2])
            });
        }
    }

    private void generarReporteValorizacion() {
        List<ValorizacionInventarioDTO> lista = reporteCtrl.obtenerValorizacionPorCategoria();
        modeloValorizacion.setRowCount(0);

        int totalUnidades = 0;
        double totalCosto = 0.0;
        double totalComercial = 0.0;
        double totalMargen = 0.0;

        for (ValorizacionInventarioDTO v : lista) {
            totalUnidades += v.getTotalUnidadesStock();
            totalCosto += v.getValorCostoFabricacion();
            totalComercial += v.getValorPrecioComercial();
            totalMargen += v.getMargenBrutoPotencial();

            modeloValorizacion.addRow(new Object[]{
                v.getIdCategoria(),
                v.getNombreCategoria(),
                v.getTotalReferencias(),
                v.getTotalUnidadesStock(),
                String.format("$%,.2f", v.getValorCostoFabricacion()),
                String.format("$%,.2f", v.getValorPrecioComercial()),
                String.format("$%,.2f", v.getMargenBrutoPotencial()),
                String.format("%.1f %%", v.getPorcentajeMargen())
            });
        }

        lblValUnidades.setText(String.format("%,d uds.", totalUnidades));
        lblValCosto.setText("$" + String.format("%,.0f", totalCosto));
        lblValComercial.setText("$" + String.format("%,.0f", totalComercial));
        lblValMargen.setText("$" + String.format("%,.0f", totalMargen));
    }

    private void generarReporteRotacion() {
        List<RotacionProductoDTO> lista = reporteCtrl.obtenerRotacionProductos();
        modeloRotacion.setRowCount(0);

        String filtro = cmbFiltroRotacion != null ? (String) cmbFiltroRotacion.getSelectedItem() : "TODOS";
        if (filtro == null) filtro = "TODOS";

        int totalModelos = lista.size();
        int cantAlta = 0;
        int cantInmovilizados = 0;

        for (RotacionProductoDTO r : lista) {
            String clasif = r.getClasificacionRotacion();
            if ("ALTA ROTACION".equalsIgnoreCase(clasif)) cantAlta++;
            if ("INMOVILIZADO".equalsIgnoreCase(clasif)) cantInmovilizados++;

            if ("TODOS".equalsIgnoreCase(filtro) || filtro.equalsIgnoreCase(clasif)) {
                modeloRotacion.addRow(new Object[]{
                    r.getCodigoSku(),
                    r.getNombreProducto(),
                    r.getNombreCategoria(),
                    r.getStockActual(),
                    r.getStockMinimo(),
                    r.getTotalSalidas(),
                    r.getTotalEntradas(),
                    clasif,
                    r.getUltimoMovimiento()
                });
            }
        }

        lblRotTotal.setText(totalModelos + " modelos");
        lblRotAlta.setText(cantAlta + " activos");
        lblRotInmovilizados.setText(cantInmovilizados + " sin rotación");
    }

    private void generarReporteBajas() {
        List<BajaMermaDTO> lista = reporteCtrl.obtenerHistorialBajasYMermas();
        modeloBajas.setRowCount(0);

        int totalUnidades = 0;
        double totalPerdida = 0.0;

        for (BajaMermaDTO b : lista) {
            totalUnidades += b.getCantidadBaja();
            totalPerdida += b.getPerdidaTotal();

            modeloBajas.addRow(new Object[]{
                b.getNumeroDocumento(),
                b.getFechaHora(),
                b.getCodigoSku(),
                b.getNombreProducto(),
                b.getCantidadBaja(),
                String.format("$%,.2f", b.getCostoUnitario()),
                String.format("$%,.2f", b.getPerdidaTotal()),
                b.getSolicitadoPor(),
                b.getAutorizadoPor(),
                b.getEstadoAutorizacion(),
                b.getObservacionesCausal()
            });
        }

        lblBajasCantidad.setText(lista.size() + " actas");
        lblBajasUnidades.setText(totalUnidades + " unidades");
        lblBajasPerdida.setText("$" + String.format("%,.0f", totalPerdida));
    }

    private void generarReporteAuditoria() {
        List<Auditoria> lista = reporteCtrl.obtenerBitacoraAuditoria(100);
        modeloAuditoria.setRowCount(0);

        for (Auditoria a : lista) {
            modeloAuditoria.addRow(new Object[]{
                a.getIdAuditoria(),
                a.getFechaHora(),
                a.getNombreUsuario(),
                a.getAccion(),
                a.getTablaAfectada(),
                a.getIdRegistroAfectado(),
                a.getDetalle()
            });
        }

        lblAuditTotal.setText(reporteCtrl.contarEventosAuditoria() + " eventos");
        lblAuditMotor.setText(ConexionDB.getInstancia().getMotorActual());
    }

    // =========================================================================
    // EXPORTACION A CSV
    // =========================================================================
    private void exportarPestanaActiva() {
        int idx = tabbedPane.getSelectedIndex();
        JTable tablaAExportar;
        String sugerenciaNombre;

        switch (idx) {
            case 0:
                tablaAExportar = tablaVentas;
                sugerenciaNombre = "Reporte_Ventas_Comerciales.csv";
                break;
            case 1:
                tablaAExportar = tablaValorizacion;
                sugerenciaNombre = "Reporte_Valorizacion_Inventario.csv";
                break;
            case 2:
                tablaAExportar = tablaRotacion;
                sugerenciaNombre = "Reporte_Rotacion_Asadores.csv";
                break;
            case 3:
                tablaAExportar = tablaBajas;
                sugerenciaNombre = "Reporte_Bajas_Mermas.csv";
                break;
            case 4:
                tablaAExportar = tablaAuditoria;
                sugerenciaNombre = "Reporte_Bitacora_Auditoria.csv";
                break;
            default:
                tablaAExportar = null;
                sugerenciaNombre = "Reporte_SIGEIV.csv";
        }

        if (tablaAExportar == null || tablaAExportar.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "No hay datos disponibles en la pestaña seleccionada para exportar.",
                "Exportación Vacía", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(sugerenciaNombre));
        chooser.setDialogTitle("Exportar Reporte a Formato CSV / Excel");

        int res = chooser.showSaveDialog(this);
        if (res == JFileChooser.APPROVE_OPTION) {
            File archivo = chooser.getSelectedFile();
            if (!archivo.getName().toLowerCase().endsWith(".csv")) {
                archivo = new File(archivo.getAbsolutePath() + ".csv");
            }

            try {
                boolean exito = reporteCtrl.exportarTablaACSV(tablaAExportar, archivo);
                if (exito) {
                    JOptionPane.showMessageDialog(this,
                        "Reporte exportado exitosamente con formato UTF-8:\n" + archivo.getAbsolutePath(),
                        "Exportación Completada", JOptionPane.INFORMATION_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this, "No se pudo exportar el archivo.", "Error", JOptionPane.ERROR_MESSAGE);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error al escribir el archivo CSV: " + ex.getMessage(),
                    "Error de Exportación", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private Date[] calcularRango() {
        Calendar cal = Calendar.getInstance();
        Calendar calFin = Calendar.getInstance();
        calFin.set(Calendar.HOUR_OF_DAY, 23);
        calFin.set(Calendar.MINUTE, 59);
        calFin.set(Calendar.SECOND, 59);
        calFin.set(Calendar.MILLISECOND, 999);
        Date fin = calFin.getTime();
        Date inicio;

        switch (cmbPeriodo.getSelectedIndex()) {
            case 0: // Todo el Historial
                cal.set(2020, Calendar.JANUARY, 1, 0, 0, 0);
                cal.set(Calendar.MILLISECOND, 0);
                inicio = cal.getTime();
                break;
            case 1: // Ultimo anio
                cal.set(Calendar.HOUR_OF_DAY, 0);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);
                cal.add(Calendar.YEAR, -1);
                inicio = cal.getTime();
                break;
            case 2: // Ultimo trimestre
                cal.set(Calendar.HOUR_OF_DAY, 0);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);
                cal.add(Calendar.MONTH, -3);
                inicio = cal.getTime();
                break;
            case 3: // Ultimo mes
                cal.set(Calendar.HOUR_OF_DAY, 0);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);
                cal.add(Calendar.MONTH, -1);
                inicio = cal.getTime();
                break;
            case 4: // Ultima semana
                cal.set(Calendar.HOUR_OF_DAY, 0);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);
                cal.add(Calendar.DAY_OF_MONTH, -7);
                inicio = cal.getTime();
                break;
            case 5: // Hoy
                cal.set(Calendar.HOUR_OF_DAY, 0);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);
                inicio = cal.getTime();
                break;
            case 6: // Personalizado
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                    inicio = sdf.parse(txtFechaInicio.getText().trim());
                    Calendar calFinCustom = Calendar.getInstance();
                    calFinCustom.setTime(sdf.parse(txtFechaFin.getText().trim()));
                    calFinCustom.set(Calendar.HOUR_OF_DAY, 23);
                    calFinCustom.set(Calendar.MINUTE, 59);
                    calFinCustom.set(Calendar.SECOND, 59);
                    calFinCustom.set(Calendar.MILLISECOND, 999);
                    fin = calFinCustom.getTime();
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(this, "Formato de fecha inválido. Usa: YYYY-MM-DD",
                        "Error", JOptionPane.ERROR_MESSAGE);
                    inicio = new Date(0);
                }
                break;
            default:
                inicio = new Date(0);
        }
        return new Date[]{ inicio, fin };
    }

    private JLabel crearTarjeta(JPanel contenedor, String titulo, String valor, Color color) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(MainFrame.COLOR_PANEL);
        card.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(MainFrame.COLOR_BORDE, 1, true),
            new EmptyBorder(10, 14, 10, 14)
        ));

        JLabel lblTit = new JLabel(titulo);
        lblTit.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblTit.setForeground(MainFrame.COLOR_TEXTO_SEC);
        lblTit.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(lblTit);

        card.add(Box.createVerticalStrut(4));

        JLabel lblVal = new JLabel(valor);
        lblVal.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblVal.setForeground(color);
        lblVal.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(lblVal);

        contenedor.add(card);
        return lblVal;
    }
}
