package com.sigeiv.vista;

import com.sigeiv.controlador.UsuarioController;
import com.sigeiv.controlador.ProductoController;
import com.sigeiv.controlador.CategoriaController;
import com.sigeiv.controlador.ProveedorController;
import com.sigeiv.modelo.Producto;
import com.sigeiv.modelo.Categoria;
import com.sigeiv.modelo.Proveedor;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.util.List;

/**
 * Panel de gestion del Catalogo de Productos Terminados / Asadores (RF-04).
 * Incluye SKU unico, dimensiones tecnicas, costo estandar, precio comercial,
 * umbral stock minimo y proteccion de solo lectura sobre stock_actual.
 */
public class ProductoPanel extends JPanel implements Refrescable {

    private final UsuarioController usuarioCtrl;
    private final ProductoController productoCtrl = new ProductoController();
    private final CategoriaController categoriaCtrl = new CategoriaController();
    private final ProveedorController proveedorCtrl = new ProveedorController();

    private JTable tabla;
    private DefaultTableModel modeloTabla;
    private JTextField txtBuscar, txtCodigoSku, txtNombre, txtDimensiones, txtCostoEstandar, txtPrecio, txtStockActual, txtStockMinimo, txtImgUrl;
    private JComboBox<Categoria> cmbCategoria;
    private JComboBox<Proveedor> cmbProveedor;
    private JComboBox<String> cmbFiltroCategoria;
    private JButton btnNuevo, btnGuardar, btnEliminar, btnLimpiar;
    private int idSeleccionado = -1;

