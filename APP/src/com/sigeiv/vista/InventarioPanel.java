package com.sigeiv.vista;

import com.sigeiv.controlador.CategoriaController;
import com.sigeiv.controlador.InventarioController;
import com.sigeiv.controlador.ProveedorController;
import com.sigeiv.controlador.UsuarioController;
import com.sigeiv.modelo.Categoria;
import com.sigeiv.modelo.Producto;
import com.sigeiv.modelo.Proveedor;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Panel de Control de Inventario y Alertas de Reabastecimiento (RF-11).
 * Implementa semaforizacion tricolor oficial (Verde/Amarillo/Rojo), banner de alerta critica
 * y calculo consolidado en memoria para maxima velocidad de respuesta (<0.2s).
 */
public class InventarioPanel extends JPanel implements Refrescable {

    private final UsuarioController usuarioCtrl;
    private final InventarioController inventarioCtrl = new InventarioController();
    private final CategoriaController categoriaCtrl = new CategoriaController();
    private final ProveedorController proveedorCtrl = new ProveedorController();

    private JTable tabla;
    private DefaultTableModel modeloTabla;
    private JComboBox<String> cboFiltroSemaforo;
    private JLabel lblTotalProductos, lblOptimo, lblPreventivo, lblCritico, lblValorInventario;
    private JPanel panelAlertaCritica;
    private JLabel lblMensajeAlerta;

    private static final Color COLOR_SEMAFORO_VERDE = new Color(46, 204, 113);
    private static final Color COLOR_SEMAFORO_AMARILLO = new Color(241, 196, 15);
    private static final Color COLOR_SEMAFORO_ROJO = new Color(231, 76, 60);

