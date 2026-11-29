package com.sigeiv.vista;

import java.util.List;

import com.sigeiv.controlador.UsuarioController;
import com.sigeiv.controlador.ProductoController;
import com.sigeiv.controlador.ProveedorController;
import com.sigeiv.controlador.CompraController;
import com.sigeiv.modelo.*;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.*;

/**
 * Panel de registro de Compras (abastecimiento de inventario).
 * Refresca historial y catalogos automaticamente al procesar compra o navegar al modulo.
 */
public class CompraPanel extends JPanel implements Refrescable {

    private final UsuarioController usuarioCtrl;
    private final ProductoController productoCtrl = new ProductoController();
    private final ProveedorController proveedorCtrl = new ProveedorController();
    private final CompraController compraCtrl = new CompraController();

    private JComboBox<ProveedorItem> cmbProveedor;
    private JComboBox<ProductoItem> cmbProducto;
    private JTextField txtCantidad, txtPrecioUnitario;
    private JTable tablaCarrito, tablaHist;
    private DefaultTableModel modeloCarrito, modeloHist;
    private JLabel lblTotal;
    private JButton btnAgregar, btnQuitar, btnProcesar;

    private final java.util.List<Object[]> carrito = new ArrayList<>();

    public CompraPanel(UsuarioController ctrl) {
        this.usuarioCtrl = ctrl;
        setBackground(MainFrame.COLOR_FONDO);
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(16, 16, 16, 16));
        inicializar();
    }

    @Override
    public void refrescarDatos() {
        cargarProveedores();
        cargarProductos();
        cargarHistorial();
    }

    private void inicializar() {
        JLabel lblTitulo = new JLabel("Registro de Compras a Proveedores");
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblTitulo.setForeground(MainFrame.COLOR_TEXTO);

        JPanel panelTop = new JPanel(new BorderLayout());
        panelTop.setOpaque(false);
        panelTop.add(lblTitulo, BorderLayout.WEST);
        add(panelTop, BorderLayout.NORTH);

        JPanel panelIzq = new JPanel();
        panelIzq.setLayout(new BoxLayout(panelIzq, BoxLayout.Y_AXIS));
        panelIzq.setBackground(MainFrame.COLOR_PANEL);
        panelIzq.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(MainFrame.COLOR_BORDE, 1, true), new EmptyBorder(16, 16, 16, 16)));
        panelIzq.setPreferredSize(new Dimension(310, 0));

        JLabel lblNuevaCompra = new JLabel("Nueva Compra");
        lblNuevaCompra.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblNuevaCompra.setForeground(MainFrame.COLOR_PRIMARIO);
        lblNuevaCompra.setAlignmentX(Component.LEFT_ALIGNMENT);
        panelIzq.add(lblNuevaCompra);
        panelIzq.add(Box.createVerticalStrut(16));

        JLabel lblProv = new JLabel("Proveedor:");
        lblProv.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblProv.setForeground(MainFrame.COLOR_TEXTO_SEC);
        lblProv.setAlignmentX(Component.LEFT_ALIGNMENT);
        panelIzq.add(lblProv);
        panelIzq.add(Box.createVerticalStrut(3));

        cmbProveedor = new JComboBox<>();
        ProductoPanel.estilizarCombo(cmbProveedor);
        cmbProveedor.setAlignmentX(Component.LEFT_ALIGNMENT);
        cmbProveedor.setMaximumSize(new Dimension(310, 30));
        cmbProveedor.addActionListener(e -> cargarProductos());
        panelIzq.add(cmbProveedor);
        panelIzq.add(Box.createVerticalStrut(12));

        JLabel lblProd = new JLabel("Producto:");
        lblProd.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblProd.setForeground(MainFrame.COLOR_TEXTO_SEC);
        lblProd.setAlignmentX(Component.LEFT_ALIGNMENT);
        panelIzq.add(lblProd);
        panelIzq.add(Box.createVerticalStrut(3));

        cmbProducto = new JComboBox<>();
        ProductoPanel.estilizarCombo(cmbProducto);
        cmbProducto.setAlignmentX(Component.LEFT_ALIGNMENT);
        cmbProducto.setMaximumSize(new Dimension(310, 30));
        panelIzq.add(cmbProducto);
        panelIzq.add(Box.createVerticalStrut(12));

        JLabel lblCant = new JLabel("Cantidad:");
        lblCant.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblCant.setForeground(MainFrame.COLOR_TEXTO_SEC);
        lblCant.setAlignmentX(Component.LEFT_ALIGNMENT);
        panelIzq.add(lblCant);
        panelIzq.add(Box.createVerticalStrut(3));

        txtCantidad = new JTextField("1");
        ProductoPanel.estilizarCampo(txtCantidad);
        txtCantidad.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtCantidad.setMaximumSize(new Dimension(310, 30));
        panelIzq.add(txtCantidad);
        panelIzq.add(Box.createVerticalStrut(12));

        JLabel lblPrecio = new JLabel("Costo / Precio Unitario:");
        lblPrecio.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblPrecio.setForeground(MainFrame.COLOR_TEXTO_SEC);
        lblPrecio.setAlignmentX(Component.LEFT_ALIGNMENT);
        panelIzq.add(lblPrecio);
        panelIzq.add(Box.createVerticalStrut(3));

        txtPrecioUnitario = new JTextField();
        ProductoPanel.estilizarCampo(txtPrecioUnitario);
        txtPrecioUnitario.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtPrecioUnitario.setMaximumSize(new Dimension(310, 30));
        cmbProducto.addActionListener(e -> {
            ProductoItem item = (ProductoItem) cmbProducto.getSelectedItem();
            if (item != null) {
                double sugerido = item.producto.getCostoEstandar() > 0 ? item.producto.getCostoEstandar() : item.producto.getPrecio();
                txtPrecioUnitario.setText(String.valueOf(sugerido));
            }
        });
        panelIzq.add(txtPrecioUnitario);
        panelIzq.add(Box.createVerticalStrut(16));

        btnAgregar = ProductoPanel.crearBoton("Agregar al Carrito", MainFrame.COLOR_PRIMARIO);
        btnAgregar.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnAgregar.setMaximumSize(new Dimension(310, 36));
        btnAgregar.addActionListener(e -> agregarAlCarrito());
        panelIzq.add(btnAgregar);
        panelIzq.add(Box.createVerticalStrut(8));

        btnQuitar = ProductoPanel.crearBoton("Quitar Seleccionado", MainFrame.COLOR_ERROR);
        btnQuitar.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnQuitar.setMaximumSize(new Dimension(310, 36));
        btnQuitar.addActionListener(e -> quitarDelCarrito());
        panelIzq.add(btnQuitar);

        panelIzq.add(Box.createVerticalGlue());

        lblTotal = new JLabel("Total: $0.00");
        lblTotal.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblTotal.setForeground(MainFrame.COLOR_EXITO);
        lblTotal.setAlignmentX(Component.LEFT_ALIGNMENT);
        panelIzq.add(lblTotal);
        panelIzq.add(Box.createVerticalStrut(12));

        btnProcesar = ProductoPanel.crearBoton("Procesar Compra", MainFrame.COLOR_EXITO);
        btnProcesar.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnProcesar.setMaximumSize(new Dimension(310, 40));
        btnProcesar.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnProcesar.addActionListener(e -> procesarCompra());
        panelIzq.add(btnProcesar);

        if (!usuarioCtrl.esAdmin()) {
            btnAgregar.setEnabled(false); btnQuitar.setEnabled(false); btnProcesar.setEnabled(false);
        }

        add(panelIzq, BorderLayout.WEST);

        String[] cols = {"SKU", "Producto", "Precio Unit.", "Cantidad", "Subtotal"};
        modeloCarrito = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaCarrito = new JTable(modeloCarrito);
        ProductoPanel.estilizarTabla(tablaCarrito);

        JScrollPane scroll = new JScrollPane(tablaCarrito);
        ProductoPanel.estilizarScroll(scroll);
        scroll.setBorder(new LineBorder(MainFrame.COLOR_BORDE, 1, true));
        add(scroll, BorderLayout.CENTER);

        JPanel panelHist = new JPanel(new BorderLayout(0, 8));
        panelHist.setBackground(MainFrame.COLOR_PANEL);
        panelHist.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(MainFrame.COLOR_BORDE, 1, true), new EmptyBorder(12, 12, 12, 12)));
        panelHist.setPreferredSize(new Dimension(270, 0));

        JLabel lblHist = new JLabel("Últimas Compras");
        lblHist.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblHist.setForeground(MainFrame.COLOR_PRIMARIO);
        panelHist.add(lblHist, BorderLayout.NORTH);

        modeloHist = new DefaultTableModel(new String[]{"ID", "Fecha", "Total"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaHist = new JTable(modeloHist);
        ProductoPanel.estilizarTabla(tablaHist);

        JScrollPane scrollHist = new JScrollPane(tablaHist);
        ProductoPanel.estilizarScroll(scrollHist);
        scrollHist.setBorder(BorderFactory.createEmptyBorder());
        panelHist.add(scrollHist, BorderLayout.CENTER);
        add(panelHist, BorderLayout.EAST);
    }

    private void cargarProveedores() {
        if (!carrito.isEmpty()) return;
        cmbProveedor.removeAllItems();
        for (Proveedor p : proveedorCtrl.listarTodos()) {
            cmbProveedor.addItem(new ProveedorItem(p));
        }
    }

    private void cargarProductos() {
        cmbProducto.removeAllItems();
        ProveedorItem prov = (ProveedorItem) cmbProveedor.getSelectedItem();
        if (prov == null) return;

        List<Producto> productos = productoCtrl.buscarPorProveedor(prov.proveedor.getIdProveedor());
        for (Producto p : productos) {
            cmbProducto.addItem(new ProductoItem(p));
        }
    }

    private void cargarHistorial() {
        modeloHist.setRowCount(0);
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd/MM/yy HH:mm");
        for (Compra c : compraCtrl.listarTodas()) {
            if (modeloHist.getRowCount() >= 20) break;
            modeloHist.addRow(new Object[]{
                c.getIdCompra(),
                sdf.format(c.getFecha()),
                String.format("$%,.2f", c.getTotal())
            });
        }
    }

    private void agregarAlCarrito() {
        ProductoItem item = (ProductoItem) cmbProducto.getSelectedItem();
        if (item == null) { JOptionPane.showMessageDialog(this, "Selecciona un producto."); return; }
        try {
            int cantidad = Integer.parseInt(txtCantidad.getText().trim());
            double precioUnit = Double.parseDouble(txtPrecioUnitario.getText().trim());
            if (cantidad <= 0) throw new NumberFormatException();
            if (precioUnit < 0) {
                JOptionPane.showMessageDialog(this, "El precio unitario debe ser positivo.",
                    "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            double subtotal = precioUnit * cantidad;
            carrito.add(new Object[]{ item.producto, cantidad, precioUnit, subtotal });
            modeloCarrito.addRow(new Object[]{
                item.producto.getCodigoSku(),
                item.producto.getNombreProducto(),
                String.format("$%,.2f", precioUnit),
                cantidad,
                String.format("$%,.2f", subtotal)
            });
            actualizarTotal();
            txtCantidad.setText("1");
            cmbProveedor.setEnabled(false);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Cantidad y precio deben ser números válidos positivos.",
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void quitarDelCarrito() {
        int fila = tablaCarrito.getSelectedRow();
        if (fila >= 0) {
            carrito.remove(fila);
            modeloCarrito.removeRow(fila);
            actualizarTotal();
            if (carrito.isEmpty()) cmbProveedor.setEnabled(true);
        }
    }

    private void actualizarTotal() {
        double total = 0;
        for (Object[] item : carrito) total += (double) item[3];
        lblTotal.setText("Total: $" + String.format("%,.2f", total));
    }

    private void procesarCompra() {
        if (carrito.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Agrega productos al carrito primero.",
                "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        ProveedorItem provItem = (ProveedorItem) cmbProveedor.getSelectedItem();
        if (provItem == null) { JOptionPane.showMessageDialog(this, "Selecciona un proveedor."); return; }

        int confirm = JOptionPane.showConfirmDialog(this, "¿Confirmar la compra e ingresar al Kardex?",
            "Procesar Compra", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        double total = 0;
        for (Object[] item : carrito) total += (double) item[3];

        Compra compra = new Compra(0, new Date(), total,
            provItem.proveedor.getIdProveedor(),
            usuarioCtrl.getUsuarioLogueado().getIdUsuario());

        List<DetalleCompra> detalles = new ArrayList<>();
        for (Object[] item : carrito) {
            Producto prod = (Producto) item[0];
            int cantidad = (int) item[1];
            double precioUnit = (double) item[2];
            detalles.add(new DetalleCompra(0, 0, prod.getIdProducto(), cantidad, precioUnit));
        }

        if (compraCtrl.procesarCompra(compra, detalles)) {
            JOptionPane.showMessageDialog(this,
                "Compra #" + compra.getIdCompra() + " procesada exitosamente.\nTotal: $"
                + String.format("%,.2f", total) + "\nStock y Kardex actualizados.",
                "Compra Exitosa", JOptionPane.INFORMATION_MESSAGE);

            carrito.clear();
            modeloCarrito.setRowCount(0);
            actualizarTotal();
            cmbProveedor.setEnabled(true);
            cargarProductos();
            cargarHistorial();
        } else {
            JOptionPane.showMessageDialog(this, "Error al registrar la compra.",
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static class ProveedorItem {
        Proveedor proveedor;
        ProveedorItem(Proveedor p) { this.proveedor = p; }
        @Override public String toString() {
            return proveedor.getEmpresa() + " (" + proveedor.getContacto() + ")";
        }
    }

    private static class ProductoItem {
        Producto producto;
        ProductoItem(Producto p) { this.producto = p; }
        @Override public String toString() {
            return "[" + producto.getCodigoSku() + "] " + producto.getNombreProducto() +
                   " (Stock: " + producto.getStockActual() + ")";
        }
    }
}
