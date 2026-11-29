package com.sigeiv.vista;

import com.sigeiv.controlador.MovimientoInventarioController;
import com.sigeiv.controlador.MovimientoInventarioController.ResultadoOperacion;
import com.sigeiv.controlador.ProductoController;
import com.sigeiv.controlador.UsuarioController;
import com.sigeiv.modelo.DetalleMovimiento;
import com.sigeiv.modelo.MovimientoInventario;
import com.sigeiv.modelo.Producto;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Panel de Registro de Movimientos de Almacen y Documentos Soporte (RF-05, RF-07, RF-08, RF-09).
 * Radica ordenes de entrada por produccion, devoluciones de clientes, actas de ajuste fisico (SP)
 * y actas de baja por merma tecnica en estado PENDIENTE para control jerarquico en Autorizaciones.
 */
public class MovimientoInventarioPanel extends JPanel implements Refrescable {

    private final UsuarioController usuarioCtrl;
    private final MovimientoInventarioController movCtrl = new MovimientoInventarioController();
    private final ProductoController productoCtrl = new ProductoController();

    private JTabbedPane tabbedPane;
    private List<Producto> productosCache = new ArrayList<>();

    // --- Tab 1: Lote Produccion (ENT_PROD) ---
    private JTextField txtDocProd, txtCantProd, txtObsProd;
    private JComboBox<ProductoComboItem> cmbProdLote;
    private DefaultTableModel modCarritoLote;
    private final List<DetalleMovimiento> carritoLote = new ArrayList<>();

    // --- Tab 2: Devolucion Cliente (DEV_CLIE) ---
    private JTextField txtDocDev, txtFacturaOrig, txtCantDev, txtObsDev;
    private JComboBox<String> cmbDictamenDev;
    private JComboBox<ProductoComboItem> cmbProdDev;
    private DefaultTableModel modCarritoDev;
    private final List<DetalleMovimiento> carritoDev = new ArrayList<>();

    // --- Tab 3: Ajuste Conteo Fisico (AJU_FISI via SP) ---
    private JComboBox<ProductoComboItem> cmbProdAjuste;
    private JLabel lblStockSistemaAj, lblDiscrepanciaAj;
    private JTextField txtDocAjuste, txtConteoFisico, txtObsAjuste;
    private JComboBox<String> cmbCausaAjuste;

    // --- Tab 4: Baja por Merma (BAJ_MERM) ---
    private JTextField txtDocBaja, txtCantBaja, txtObsBaja;
    private JComboBox<String> cmbTipoMerma;
    private JComboBox<ProductoComboItem> cmbProdBaja;
    private JLabel lblPerdidaEstimada;
    private DefaultTableModel modCarritoBaja;
    private final List<DetalleMovimiento> carritoBaja = new ArrayList<>();

    // --- Tab 5: Historial ---
    private JTable tablaHistorial;
    private DefaultTableModel modHistorial;