    public InventarioPanel(UsuarioController ctrl) {
        this.usuarioCtrl = ctrl;
        setBackground(MainFrame.COLOR_FONDO);
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(16, 16, 16, 16));
        inicializar();
    }

    @Override
    public void refrescarDatos() {
        cargarDatos();
    }

    private void inicializar() {
        // Barra superior: Titulo y filtro de semáforo
        JPanel panelTop = new JPanel(new BorderLayout(10, 8));
        panelTop.setOpaque(false);

        JPanel panelTit = new JPanel();
        panelTit.setLayout(new BoxLayout(panelTit, BoxLayout.Y_AXIS));
        panelTit.setOpaque(false);

        JLabel lblTitulo = new JLabel("Control de Inventario y Semaforización de Stock (RF-11)");
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblTitulo.setForeground(MainFrame.COLOR_TEXTO);
        panelTit.add(lblTitulo);

        JLabel lblSub = new JLabel("Monitoreo instantáneo de existencias disponibles y alertas tempranas para taller de producción");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(MainFrame.COLOR_TEXTO_SEC);
        panelTit.add(lblSub);

        panelTop.add(panelTit, BorderLayout.WEST);

        JPanel panelFiltro = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        panelFiltro.setOpaque(false);

        JLabel lblF = new JLabel("Filtrar Semáforo:");
        lblF.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblF.setForeground(MainFrame.COLOR_TEXTO_SEC);
        panelFiltro.add(lblF);

        cboFiltroSemaforo = new JComboBox<>(new String[]{
            "TODOS LOS PRODUCTOS",
            "ÓPTIMO (> 1.5× Mínimo)",
            "PREVENTIVO (Mín < Stock ≤ 1.5× Mín)",
            "CRÍTICO / AGOTADO (Stock ≤ Mínimo)"
        });
        ProductoPanel.estilizarCombo(cboFiltroSemaforo);
        cboFiltroSemaforo.setPreferredSize(new Dimension(250, 30));
        cboFiltroSemaforo.addActionListener(e -> cargarDatos());
        panelFiltro.add(cboFiltroSemaforo);

        panelTop.add(panelFiltro, BorderLayout.EAST);

        // Banner destacado de alerta critica (RF-11 Observaciones PDF pág. 31)
        panelAlertaCritica = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
        panelAlertaCritica.setBackground(new Color(65, 25, 28));
        panelAlertaCritica.setBorder(new LineBorder(COLOR_SEMAFORO_ROJO, 1, true));
        panelAlertaCritica.setVisible(false);

        lblMensajeAlerta = new JLabel("");
        lblMensajeAlerta.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblMensajeAlerta.setForeground(new Color(255, 190, 190));
        panelAlertaCritica.add(lblMensajeAlerta);
        panelTop.add(panelAlertaCritica, BorderLayout.SOUTH);

        add(panelTop, BorderLayout.NORTH);

        // Panel de tarjetas resumen
        JPanel panelCards = new JPanel(new GridLayout(1, 5, 10, 0));
        panelCards.setOpaque(false);
        panelCards.setPreferredSize(new Dimension(0, 80));

        lblTotalProductos = crearTarjeta(panelCards, "Catálogo Total", "0", MainFrame.COLOR_TEXTO);
        lblOptimo = crearTarjeta(panelCards, "Óptimo (Verde)", "0", COLOR_SEMAFORO_VERDE);
        lblPreventivo = crearTarjeta(panelCards, "Preventivo (Amarillo)", "0", COLOR_SEMAFORO_AMARILLO);
        lblCritico = crearTarjeta(panelCards, "Crítico / Taller (Rojo)", "0", COLOR_SEMAFORO_ROJO);
        lblValorInventario = crearTarjeta(panelCards, "Valorización Total", "$0", MainFrame.COLOR_PRIMARIO);

        JPanel panelMedio = new JPanel(new BorderLayout(0, 12));
        panelMedio.setOpaque(false);
        panelMedio.add(panelCards, BorderLayout.NORTH);

        String[] cols = {"ID", "SKU", "Producto", "Categoría", "Proveedor", "Precio", "Stock Actual", "Stock Mínimo", "Semáforo (RF-11)"};
        modeloTabla = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tabla = new JTable(modeloTabla);
        ProductoPanel.estilizarTabla(tabla);

        tabla.getColumnModel().getColumn(8).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                label.setOpaque(true);
                label.setHorizontalAlignment(SwingConstants.CENTER);
                String val = value != null ? value.toString() : "";

                if (val.contains("CRÍTICO")) {
                    label.setForeground(COLOR_SEMAFORO_ROJO);
                    label.setFont(new Font("Segoe UI", Font.BOLD, 12));
                } else if (val.contains("PREVENTIVO")) {
                    label.setForeground(COLOR_SEMAFORO_AMARILLO);
                    label.setFont(new Font("Segoe UI", Font.BOLD, 12));
                } else {
                    label.setForeground(COLOR_SEMAFORO_VERDE);
                    label.setFont(new Font("Segoe UI", Font.BOLD, 12));
                }

                label.setBackground(isSelected ? table.getSelectionBackground() : MainFrame.COLOR_PANEL);
                return label;
            }
        });

        tabla.getColumnModel().getColumn(0).setPreferredWidth(45);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(105);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(210);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(120);
        tabla.getColumnModel().getColumn(4).setPreferredWidth(120);
        tabla.getColumnModel().getColumn(5).setPreferredWidth(95);
        tabla.getColumnModel().getColumn(6).setPreferredWidth(85);
        tabla.getColumnModel().getColumn(7).setPreferredWidth(85);
        tabla.getColumnModel().getColumn(8).setPreferredWidth(135);

        JScrollPane scroll = new JScrollPane(tabla);
        ProductoPanel.estilizarScroll(scroll);
        scroll.setBorder(new LineBorder(MainFrame.COLOR_BORDE, 1, true));
        panelMedio.add(scroll, BorderLayout.CENTER);

        add(panelMedio, BorderLayout.CENTER);

        JPanel panelBtm = new JPanel(new BorderLayout());
        panelBtm.setOpaque(false);

        JLabel lblLeyenda = new JLabel("Óptimo: Stock > 1.5× Mín   |   Preventivo: Mín < Stock ≤ 1.5× Mín   |   Crítico: Stock ≤ Mín (Alerta Taller)");
        lblLeyenda.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        lblLeyenda.setForeground(MainFrame.COLOR_TEXTO_SEC);
        panelBtm.add(lblLeyenda, BorderLayout.WEST);

        JButton btnRefrescar = ProductoPanel.crearBoton("Actualizar Inventario", MainFrame.COLOR_PRIMARIO);
        btnRefrescar.setPreferredSize(new Dimension(175, 32));
        btnRefrescar.addActionListener(e -> cargarDatos());
        panelBtm.add(btnRefrescar, BorderLayout.EAST);

        add(panelBtm, BorderLayout.SOUTH);
    }

    public void cargarDatos() {
        modeloTabla.setRowCount(0);

        int idx = cboFiltroSemaforo != null ? cboFiltroSemaforo.getSelectedIndex() : 0;
        String filtro = "TODOS";
        if (idx == 1) filtro = "OPTIMO";
        else if (idx == 2) filtro = "PREVENTIVO";
        else if (idx == 3) filtro = "CRITICO";

        List<Producto> todosLosProductos = inventarioCtrl.listarInventario(false);
        InventarioController.MetricasInventario metricas = inventarioCtrl.calcularMetricas(todosLosProductos);
        List<Producto> productos = inventarioCtrl.filtrarListaPorSemaforo(todosLosProductos, filtro);

        List<Categoria> categorias = categoriaCtrl.listarTodos();
        List<Proveedor> proveedores = proveedorCtrl.listarTodos();

        for (Producto p : productos) {
            String catNombre = categorias.stream()
                .filter(c -> c.getIdCategoria() == p.getIdCategoria())
                .map(Categoria::getNombreCategoria).findFirst().orElse("-");
            String provNombre = proveedores.stream()
                .filter(pr -> pr.getIdProveedor() == p.getIdProveedor())
                .map(Proveedor::getEmpresa).findFirst().orElse("-");

            String semaforo = inventarioCtrl.determinarEstadoSemaforo(p);
            String etiquetaSemaforo;
            if ("CRITICO".equals(semaforo)) {
                etiquetaSemaforo = "CRÍTICO";
            } else if ("PREVENTIVO".equals(semaforo)) {
                etiquetaSemaforo = "PREVENTIVO";
            } else {
                etiquetaSemaforo = "ÓPTIMO";
            }

            modeloTabla.addRow(new Object[]{
                p.getIdProducto(),
                !p.getCodigoSku().isEmpty() ? p.getCodigoSku() : "PROD-" + p.getIdProducto(),
                p.getNombreProducto(),
                catNombre,
                provNombre,
                String.format("$%,.2f", p.getPrecio()),
                p.getStockActual(),
                p.getStockMinimo(),
                etiquetaSemaforo
            });
        }

        lblTotalProductos.setText(String.valueOf(metricas.totalProductos));
        lblOptimo.setText(String.valueOf(metricas.totalOptimo));
        lblPreventivo.setText(String.valueOf(metricas.totalPreventivo));
        lblCritico.setText(String.valueOf(metricas.totalCritico));
        lblValorInventario.setText("$" + String.format("%,.0f", metricas.valorTotal));

        if (metricas.totalCritico > 0) {
            lblMensajeAlerta.setText("ALERTA DE REABASTECIMIENTO (RF-11): Existen " + metricas.totalCritico +
                " referencia(s) en estado CRÍTICO o AGOTADO (Stock ≤ Mínimo). Se requiere programar orden de producción en taller.");
            panelAlertaCritica.setVisible(true);
        } else {
            panelAlertaCritica.setVisible(false);
        }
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
        lblVal.setFont(new Font("Segoe UI", Font.BOLD, 22));
        lblVal.setForeground(color);
        lblVal.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(lblVal);

        contenedor.add(card);
        return lblVal;
    }
}