    public ProductoPanel(UsuarioController ctrl) {
        this.usuarioCtrl = ctrl;
        setBackground(MainFrame.COLOR_FONDO);
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(16, 16, 16, 16));
        inicializar();
        cargarTabla();
    }

    private void inicializar() {
        // === PANEL SUPERIOR: Titulo + Busqueda ===
        JPanel panelSuperior = new JPanel(new BorderLayout(12, 0));
        panelSuperior.setOpaque(false);

        JPanel panelTitulos = new JPanel();
        panelTitulos.setLayout(new BoxLayout(panelTitulos, BoxLayout.Y_AXIS));
        panelTitulos.setOpaque(false);

        JLabel lblTitulo = new JLabel("Catálogo de Productos Terminados (RF-04)");
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblTitulo.setForeground(MainFrame.COLOR_TEXTO);
        panelTitulos.add(lblTitulo);

        JLabel lblSub = new JLabel("Fichas técnicas con SKU único, costo estándar y stock protegido (solo modificable vía Kardex autorizado)");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblSub.setForeground(MainFrame.COLOR_TEXTO_SEC);
        panelTitulos.add(lblSub);

        panelSuperior.add(panelTitulos, BorderLayout.WEST);

        // Busqueda y filtro
        JPanel panelFiltros = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        panelFiltros.setOpaque(false);

        cmbFiltroCategoria = new JComboBox<>();
        estilizarCombo(cmbFiltroCategoria);
        cmbFiltroCategoria.setPreferredSize(new Dimension(190, 32));
        recargarCombosCatalogo();
        cmbFiltroCategoria.addActionListener(e -> {
            if (cmbFiltroCategoria.getItemCount() > 0) filtrar();
        });
        panelFiltros.add(cmbFiltroCategoria);

        txtBuscar = new JTextField(18);
        estilizarCampo(txtBuscar);
        añadirPlaceholder(txtBuscar, "Buscar SKU o nombre...");
        txtBuscar.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) { filtrar(); }
        });
        panelFiltros.add(txtBuscar);

        panelSuperior.add(panelFiltros, BorderLayout.EAST);
        add(panelSuperior, BorderLayout.NORTH);

        // === TABLA ===
        String[] columnas = {"ID", "SKU", "Nombre", "Dimensiones", "Costo Est.", "Precio", "Stock", "Mínimo", "Categoría", "Proveedor"};
        modeloTabla = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        tabla = new JTable(modeloTabla);
        estilizarTabla(tabla);
        configurarAnchosTabla();

        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tabla.getSelectedRow() >= 0) {
                cargarSeleccion();
            }
        });

        JScrollPane scrollTabla = new JScrollPane(tabla);
        estilizarScroll(scrollTabla);
        scrollTabla.setBorder(new LineBorder(MainFrame.COLOR_BORDE, 1, true));
        add(scrollTabla, BorderLayout.CENTER);

        // === PANEL DERECHO: Formulario completo RF-04 ===
        JPanel panelFormContenedor = new JPanel(new BorderLayout());
        panelFormContenedor.setBackground(MainFrame.COLOR_PANEL);
        panelFormContenedor.setBorder(new LineBorder(MainFrame.COLOR_BORDE, 1, true));
        panelFormContenedor.setPreferredSize(new Dimension(305, 0));

        JPanel panelForm = new JPanel();
        panelForm.setLayout(new BoxLayout(panelForm, BoxLayout.Y_AXIS));
        panelForm.setBackground(MainFrame.COLOR_PANEL);
        panelForm.setBorder(new EmptyBorder(14, 14, 14, 14));

        JLabel lblForm = new JLabel("Ficha Técnica del Asador");
        lblForm.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblForm.setForeground(MainFrame.COLOR_PRIMARIO);
        lblForm.setAlignmentX(Component.LEFT_ALIGNMENT);
        panelForm.add(lblForm);
        panelForm.add(Box.createVerticalStrut(10));

        txtCodigoSku = new JTextField();
        panelForm.add(crearCampoFormulario("Código SKU * (ej. ASAD-CLA-200L):", txtCodigoSku));

        txtNombre = new JTextField();
        panelForm.add(crearCampoFormulario("Nombre del Producto *:", txtNombre));

        txtDimensiones = new JTextField();
        panelForm.add(crearCampoFormulario("Dimensiones / Especificaciones:", txtDimensiones));

        txtCostoEstandar = new JTextField("0");
        panelForm.add(crearCampoFormulario("Costo Estándar Taller ($) *:", txtCostoEstandar));

        txtPrecio = new JTextField();
        panelForm.add(crearCampoFormulario("Precio Comercial Venta ($) *:", txtPrecio));

        txtStockActual = new JTextField("0");
        txtStockActual.setEditable(false);
        txtStockActual.setBackground(new Color(28, 28, 40));
        txtStockActual.setForeground(MainFrame.COLOR_ALERTA);
        txtStockActual.setToolTipText("Campo protegido (RF-04): el stock solo cambia tras documentos soporte autorizados en Kardex.");
        panelForm.add(crearCampoFormulario("Stock Actual (Solo Lectura / Kardex):", txtStockActual));

        txtStockMinimo = new JTextField("5");
        panelForm.add(crearCampoFormulario("Stock Mínimo de Alerta *:", txtStockMinimo));

        cmbCategoria = new JComboBox<>();
        estilizarCombo(cmbCategoria);
        panelForm.add(crearCampoFormulario("Línea / Categoría *:", cmbCategoria));

        cmbProveedor = new JComboBox<>();
        estilizarCombo(cmbProveedor);
        panelForm.add(crearCampoFormulario("Proveedor Principal *:", cmbProveedor));

        txtImgUrl = new JTextField();
        panelForm.add(crearCampoFormulario("Imagen URL (opcional):", txtImgUrl));

        recargarCombosFormulario();
        panelForm.add(Box.createVerticalStrut(10));

        // Botones CRUD
        JPanel panelBtns = new JPanel(new GridLayout(2, 2, 8, 8));
        panelBtns.setOpaque(false);
        panelBtns.setMaximumSize(new Dimension(280, 76));
        panelBtns.setAlignmentX(Component.LEFT_ALIGNMENT);

        btnNuevo = crearBoton("Nuevo", MainFrame.COLOR_PRIMARIO);
        btnGuardar = crearBoton("Guardar", MainFrame.COLOR_EXITO);
        btnEliminar = crearBoton("Desactivar", MainFrame.COLOR_ERROR);
        btnLimpiar = crearBoton("Limpiar", new Color(85, 88, 108));

        panelBtns.add(btnNuevo);
        panelBtns.add(btnGuardar);
        panelBtns.add(btnEliminar);
        panelBtns.add(btnLimpiar);
        panelForm.add(panelBtns);

        // Reglas Matriz de Control de Acceso (PDF pág. 40):
        // Admin (1): Crear/Editar/Desactivar | Jefe Prod (2): Crear y Editar Ficha | Otros: Solo Consulta
        boolean puedeEditarFicha = usuarioCtrl.esAdmin() || usuarioCtrl.esJefeProduccion();
        boolean puedeBorrar = usuarioCtrl.esAdmin();
        if (!puedeEditarFicha) {
            btnNuevo.setEnabled(false);
            btnGuardar.setEnabled(false);
            btnEliminar.setEnabled(false);
            btnLimpiar.setEnabled(false);
            txtCodigoSku.setEditable(false);
            txtNombre.setEditable(false);
            txtDimensiones.setEditable(false);
            txtCostoEstandar.setEditable(false);
            txtPrecio.setEditable(false);
            txtStockMinimo.setEditable(false);
            txtImgUrl.setEditable(false);
            cmbCategoria.setEnabled(false);
            cmbProveedor.setEnabled(false);
        } else if (!puedeBorrar) {
            btnEliminar.setEnabled(false);
            btnEliminar.setToolTipText("Solo el Administrador / Gerente puede desactivar referencias.");
        }

        // Acciones
        btnNuevo.addActionListener(e -> limpiarFormulario());
        btnLimpiar.addActionListener(e -> limpiarFormulario());
        btnGuardar.addActionListener(e -> guardar());
        btnEliminar.addActionListener(e -> eliminar());

        JScrollPane scrollForm = new JScrollPane(panelForm);
        estilizarScroll(scrollForm);
        scrollForm.setBorder(BorderFactory.createEmptyBorder());
        scrollForm.getVerticalScrollBar().setUnitIncrement(16);
        panelFormContenedor.add(scrollForm, BorderLayout.CENTER);

        add(panelFormContenedor, BorderLayout.EAST);
    }

    private void configurarAnchosTabla() {
        tabla.getColumnModel().getColumn(0).setPreferredWidth(40);
        tabla.getColumnModel().getColumn(0).setMaxWidth(55);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(115);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(190);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(180);
        tabla.getColumnModel().getColumn(4).setPreferredWidth(95);
        tabla.getColumnModel().getColumn(5).setPreferredWidth(95);
        tabla.getColumnModel().getColumn(6).setPreferredWidth(55);
        tabla.getColumnModel().getColumn(7).setPreferredWidth(55);
        tabla.getColumnModel().getColumn(8).setPreferredWidth(120);
        tabla.getColumnModel().getColumn(9).setPreferredWidth(120);
    }

    private void recargarCombosCatalogo() {
        if (cmbFiltroCategoria == null) return;
        int sel = cmbFiltroCategoria.getSelectedIndex();
        cmbFiltroCategoria.removeAllItems();
        cmbFiltroCategoria.addItem("Todas las categorías");
        for (Categoria c : categoriaCtrl.listarTodos()) {
            cmbFiltroCategoria.addItem(c.getNombreCategoria());
        }
        if (sel >= 0 && sel < cmbFiltroCategoria.getItemCount()) {
            cmbFiltroCategoria.setSelectedIndex(sel);
        }
    }

    private void recargarCombosFormulario() {
        if (cmbCategoria != null) {
            Categoria catSel = (Categoria) cmbCategoria.getSelectedItem();
            cmbCategoria.removeAllItems();
            for (Categoria c : categoriaCtrl.listarTodos()) {
                cmbCategoria.addItem(c);
            }
            if (catSel != null) {
                for (int i = 0; i < cmbCategoria.getItemCount(); i++) {
                    if (cmbCategoria.getItemAt(i).getIdCategoria() == catSel.getIdCategoria()) {
                        cmbCategoria.setSelectedIndex(i);
                        break;
                    }
                }
            }
        }
        if (cmbProveedor != null) {
            Proveedor provSel = (Proveedor) cmbProveedor.getSelectedItem();
            cmbProveedor.removeAllItems();
            for (Proveedor p : proveedorCtrl.listarTodos()) {
                cmbProveedor.addItem(p);
            }
            if (provSel != null) {
                for (int i = 0; i < cmbProveedor.getItemCount(); i++) {
                    if (cmbProveedor.getItemAt(i).getIdProveedor() == provSel.getIdProveedor()) {
                        cmbProveedor.setSelectedIndex(i);
                        break;
                    }
                }
            }
        }
    }

    @Override
    public void refrescarDatos() {
        recargarCombosCatalogo();
        recargarCombosFormulario();
        cargarTabla();
    }

    private void cargarTabla() {
        modeloTabla.setRowCount(0);
        List<Producto> productos = productoCtrl.listarTodos();
        List<Categoria> categorias = categoriaCtrl.listarTodos();
        List<Proveedor> proveedores = proveedorCtrl.listarTodos();

        for (Producto p : productos) {
            String catNombre = categorias.stream()
                .filter(c -> c.getIdCategoria() == p.getIdCategoria())
                .map(Categoria::getNombreCategoria).findFirst().orElse("-");
            String provNombre = proveedores.stream()
                .filter(pr -> pr.getIdProveedor() == p.getIdProveedor())
                .map(Proveedor::getEmpresa).findFirst().orElse("-");

            modeloTabla.addRow(new Object[]{
                p.getIdProducto(),
                p.getCodigoSku(),
                p.getNombreProducto(),
                p.getDimensiones(),
                String.format("$%,.0f", p.getCostoEstandar()),
                String.format("$%,.0f", p.getPrecio()),
                p.getStockActual(),
                p.getStockMinimo(),
                catNombre,
                provNombre
            });
        }
    }

    private void filtrar() {
        String busqueda = txtBuscar.getText().trim().toLowerCase();
        if (busqueda.equals("buscar sku o nombre...")) busqueda = "";
        int filtroIdx = cmbFiltroCategoria.getSelectedIndex();

        modeloTabla.setRowCount(0);
        List<Producto> productos;

        if (filtroIdx > 0) {
            List<Categoria> cats = categoriaCtrl.listarTodos();
            if (filtroIdx - 1 < cats.size()) {
                productos = productoCtrl.buscarPorCategoria(cats.get(filtroIdx - 1).getIdCategoria());
            } else {
                productos = productoCtrl.listarTodos();
            }
        } else {
            productos = busqueda.isEmpty() ? productoCtrl.listarTodos() : productoCtrl.buscarPorNombre(busqueda);
        }

        List<Categoria> categorias = categoriaCtrl.listarTodos();
        List<Proveedor> proveedores = proveedorCtrl.listarTodos();

        for (Producto p : productos) {
            if (!busqueda.isEmpty()
                    && !p.getNombreProducto().toLowerCase().contains(busqueda)
                    && !p.getCodigoSku().toLowerCase().contains(busqueda)) {
                continue;
            }

            String catNombre = categorias.stream()
                .filter(c -> c.getIdCategoria() == p.getIdCategoria())
                .map(Categoria::getNombreCategoria).findFirst().orElse("-");
            String provNombre = proveedores.stream()
                .filter(pr -> pr.getIdProveedor() == p.getIdProveedor())
                .map(Proveedor::getEmpresa).findFirst().orElse("-");

            modeloTabla.addRow(new Object[]{
                p.getIdProducto(),
                p.getCodigoSku(),
                p.getNombreProducto(),
                p.getDimensiones(),
                String.format("$%,.0f", p.getCostoEstandar()),
                String.format("$%,.0f", p.getPrecio()),
                p.getStockActual(),
                p.getStockMinimo(),
                catNombre,
                provNombre
            });
        }
    }

    private void cargarSeleccion() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) return;
        idSeleccionado = (int) modeloTabla.getValueAt(fila, 0);
        Producto p = productoCtrl.buscarPorId(idSeleccionado);
        if (p == null) return;

        txtCodigoSku.setText(p.getCodigoSku());
        txtNombre.setText(p.getNombreProducto());
        txtDimensiones.setText(p.getDimensiones());
        txtCostoEstandar.setText(String.valueOf(p.getCostoEstandar()));
        txtPrecio.setText(String.valueOf(p.getPrecio()));
        txtStockActual.setText(String.valueOf(p.getStockActual()));
        txtStockMinimo.setText(String.valueOf(p.getStockMinimo()));
        txtImgUrl.setText(p.getImgUrl() != null ? p.getImgUrl() : "");

        for (int i = 0; i < cmbCategoria.getItemCount(); i++) {
            if (cmbCategoria.getItemAt(i).getIdCategoria() == p.getIdCategoria()) {
                cmbCategoria.setSelectedIndex(i); break;
            }
        }
        for (int i = 0; i < cmbProveedor.getItemCount(); i++) {
            if (cmbProveedor.getItemAt(i).getIdProveedor() == p.getIdProveedor()) {
                cmbProveedor.setSelectedIndex(i); break;
            }
        }
    }

    private void guardar() {
        try {
            String sku = txtCodigoSku.getText().trim().toUpperCase();
            String nombre = txtNombre.getText().trim();
            String dimensiones = txtDimensiones.getText().trim();
            double costoEstandar = Double.parseDouble(txtCostoEstandar.getText().trim());
            double precio = Double.parseDouble(txtPrecio.getText().trim());
            int stockActual = idSeleccionado > 0 ? Integer.parseInt(txtStockActual.getText().trim()) : 0;
            int stockMinimo = Integer.parseInt(txtStockMinimo.getText().trim());
            Categoria cat = (Categoria) cmbCategoria.getSelectedItem();
            Proveedor prov = (Proveedor) cmbProveedor.getSelectedItem();

            if (sku.isEmpty() || nombre.isEmpty() || cat == null || prov == null) {
                JOptionPane.showMessageDialog(this, "Código SKU, Nombre, Categoría y Proveedor son obligatorios.",
                    "Validación RF-04", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (costoEstandar < 0 || precio < 0 || stockMinimo < 0) {
                JOptionPane.showMessageDialog(this, "Costo estándar, precio y stock mínimo no pueden ser negativos.",
                    "Validación RF-04", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (productoCtrl.existeSku(sku, idSeleccionado > 0 ? idSeleccionado : 0)) {
                JOptionPane.showMessageDialog(this, "El Código SKU '" + sku + "' ya se encuentra asignado a otro producto.",
                    "SKU Duplicado", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Producto p = new Producto(
                idSeleccionado > 0 ? idSeleccionado : 0,
                sku,
                nombre,
                dimensiones,
                costoEstandar,
                precio,
                stockActual,
                stockMinimo,
                cat.getIdCategoria(),
                prov.getIdProveedor(),
                txtImgUrl.getText().trim().isEmpty() ? null : txtImgUrl.getText().trim(),
                true
            );

            boolean exito = idSeleccionado > 0 ? productoCtrl.actualizar(p) : productoCtrl.guardar(p);

            if (exito) {
                JOptionPane.showMessageDialog(this,
                    idSeleccionado > 0
                        ? "Ficha técnica actualizada exitosamente."
                        : "Producto registrado en catálogo con stock inicial en 0.\nPara ingresar unidades use Movimientos -> Lote de Producción (RF-05).",
                    "Éxito RF-04", JOptionPane.INFORMATION_MESSAGE);
                limpiarFormulario();
                cargarTabla();
            } else {
                JOptionPane.showMessageDialog(this, "No se pudo guardar el producto. Verifica los datos y unicidad del SKU.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Costo estándar, precio y stock mínimo deben ser valores numéricos válidos.",
                "Error de Formato", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void eliminar() {
        if (idSeleccionado <= 0) {
            JOptionPane.showMessageDialog(this, "Selecciona un producto para desactivar.",
                "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int opcion = JOptionPane.showConfirmDialog(this,
            "Se aplicará borrado lógico (activo = FALSE) para conservar la trazabilidad en Kardex.\n¿Deseas desactivar este producto?",
            "Confirmar Desactivación (RF-04)",
            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (opcion == JOptionPane.YES_OPTION) {
            if (productoCtrl.eliminar(idSeleccionado)) {
                JOptionPane.showMessageDialog(this, "Producto desactivado del catálogo operativo.",
                    "Éxito", JOptionPane.INFORMATION_MESSAGE);
                limpiarFormulario();
                cargarTabla();
            } else {
                JOptionPane.showMessageDialog(this, "No se pudo desactivar el producto.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void limpiarFormulario() {
        idSeleccionado = -1;
        txtCodigoSku.setText("");
        txtNombre.setText("");
        txtDimensiones.setText("");
        txtCostoEstandar.setText("0");
        txtPrecio.setText("");
        txtStockActual.setText("0");
        txtStockMinimo.setText("5");
        txtImgUrl.setText("");
        if (cmbCategoria.getItemCount() > 0) cmbCategoria.setSelectedIndex(0);
        if (cmbProveedor.getItemCount() > 0) cmbProveedor.setSelectedIndex(0);
        tabla.clearSelection();
    }

    // === Metodos auxiliares de estilo compartidos ===

    private JPanel crearCampoFormulario(String label, JComponent campo) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setMaximumSize(new Dimension(280, 56));

        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lbl.setForeground(MainFrame.COLOR_TEXTO_SEC);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(lbl);
        panel.add(Box.createVerticalStrut(3));

        if (campo instanceof JTextField && campo != txtStockActual) {
            estilizarCampo((JTextField) campo);
        } else if (campo == txtStockActual) {
            txtStockActual.setFont(new Font("Segoe UI", Font.BOLD, 13));
            txtStockActual.setCaretColor(MainFrame.COLOR_PRIMARIO);
            txtStockActual.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(MainFrame.COLOR_BORDE, 1, true),
                new EmptyBorder(5, 8, 5, 8)
            ));
        }
        campo.setAlignmentX(Component.LEFT_ALIGNMENT);
        campo.setMaximumSize(new Dimension(280, 30));
        panel.add(campo);
        panel.add(Box.createVerticalStrut(5));
        return panel;
    }

    static void estilizarCampo(JTextField campo) {
        campo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        campo.setForeground(MainFrame.COLOR_TEXTO);
        campo.setBackground(MainFrame.COLOR_CAMPO);
        campo.setCaretColor(MainFrame.COLOR_PRIMARIO);
        campo.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(MainFrame.COLOR_BORDE, 1, true),
            new EmptyBorder(5, 8, 5, 8)
        ));
        campo.setDisabledTextColor(MainFrame.COLOR_TEXTO_SEC);
        campo.setSelectionColor(MainFrame.COLOR_PRIMARIO);
        campo.setSelectedTextColor(Color.WHITE);
    }

    static void añadirPlaceholder(JTextField campo, String placeholder) {
        campo.setText(placeholder);
        campo.setForeground(MainFrame.COLOR_TEXTO_SEC);
        campo.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                if (campo.getText().equals(placeholder)) {
                    campo.setText("");
                    campo.setForeground(MainFrame.COLOR_TEXTO);
                }
            }
            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                if (campo.getText().isEmpty()) {
                    campo.setText(placeholder);
                    campo.setForeground(MainFrame.COLOR_TEXTO_SEC);
                }
            }
        });
    }

    static void estilizarArea(JTextArea area) {
        area.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        area.setForeground(MainFrame.COLOR_TEXTO);
        area.setBackground(MainFrame.COLOR_CAMPO);
        area.setCaretColor(MainFrame.COLOR_PRIMARIO);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setSelectionColor(MainFrame.COLOR_PRIMARIO);
        area.setSelectedTextColor(Color.WHITE);
    }

    @SuppressWarnings("unchecked")
    static void estilizarCombo(JComboBox<?> combo) {
        combo.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton btn = new JButton() {
                    @Override
                    public void paint(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(MainFrame.COLOR_CAMPO);
                        g2.fillRect(0, 0, getWidth(), getHeight());

                        g2.setColor(MainFrame.COLOR_TEXTO_SEC);
                        g2.setStroke(new BasicStroke(2));
                        int w = getWidth();
                        int h = getHeight();
                        int size = 8;
                        int x = (w - size) / 2;
                        int y = (h - size / 2) / 2;
                        g2.drawPolyline(new int[]{x, x + size / 2, x + size}, new int[]{y, y + size / 2, y}, 3);
                        g2.dispose();
                    }
                };
                btn.setBackground(MainFrame.COLOR_CAMPO);
                btn.setBorder(BorderFactory.createEmptyBorder());
                btn.setContentAreaFilled(false);
                return btn;
            }
        });

        combo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        combo.setForeground(MainFrame.COLOR_TEXTO);
        combo.setBackground(MainFrame.COLOR_CAMPO);
        combo.setBorder(new LineBorder(MainFrame.COLOR_BORDE, 1, true));

        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                l.setOpaque(true);
                if (isSelected) {
                    l.setBackground(MainFrame.COLOR_PRIMARIO);
                    l.setForeground(Color.WHITE);
                } else {
                    l.setBackground(MainFrame.COLOR_CAMPO);
                    l.setForeground(MainFrame.COLOR_TEXTO);
                }
                l.setBorder(new EmptyBorder(4, 8, 4, 8));
                return l;
            }
        });

        for (int i = 0; i < combo.getComponentCount(); i++) {
            Component c = combo.getComponent(i);
            c.setBackground(MainFrame.COLOR_CAMPO);
            c.setForeground(MainFrame.COLOR_TEXTO);
        }
    }

    /**
     * Aplica un diseño oscuro personalizado a cualquier JTabbedPane,
     * eliminando por completo los fondos blancos y pestañas ilegibles del Windows L&F.
     */
    static void estilizarTabbedPane(JTabbedPane tabs) {
        tabs.setOpaque(true);
        tabs.setBackground(MainFrame.COLOR_FONDO);
        tabs.setForeground(MainFrame.COLOR_TEXTO);
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 12));
        tabs.setFocusable(false);
        tabs.setUI(new BasicTabbedPaneUI() {
            @Override
            protected void installDefaults() {
                super.installDefaults();
                highlight = MainFrame.COLOR_BORDE;
                lightHighlight = MainFrame.COLOR_BORDE;
                shadow = MainFrame.COLOR_BORDE;
                darkShadow = MainFrame.COLOR_BORDE;
                focus = MainFrame.COLOR_PRIMARIO;
                contentBorderInsets = new Insets(2, 2, 2, 2);
                tabInsets = new Insets(8, 14, 8, 14);
                selectedTabPadInsets = new Insets(0, 0, 0, 0);
                tabAreaInsets = new Insets(2, 2, 0, 2);
            }

            @Override
            protected void paintTabArea(Graphics g, int tabPlacement, int selectedIndex) {
                g.setColor(MainFrame.COLOR_FONDO);
                g.fillRect(0, 0, tabs.getWidth(), tabs.getHeight());
                super.paintTabArea(g, tabPlacement, selectedIndex);
            }

            @Override
            protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex, int x, int y, int w, int h, boolean isSelected) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isSelected ? MainFrame.COLOR_PANEL : MainFrame.COLOR_SIDEBAR);
                g2.fillRect(x, y, Math.max(0, w - 2), h);
                if (isSelected) {
                    g2.setColor(MainFrame.COLOR_PRIMARIO);
                    g2.fillRect(x, y, Math.max(0, w - 2), 3);
                }
                g2.dispose();
            }

            @Override
            protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex, int x, int y, int w, int h, boolean isSelected) {
                g.setColor(MainFrame.COLOR_BORDE);
                g.drawRect(x, y, Math.max(0, w - 2), h);
            }

            @Override
            protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {
                int width = tabs.getWidth();
                int height = tabs.getHeight();
                Insets insets = tabs.getInsets();
                int tabAreaHeight = calculateTabAreaHeight(tabPlacement, runCount, maxTabHeight);
                int x = insets.left;
                int y = insets.top + tabAreaHeight - 1;
                int w = width - insets.left - insets.right;
                int h = height - y - insets.bottom;
                g.setColor(MainFrame.COLOR_FONDO);
                g.fillRect(x, y, w, h);
                g.setColor(MainFrame.COLOR_BORDE);
                g.drawRect(x, y, Math.max(0, w - 1), Math.max(0, h - 1));
            }

            @Override
            protected void paintText(Graphics g, int tabPlacement, Font font, FontMetrics metrics,
                                     int tabIndex, String title, Rectangle textRect, boolean isSelected) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setFont(isSelected ? font.deriveFont(Font.BOLD) : font.deriveFont(Font.PLAIN));
                g2.setColor(isSelected ? MainFrame.COLOR_TEXTO : MainFrame.COLOR_TEXTO_SEC);
                g2.drawString(title, textRect.x, textRect.y + metrics.getAscent());
                g2.dispose();
            }

            @Override
            protected void paintFocusIndicator(Graphics g, int tabPlacement, Rectangle[] rects, int tabIndex,
                                               Rectangle iconRect, Rectangle textRect, boolean isSelected) {
            }
        });
    }

    /**
     * Estiliza JScrollPane y sus barras de desplazamiento para mantener coherencia oscura.
     */
    static void estilizarScroll(JScrollPane scroll) {
        scroll.setBackground(MainFrame.COLOR_PANEL);
        scroll.getViewport().setBackground(MainFrame.COLOR_PANEL);
        scroll.getVerticalScrollBar().setUI(crearScrollBarOscura());
        scroll.getHorizontalScrollBar().setUI(crearScrollBarOscura());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
    }

    private static BasicScrollBarUI crearScrollBarOscura() {
        return new BasicScrollBarUI() {
            @Override
            protected void configureScrollBarColors() {
                this.thumbColor = MainFrame.COLOR_BORDE;
                this.thumbDarkShadowColor = MainFrame.COLOR_BORDE;
                this.thumbHighlightColor = MainFrame.COLOR_TEXTO_SEC;
                this.trackColor = MainFrame.COLOR_FONDO;
            }
            @Override
            protected JButton createDecreaseButton(int orientation) { return botonVacio(); }
            @Override
            protected JButton createIncreaseButton(int orientation) { return botonVacio(); }
            private JButton botonVacio() {
                JButton b = new JButton();
                b.setPreferredSize(new Dimension(0, 0));
                b.setMinimumSize(new Dimension(0, 0));
                b.setMaximumSize(new Dimension(0, 0));
                return b;
            }
        };
    }

    static JButton crearBoton(String texto, Color color) {
        JButton btn = new JButton(texto);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setForeground(Color.WHITE);
        btn.setBackground(color);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    static void estilizarTabla(JTable tabla) {
        tabla.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tabla.setForeground(MainFrame.COLOR_TEXTO);
        tabla.setBackground(MainFrame.COLOR_PANEL);
        tabla.setSelectionBackground(new Color(255, 107, 53, 85));
        tabla.setSelectionForeground(Color.WHITE);
        tabla.setGridColor(MainFrame.COLOR_BORDE);
        tabla.setRowHeight(30);
        tabla.setShowGrid(true);
        tabla.setIntercellSpacing(new Dimension(1, 1));
        tabla.setFillsViewportHeight(true);

        tabla.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                l.setOpaque(true);
                l.setBackground(new Color(35, 35, 50));
                l.setForeground(MainFrame.COLOR_TEXTO);
                l.setFont(new Font("Segoe UI", Font.BOLD, 12));
                l.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 1, MainFrame.COLOR_BORDE));
                l.setHorizontalAlignment(SwingConstants.CENTER);
                return l;
            }
        });
        tabla.getTableHeader().setPreferredSize(new Dimension(0, 35));
    }
}