    public MovimientoInventarioPanel(UsuarioController ctrl) {
        this.usuarioCtrl = ctrl;
        setBackground(MainFrame.COLOR_FONDO);
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(16, 16, 16, 16));
        inicializar();
    }

    private void inicializar() {
        // Encabezado
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titulos = new JPanel();
        titulos.setLayout(new BoxLayout(titulos, BoxLayout.Y_AXIS));
        titulos.setOpaque(false);

        JLabel lblTitulo = new JLabel("Movimientos de Almacén y Documentos Soporte (RF-05 a RF-09)");
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblTitulo.setForeground(MainFrame.COLOR_TEXTO);
        titulos.add(lblTitulo);

        JLabel lblSub = new JLabel("Todo documento radicado ingresa en estado PENDIENTE para validación jerárquica antes de afectar el Kardex.");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(MainFrame.COLOR_TEXTO_SEC);
        titulos.add(lblSub);

        header.add(titulos, BorderLayout.WEST);

        JButton btnRefrescar = ProductoPanel.crearBoton("Refrescar Datos", MainFrame.COLOR_CAMPO);
        btnRefrescar.setBorder(new LineBorder(MainFrame.COLOR_BORDE, 1, true));
        btnRefrescar.setPreferredSize(new Dimension(135, 32));
        btnRefrescar.addActionListener(e -> refrescarDatos());
        header.add(btnRefrescar, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);

        tabbedPane = new JTabbedPane();
        ProductoPanel.estilizarTabbedPane(tabbedPane);

        tabbedPane.addTab("1. Lote Producción (RF-05)", crearTabProduccion());
        tabbedPane.addTab("2. Devolución Cliente (RF-07)", crearTabDevolucion());
        tabbedPane.addTab("3. Ajuste Conteo Físico (RF-08)", crearTabAjusteFisico());
        tabbedPane.addTab("4. Baja por Merma (RF-09)", crearTabBaja());
        tabbedPane.addTab("5. Historial de Documentos", crearTabHistorial());

        // Seleccionar pestaña por defecto acorde al rol (ej. Asesor -> Devoluciones)
        if (usuarioCtrl.esAsesorComercial()) {
            tabbedPane.setSelectedIndex(1);
        }

        tabbedPane.addChangeListener(e -> {
            if (tabbedPane.getSelectedIndex() == 4) cargarHistorial();
        });

        add(tabbedPane, BorderLayout.CENTER);
    }

    @Override
    public void refrescarDatos() {
        cargarCombosProductos();
        if (txtDocProd != null) txtDocProd.setText(movCtrl.sugerirNumeroSoporte("OP"));
        if (txtDocDev != null) txtDocDev.setText(movCtrl.sugerirNumeroSoporte("DEV"));
        if (txtDocAjuste != null) txtDocAjuste.setText(movCtrl.sugerirNumeroSoporte("AJU"));
        if (txtDocBaja != null) txtDocBaja.setText(movCtrl.sugerirNumeroSoporte("BAJ"));
        actualizarVistaDiscrepanciaAjuste();
        if (tabbedPane.getSelectedIndex() == 4) {
            cargarHistorial();
        }
    }

    // =========================================================================
    // TAB 1: LOTE DE PRODUCCION (RF-05)
    // =========================================================================
    private JPanel crearTabProduccion() {
        JPanel panel = crearPanelBaseTab();

        boolean permitido = usuarioCtrl.esAdmin() || usuarioCtrl.esJefeProduccion() || usuarioCtrl.esAlmacen();

        JPanel form = crearCardFormulario("Radicar Lote de Producción (ENT_PROD)", 330);
        txtDocProd = new JTextField("OP-2026-0001");
        form.add(crearCampo("N.° Orden / Soporte *:", txtDocProd));

        cmbProdLote = new JComboBox<>();
        ProductoPanel.estilizarCombo(cmbProdLote);
        form.add(crearCampo("Asador / Producto Terminado *:", cmbProdLote));

        txtCantProd = new JTextField("1");
        form.add(crearCampo("Cantidad Ensamblada *:", txtCantProd));

        txtObsProd = new JTextField();
        form.add(crearCampo("Observaciones / Lote Taller:", txtObsProd));

        JButton btnAdd = ProductoPanel.crearBoton("Agregar al Lote", MainFrame.COLOR_PRIMARIO);
        btnAdd.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnAdd.setMaximumSize(new Dimension(300, 34));
        btnAdd.addActionListener(e -> agregarItemCarrito(cmbProdLote, txtCantProd, carritoLote, modCarritoLote, false));
        form.add(btnAdd);
        form.add(Box.createVerticalStrut(8));

        JButton btnQuitar = ProductoPanel.crearBoton("Quitar Seleccionado", MainFrame.COLOR_ERROR);
        btnQuitar.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnQuitar.setMaximumSize(new Dimension(300, 32));
        form.add(btnQuitar);
        form.add(Box.createVerticalGlue());

        JButton btnRadicar = ProductoPanel.crearBoton("Radicar Orden de Entrada (Pendiente)", MainFrame.COLOR_EXITO);
        btnRadicar.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnRadicar.setMaximumSize(new Dimension(300, 40));
        form.add(btnRadicar);

        panel.add(form, BorderLayout.WEST);

        String[] cols = {"SKU", "Producto", "Cantidad", "Costo Estándar", "Subtotal Costo"};
        modCarritoLote = crearModeloNoEditable(cols);
        JTable tabla = new JTable(modCarritoLote);
        ProductoPanel.estilizarTabla(tabla);
        JScrollPane scroll = new JScrollPane(tabla);
        ProductoPanel.estilizarScroll(scroll);
        scroll.setBorder(new LineBorder(MainFrame.COLOR_BORDE, 1, true));
        panel.add(scroll, BorderLayout.CENTER);

        btnQuitar.addActionListener(e -> quitarItemCarrito(tabla, carritoLote, modCarritoLote));
        btnRadicar.addActionListener(e -> {
            ResultadoOperacion res = movCtrl.radicarEntradaProduccion(
                txtDocProd.getText(), usuarioCtrl.getUsuarioLogueado(), txtObsProd.getText(), carritoLote);
            mostrarResultado(res, () -> {
                carritoLote.clear();
                modCarritoLote.setRowCount(0);
                txtObsProd.setText("");
                txtDocProd.setText(movCtrl.sugerirNumeroSoporte("OP"));
            });
        });

        if (!permitido) {
            btnAdd.setEnabled(false);
            btnQuitar.setEnabled(false);
            btnRadicar.setEnabled(false);
            form.add(crearBannerPermiso("Solo Almacén, Producción o Gerencia radican lotes de producción."));
        }
        return panel;
    }

    // =========================================================================
    // TAB 2: DEVOLUCION DE CLIENTE (RF-07)
    // =========================================================================
    private JPanel crearTabDevolucion() {
        JPanel panel = crearPanelBaseTab();

        boolean permitido = usuarioCtrl.puedeEscribir();

        JPanel form = crearCardFormulario("Radicar Devolución de Cliente (DEV_CLIE)", 335);
        txtDocDev = new JTextField("DEV-2026-0001");
        form.add(crearCampo("N.° Acta Devolución *:", txtDocDev));

        txtFacturaOrig = new JTextField();
        form.add(crearCampo("N.° Factura / Remisión Original *:", txtFacturaOrig));

        cmbDictamenDev = new JComboBox<>(new String[]{
            "Apto para reingreso a bodega",
            "Requiere reproceso en taller",
            "Daño en acabado / Garantía"
        });
        ProductoPanel.estilizarCombo(cmbDictamenDev);
        form.add(crearCampo("Dictamen Preliminar:", cmbDictamenDev));

        cmbProdDev = new JComboBox<>();
        ProductoPanel.estilizarCombo(cmbProdDev);
        form.add(crearCampo("Producto Devuelto *:", cmbProdDev));

        txtCantDev = new JTextField("1");
        form.add(crearCampo("Cantidad Devuelta *:", txtCantDev));

        txtObsDev = new JTextField();
        form.add(crearCampo("Motivo del Cliente / Detalle:", txtObsDev));

        JButton btnAdd = ProductoPanel.crearBoton("Agregar Producto", MainFrame.COLOR_PRIMARIO);
        btnAdd.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnAdd.setMaximumSize(new Dimension(305, 34));
        btnAdd.addActionListener(e -> agregarItemCarrito(cmbProdDev, txtCantDev, carritoDev, modCarritoDev, false));
        form.add(btnAdd);
        form.add(Box.createVerticalStrut(8));

        JButton btnQuitar = ProductoPanel.crearBoton("Quitar Seleccionado", MainFrame.COLOR_ERROR);
        btnQuitar.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnQuitar.setMaximumSize(new Dimension(305, 32));
        form.add(btnQuitar);
        form.add(Box.createVerticalGlue());

        JButton btnRadicar = ProductoPanel.crearBoton("Radicar Devolución (Pendiente)", MainFrame.COLOR_EXITO);
        btnRadicar.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnRadicar.setMaximumSize(new Dimension(305, 40));
        form.add(btnRadicar);

        panel.add(form, BorderLayout.WEST);

        String[] cols = {"SKU", "Producto", "Cantidad", "Costo Estándar", "Subtotal"};
        modCarritoDev = crearModeloNoEditable(cols);
        JTable tabla = new JTable(modCarritoDev);
        ProductoPanel.estilizarTabla(tabla);
        JScrollPane scroll = new JScrollPane(tabla);
        ProductoPanel.estilizarScroll(scroll);
        scroll.setBorder(new LineBorder(MainFrame.COLOR_BORDE, 1, true));
        panel.add(scroll, BorderLayout.CENTER);

        btnQuitar.addActionListener(e -> quitarItemCarrito(tabla, carritoDev, modCarritoDev));
        btnRadicar.addActionListener(e -> {
            String factura = txtFacturaOrig.getText().trim();
            if (factura.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Debe indicar el comprobante de venta original (RF-07).",
                    "Validación", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String obsCompleta = "[Factura Orig: " + factura + " | Dictamen: " + cmbDictamenDev.getSelectedItem() + "] " +
                                 txtObsDev.getText().trim();
            ResultadoOperacion res = movCtrl.radicarDevolucionCliente(
                txtDocDev.getText(), usuarioCtrl.getUsuarioLogueado(), obsCompleta, carritoDev);
            mostrarResultado(res, () -> {
                carritoDev.clear();
                modCarritoDev.setRowCount(0);
                txtFacturaOrig.setText("");
                txtObsDev.setText("");
                txtDocDev.setText(movCtrl.sugerirNumeroSoporte("DEV"));
            });
        });

        if (!permitido) {
            btnAdd.setEnabled(false);
            btnQuitar.setEnabled(false);
            btnRadicar.setEnabled(false);
        }
        return panel;
    }

    // =========================================================================
    // TAB 3: AJUSTE POR CONTEO FISICO (RF-08 via sp_solicitar_ajuste_inventario)
    // =========================================================================
    private JPanel crearTabAjusteFisico() {
        JPanel panel = crearPanelBaseTab();

        boolean permitido = usuarioCtrl.esAdmin() || usuarioCtrl.esAlmacen();

        JPanel contenedor = new JPanel(new GridBagLayout());
        contenedor.setBackground(MainFrame.COLOR_PANEL);
        contenedor.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(MainFrame.COLOR_BORDE, 1, true),
            new EmptyBorder(24, 28, 24, 28)
        ));

        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.gridy = 0; g.gridwidth = 2;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(0, 0, 14, 0);

        JLabel lblTit = new JLabel("Acta de Ajuste por Conteo Físico (RF-08 — Stored Procedure sp_solicitar_ajuste_inventario)");
        lblTit.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblTit.setForeground(MainFrame.COLOR_PRIMARIO);
        contenedor.add(lblTit, g);

        g.gridy++; g.gridwidth = 1; g.weightx = 0.5;
        g.insets = new Insets(6, 0, 6, 12);

        cmbProdAjuste = new JComboBox<>();
        ProductoPanel.estilizarCombo(cmbProdAjuste);
        cmbProdAjuste.addActionListener(e -> actualizarVistaDiscrepanciaAjuste());
        contenedor.add(crearCampoAncho("Asador / Producto Contado *:", cmbProdAjuste), g);

        g.gridx = 1; g.insets = new Insets(6, 12, 6, 0);
        txtDocAjuste = new JTextField("AJU-2026-0001");
        contenedor.add(crearCampoAncho("N.° Acta de Ajuste Soporte:", txtDocAjuste), g);

        // Tarjetas comparativas: Stock Sistema vs Discrepancia
        g.gridy++; g.gridx = 0; g.insets = new Insets(10, 0, 10, 12);
        lblStockSistemaAj = crearMiniBadge(contenedor, "Stock Registrado en Sistema", "0 uds.", MainFrame.COLOR_TEXTO, g);

        g.gridx = 1; g.insets = new Insets(10, 12, 10, 0);
        lblDiscrepanciaAj = crearMiniBadge(contenedor, "Discrepancia Calculada (Conteo vs Sistema)", "Ingrese conteo", MainFrame.COLOR_ALERTA, g);

        g.gridy++; g.gridx = 0; g.insets = new Insets(6, 0, 6, 12);
        txtConteoFisico = new JTextField();
        txtConteoFisico.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { actualizarVistaDiscrepanciaAjuste(); }
            @Override public void removeUpdate(DocumentEvent e) { actualizarVistaDiscrepanciaAjuste(); }
            @Override public void changedUpdate(DocumentEvent e) { actualizarVistaDiscrepanciaAjuste(); }
        });
        contenedor.add(crearCampoAncho("Conteo Físico Real en Bodega (unidades) *:", txtConteoFisico), g);

        g.gridx = 1; g.insets = new Insets(6, 12, 6, 0);
        cmbCausaAjuste = new JComboBox<>(new String[]{
            "Error en conteo previo / Registro manual",
            "Error en despacho o entrega",
            "Merma oculta detectada en inspección",
            "Faltante / Descuadre sujeto a auditoría",
            "Sobrante no ingresado de taller"
        });
        ProductoPanel.estilizarCombo(cmbCausaAjuste);
        contenedor.add(crearCampoAncho("Causa Raíz Identificada *:", cmbCausaAjuste), g);

        g.gridy++; g.gridx = 0; g.gridwidth = 2; g.insets = new Insets(6, 0, 14, 0);
        txtObsAjuste = new JTextField();
        contenedor.add(crearCampoAncho("Justificación Técnica Detallada *:", txtObsAjuste), g);

        g.gridy++;
        JButton btnSolicitarAjuste = ProductoPanel.crearBoton("Radicar Acta de Ajuste (Pendiente Aprobación Indelegable de Gerencia)", MainFrame.COLOR_EXITO);
        btnSolicitarAjuste.setPreferredSize(new Dimension(480, 42));
        btnSolicitarAjuste.addActionListener(e -> ejecutarSolicitudAjuste());
        contenedor.add(btnSolicitarAjuste, g);

        if (!permitido) {
            btnSolicitarAjuste.setEnabled(false);
            g.gridy++;
            contenedor.add(crearBannerPermiso("Control Interno (RF-08): Solo Encargado de Almacén o Administrador radican conteos físicos."), g);
        }

        panel.add(contenedor, BorderLayout.NORTH);
        return panel;
    }

    private JLabel crearMiniBadge(JPanel parent, String titulo, String valorInicial, Color color, GridBagConstraints g) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(MainFrame.COLOR_FONDO);
        p.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(MainFrame.COLOR_BORDE, 1, true),
            new EmptyBorder(10, 14, 10, 14)
        ));
        JLabel t = new JLabel(titulo);
        t.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        t.setForeground(MainFrame.COLOR_TEXTO_SEC);
        JLabel v = new JLabel(valorInicial);
        v.setFont(new Font("Segoe UI", Font.BOLD, 18));
        v.setForeground(color);
        p.add(t);
        p.add(Box.createVerticalStrut(4));
        p.add(v);
        parent.add(p, g);
        return v;
    }

    private void actualizarVistaDiscrepanciaAjuste() {
        if (cmbProdAjuste == null || lblStockSistemaAj == null) return;
        ProductoComboItem item = (ProductoComboItem) cmbProdAjuste.getSelectedItem();
        if (item == null) {
            lblStockSistemaAj.setText("0 uds.");
            lblDiscrepanciaAj.setText("-");
            return;
        }
        int stockSys = item.producto.getStockActual();
        lblStockSistemaAj.setText(stockSys + " uds. (" + item.producto.getCodigoSku() + ")");

        String txt = txtConteoFisico.getText().trim();
        if (txt.isEmpty()) {
            lblDiscrepanciaAj.setText("Ingrese conteo físico");
            lblDiscrepanciaAj.setForeground(MainFrame.COLOR_TEXTO_SEC);
            return;
        }
        try {
            int conteo = Integer.parseInt(txt);
            if (conteo < 0) {
                lblDiscrepanciaAj.setText("Conteo inválido (< 0)");
                lblDiscrepanciaAj.setForeground(MainFrame.COLOR_ERROR);
            } else if (conteo > stockSys) {
                lblDiscrepanciaAj.setText("SOBRANTE (+" + (conteo - stockSys) + " uds.)");
                lblDiscrepanciaAj.setForeground(MainFrame.COLOR_EXITO);
            } else if (conteo < stockSys) {
                lblDiscrepanciaAj.setText("FALTANTE (-" + (stockSys - conteo) + " uds.)");
                lblDiscrepanciaAj.setForeground(MainFrame.COLOR_ERROR);
            } else {
                lblDiscrepanciaAj.setText("CUADRADO (0 discrepancia)");
                lblDiscrepanciaAj.setForeground(MainFrame.COLOR_TEXTO_SEC);
            }
        } catch (NumberFormatException ex) {
            lblDiscrepanciaAj.setText("Valor no numérico");
            lblDiscrepanciaAj.setForeground(MainFrame.COLOR_ERROR);
        }
    }

    private void ejecutarSolicitudAjuste() {
        ProductoComboItem item = (ProductoComboItem) cmbProdAjuste.getSelectedItem();
        if (item == null) return;
        try {
            int conteo = Integer.parseInt(txtConteoFisico.getText().trim());
            String causa = cmbCausaAjuste.getSelectedItem() + " - " + txtObsAjuste.getText().trim();
            ResultadoOperacion res = movCtrl.radicarAjusteFisico(
                item.producto.getIdProducto(), conteo, usuarioCtrl.getUsuarioLogueado(),
                causa, txtDocAjuste.getText());
            mostrarResultado(res, () -> {
                txtConteoFisico.setText("");
                txtObsAjuste.setText("");
                txtDocAjuste.setText(movCtrl.sugerirNumeroSoporte("AJU"));
                actualizarVistaDiscrepanciaAjuste();
            });
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "El conteo físico debe ser un número entero válido.",
                "Error de Formato", JOptionPane.ERROR_MESSAGE);
        }
    }

    // =========================================================================
    // TAB 4: BAJA POR MERMA TECNICA / AVERIA (RF-09)
    // =========================================================================
    private JPanel crearTabBaja() {
        JPanel panel = crearPanelBaseTab();

        boolean permitido = usuarioCtrl.esAdmin() || usuarioCtrl.esJefeProduccion() || usuarioCtrl.esAlmacen();

        JPanel form = crearCardFormulario("Radicar Acta de Baja por Merma (BAJ_MERM)", 340);
        txtDocBaja = new JTextField("BAJ-2026-0001");
        form.add(crearCampo("N.° Acta de Baja Soporte *:", txtDocBaja));

        cmbTipoMerma = new JComboBox<>(new String[]{
            "Merma Técnica Irreparable (Soldadura/Acero)",
            "Daño Severo en Transporte / Flete",
            "Producto Devuelto con Daño Irreparable",
            "Obsolescencia o Garantía Caducada"
        });
        ProductoPanel.estilizarCombo(cmbTipoMerma);
        form.add(crearCampo("Clasificación de la Baja *:", cmbTipoMerma));

        cmbProdBaja = new JComboBox<>();
        ProductoPanel.estilizarCombo(cmbProdBaja);
        form.add(crearCampo("Producto Averiado / No Conforme *:", cmbProdBaja));

        txtCantBaja = new JTextField("1");
        form.add(crearCampo("Cantidad a Dar de Baja *:", txtCantBaja));

        txtObsBaja = new JTextField();
        form.add(crearCampo("Dictamen / Causal Técnica Detallada *:", txtObsBaja));

        lblPerdidaEstimada = new JLabel("Pérdida estimada del acta: $0");
        lblPerdidaEstimada.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblPerdidaEstimada.setForeground(MainFrame.COLOR_ERROR);
        lblPerdidaEstimada.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(lblPerdidaEstimada);
        form.add(Box.createVerticalStrut(10));

        JButton btnAdd = ProductoPanel.crearBoton("Agregar al Acta de Baja", MainFrame.COLOR_PRIMARIO);
        btnAdd.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnAdd.setMaximumSize(new Dimension(310, 34));
        form.add(btnAdd);
        form.add(Box.createVerticalStrut(8));

        JButton btnQuitar = ProductoPanel.crearBoton("Quitar Seleccionado", MainFrame.COLOR_ERROR);
        btnQuitar.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnQuitar.setMaximumSize(new Dimension(310, 32));
        form.add(btnQuitar);
        form.add(Box.createVerticalGlue());

        JButton btnRadicar = ProductoPanel.crearBoton("Radicar Acta de Baja (Pendiente Gerencia)", MainFrame.COLOR_EXITO);
        btnRadicar.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnRadicar.setMaximumSize(new Dimension(310, 40));
        form.add(btnRadicar);

        panel.add(form, BorderLayout.WEST);

        String[] cols = {"SKU", "Producto", "Cantidad", "Costo Estándar", "Pérdida Valorizada"};
        modCarritoBaja = crearModeloNoEditable(cols);
        JTable tabla = new JTable(modCarritoBaja);
        ProductoPanel.estilizarTabla(tabla);
        JScrollPane scroll = new JScrollPane(tabla);
        ProductoPanel.estilizarScroll(scroll);
        scroll.setBorder(new LineBorder(MainFrame.COLOR_BORDE, 1, true));
        panel.add(scroll, BorderLayout.CENTER);

        Runnable recalcularPerdida = () -> {
            double total = 0;
            for (DetalleMovimiento d : carritoBaja) {
                total += d.getCantidad() * d.getCostoUnitario();
            }
            lblPerdidaEstimada.setText("Pérdida estimada del acta: $" + String.format("%,.0f", total));
        };

        btnAdd.addActionListener(e -> {
            agregarItemCarrito(cmbProdBaja, txtCantBaja, carritoBaja, modCarritoBaja, true);
            recalcularPerdida.run();
        });
        btnQuitar.addActionListener(e -> {
            quitarItemCarrito(tabla, carritoBaja, modCarritoBaja);
            recalcularPerdida.run();
        });
        btnRadicar.addActionListener(e -> {
            String causal = "[" + cmbTipoMerma.getSelectedItem() + "] " + txtObsBaja.getText().trim();
            ResultadoOperacion res = movCtrl.radicarBajaMerma(
                txtDocBaja.getText(), usuarioCtrl.getUsuarioLogueado(), causal, carritoBaja);
            mostrarResultado(res, () -> {
                carritoBaja.clear();
                modCarritoBaja.setRowCount(0);
                txtObsBaja.setText("");
                txtDocBaja.setText(movCtrl.sugerirNumeroSoporte("BAJ"));
                recalcularPerdida.run();
            });
        });

        if (!permitido) {
            btnAdd.setEnabled(false);
            btnQuitar.setEnabled(false);
            btnRadicar.setEnabled(false);
            form.add(crearBannerPermiso("Solo Producción, Almacén o Gerencia radican actas de baja."));
        }
        return panel;
    }

    // =========================================================================
    // TAB 5: HISTORIAL DE DOCUMENTOS SOPORTE
    // =========================================================================
    private JPanel crearTabHistorial() {
        JPanel panel = crearPanelBaseTab();

        String[] cols = {"ID", "N.° Documento", "Fecha/Hora", "Tipo", "Creador", "Estado", "Observaciones y Trazabilidad"};
        modHistorial = crearModeloNoEditable(cols);
        tablaHistorial = new JTable(modHistorial);
        ProductoPanel.estilizarTabla(tablaHistorial);

        tablaHistorial.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                l.setOpaque(true);
                l.setBackground(isSelected ? table.getSelectionBackground() : MainFrame.COLOR_PANEL);
                l.setHorizontalAlignment(SwingConstants.CENTER);
                l.setFont(new Font("Segoe UI", Font.BOLD, 12));
                String v = value != null ? value.toString() : "";
                if ("APROBADO".equalsIgnoreCase(v)) l.setForeground(MainFrame.COLOR_EXITO);
                else if ("RECHAZADO".equalsIgnoreCase(v)) l.setForeground(MainFrame.COLOR_ERROR);
                else l.setForeground(MainFrame.COLOR_ALERTA);
                return l;
            }
        });

        JScrollPane scroll = new JScrollPane(tablaHistorial);
        ProductoPanel.estilizarScroll(scroll);
        scroll.setBorder(new LineBorder(MainFrame.COLOR_BORDE, 1, true));
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private void cargarHistorial() {
        if (modHistorial == null) return;
        modHistorial.setRowCount(0);
        for (MovimientoInventario m : movCtrl.listarHistorialReciente(60)) {
            modHistorial.addRow(new Object[]{
                m.getIdMovimiento(),
                m.getNumeroDocumentoSoporte(),
                m.getFechaHora(),
                m.getCodigoTipoMovimiento() + " - " + m.getNombreTipoMovimiento(),
                m.getNombreUsuarioCreador(),
                m.getEstadoAutorizacion(),
                m.getObservaciones()
            });
        }
    }

    // =========================================================================
    // UTILIDADES COMPARTIDAS
    // =========================================================================
    private void cargarCombosProductos() {
        productosCache = productoCtrl.listarTodos();
        llenarCombo(cmbProdLote, false);
        llenarCombo(cmbProdDev, false);
        llenarCombo(cmbProdAjuste, false);
        llenarCombo(cmbProdBaja, true);
    }

    private void llenarCombo(JComboBox<ProductoComboItem> combo, boolean soloConStock) {
        if (combo == null) return;
        ProductoComboItem sel = (ProductoComboItem) combo.getSelectedItem();
        int idSel = sel != null ? sel.producto.getIdProducto() : -1;
        combo.removeAllItems();
        int idx = 0;
        for (Producto p : productosCache) {
            if (soloConStock && p.getStockActual() <= 0) continue;
            combo.addItem(new ProductoComboItem(p));
            if (p.getIdProducto() == idSel) idx = combo.getItemCount() - 1;
        }
        if (combo.getItemCount() > 0) combo.setSelectedIndex(idx);
    }

    private void agregarItemCarrito(JComboBox<ProductoComboItem> combo, JTextField txtCant,
                                    List<DetalleMovimiento> carrito, DefaultTableModel modelo, boolean validarStockMax) {
        ProductoComboItem item = (ProductoComboItem) combo.getSelectedItem();
        if (item == null) {
            JOptionPane.showMessageDialog(this, "Seleccione un producto válido.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            int cant = Integer.parseInt(txtCant.getText().trim());
            if (cant <= 0) throw new NumberFormatException();

            if (validarStockMax) {
                int yaEnCarrito = carrito.stream()
                    .filter(d -> d.getIdProducto() == item.producto.getIdProducto())
                    .mapToInt(DetalleMovimiento::getCantidad).sum();
                if (yaEnCarrito + cant > item.producto.getStockActual()) {
                    JOptionPane.showMessageDialog(this,
                        "La cantidad total solicitada (" + (yaEnCarrito + cant) + ") supera el stock disponible (" + item.producto.getStockActual() + ").",
                        "Validación de Stock", JOptionPane.WARNING_MESSAGE);
                    return;
                }
            }

            double costo = item.producto.getCostoEstandar() > 0 ? item.producto.getCostoEstandar() : item.producto.getPrecio();
            DetalleMovimiento det = new DetalleMovimiento();
            det.setIdProducto(item.producto.getIdProducto());
            det.setCodigoSku(item.producto.getCodigoSku());
            det.setNombreProducto(item.producto.getNombreProducto());
            det.setCantidad(cant);
            det.setCostoUnitario(costo);
            carrito.add(det);

            modelo.addRow(new Object[]{
                item.producto.getCodigoSku(),
                item.producto.getNombreProducto(),
                cant,
                String.format("$%,.2f", costo),
                String.format("$%,.2f", cant * costo)
            });
            txtCant.setText("1");
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "La cantidad debe ser un entero positivo (> 0).",
                "Error de Formato", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void quitarItemCarrito(JTable tabla, List<DetalleMovimiento> carrito, DefaultTableModel modelo) {
        int fila = tabla.getSelectedRow();
        if (fila >= 0) {
            carrito.remove(fila);
            modelo.removeRow(fila);
        }
    }

    private void mostrarResultado(ResultadoOperacion res, Runnable onSuccess) {
        if (res.isExito()) {
            JOptionPane.showMessageDialog(this, res.getMensaje(), "Documento Radicado", JOptionPane.INFORMATION_MESSAGE);
            if (onSuccess != null) onSuccess.run();
        } else {
            JOptionPane.showMessageDialog(this, res.getMensaje(), "Validación / Control Interno", JOptionPane.WARNING_MESSAGE);
        }
    }

    private JPanel crearPanelBaseTab() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setOpaque(true);
        panel.setBackground(MainFrame.COLOR_FONDO);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));
        return panel;
    }

    private JPanel crearCardFormulario(String titulo, int ancho) {
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(MainFrame.COLOR_PANEL);
        form.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(MainFrame.COLOR_BORDE, 1, true),
            new EmptyBorder(16, 16, 16, 16)
        ));
        form.setPreferredSize(new Dimension(ancho, 0));

        JLabel lbl = new JLabel(titulo);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lbl.setForeground(MainFrame.COLOR_PRIMARIO);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(lbl);
        form.add(Box.createVerticalStrut(12));
        return form;
    }

    private JPanel crearCampo(String label, JComponent campo) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(310, 56));
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lbl.setForeground(MainFrame.COLOR_TEXTO_SEC);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(lbl);
        p.add(Box.createVerticalStrut(3));
        if (campo instanceof JTextField) ProductoPanel.estilizarCampo((JTextField) campo);
        campo.setAlignmentX(Component.LEFT_ALIGNMENT);
        campo.setMaximumSize(new Dimension(310, 30));
        p.add(campo);
        p.add(Box.createVerticalStrut(6));
        return p;
    }

    private JPanel crearCampoAncho(String label, JComponent campo) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lbl.setForeground(MainFrame.COLOR_TEXTO_SEC);
        p.add(lbl, BorderLayout.NORTH);
        if (campo instanceof JTextField) ProductoPanel.estilizarCampo((JTextField) campo);
        campo.setPreferredSize(new Dimension(240, 32));
        p.add(campo, BorderLayout.CENTER);
        return p;
    }

    private JLabel crearBannerPermiso(String msg) {
        JLabel l = new JLabel("<html><i>" + msg + "</i></html>");
        l.setForeground(MainFrame.COLOR_ALERTA);
        l.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private DefaultTableModel crearModeloNoEditable(String[] cols) {
        return new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    private static class ProductoComboItem {
        final Producto producto;
        ProductoComboItem(Producto p) { this.producto = p; }
        @Override
        public String toString() {
            return "[" + producto.getCodigoSku() + "] " + producto.getNombreProducto() + " (Stock: " + producto.getStockActual() + ")";
        }
    }
}
