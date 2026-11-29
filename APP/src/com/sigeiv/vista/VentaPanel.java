package com.sigeiv.vista;

import java.util.List;

import com.sigeiv.controlador.UsuarioController;
import com.sigeiv.controlador.ProductoController;
import com.sigeiv.controlador.ClienteController;
import com.sigeiv.controlador.VentaController;
import com.sigeiv.modelo.*;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.*;

/**
 * Panel de registro de Ventas (RF-06).
 * Valida stock acumulativo en carrito, genera remision automatica SAL_VENT en Kardex
 * y refresca historial de ventas en vivo tras cada transaccion ACID.
 */
public class VentaPanel extends JPanel implements Refrescable {

    private final UsuarioController usuarioCtrl;
    private final ProductoController productoCtrl = new ProductoController();
    private final ClienteController clienteCtrl = new ClienteController();
    private final VentaController ventaCtrl = new VentaController();

    private JComboBox<ClienteItem> cmbCliente;
    private JComboBox<ProductoItem> cmbProducto;
    private JTextField txtCantidad;
    private JTable tablaCarrito, tablaHist;
    private DefaultTableModel modeloCarrito, modeloHist;
    private JLabel lblTotal;
    private JButton btnAgregar, btnQuitar, btnProcesar;

    private final java.util.List<Object[]> carrito = new ArrayList<>();

    public VentaPanel(UsuarioController ctrl) {
        this.usuarioCtrl = ctrl;
        setBackground(MainFrame.COLOR_FONDO);
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(16, 16, 16, 16));
        inicializar();
    }

    @Override
    public void refrescarDatos() {
        cargarClientes();
        cargarProductos();
        cargarHistorial();
    }

    private void inicializar() {
        JLabel lblTitulo = new JLabel("Registro de Ventas y Despachos (RF-06)");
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

        JLabel lblNuevaVenta = new JLabel("Nueva Venta / Remisión");
        lblNuevaVenta.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblNuevaVenta.setForeground(MainFrame.COLOR_PRIMARIO);
        lblNuevaVenta.setAlignmentX(Component.LEFT_ALIGNMENT);
        panelIzq.add(lblNuevaVenta);
        panelIzq.add(Box.createVerticalStrut(16));

        JLabel lblCli = new JLabel("Cliente:");
        lblCli.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblCli.setForeground(MainFrame.COLOR_TEXTO_SEC);
        lblCli.setAlignmentX(Component.LEFT_ALIGNMENT);
        panelIzq.add(lblCli);
        panelIzq.add(Box.createVerticalStrut(3));

        cmbCliente = new JComboBox<>();
        ProductoPanel.estilizarCombo(cmbCliente);
        cmbCliente.setAlignmentX(Component.LEFT_ALIGNMENT);
        cmbCliente.setMaximumSize(new Dimension(310, 30));
        panelIzq.add(cmbCliente);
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

        btnProcesar = ProductoPanel.crearBoton("Procesar Venta", MainFrame.COLOR_EXITO);
        btnProcesar.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnProcesar.setMaximumSize(new Dimension(310, 40));
        btnProcesar.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnProcesar.addActionListener(e -> procesarVenta());
        panelIzq.add(btnProcesar);

        // Matriz PDF pág. 40: Admin y Asesor Comercial elaboran/autorizan venta; Almacen/Auditor solo consulta
        boolean puedeVender = usuarioCtrl.esAdmin() || usuarioCtrl.esAsesorComercial();
        if (!puedeVender) {
            btnAgregar.setEnabled(false);
            btnQuitar.setEnabled(false);
            btnProcesar.setEnabled(false);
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

        JLabel lblHist = new JLabel("Últimas Ventas Registradas");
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

    private void cargarClientes() {
        cmbCliente.removeAllItems();
        for (Cliente c : clienteCtrl.listarTodos()) {
            cmbCliente.addItem(new ClienteItem(c));
        }
    }

    private void cargarProductos() {
        cmbProducto.removeAllItems();
        for (Producto p : productoCtrl.listarTodos()) {
            if (p.getStockActual() > 0) {
                cmbProducto.addItem(new ProductoItem(p));
            }
        }
    }

    private void cargarHistorial() {
        modeloHist.setRowCount(0);
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd/MM/yy HH:mm");
        for (Venta v : ventaCtrl.listarTodas()) {
            if (modeloHist.getRowCount() >= 20) break;
            modeloHist.addRow(new Object[]{
                v.getIdVenta(),
                sdf.format(v.getFecha()),
                String.format("$%,.2f", v.getTotal())
            });
        }
    }

    private void agregarAlCarrito() {
        ProductoItem item = (ProductoItem) cmbProducto.getSelectedItem();
        if (item == null) { JOptionPane.showMessageDialog(this, "Selecciona un producto."); return; }
        try {
            int cantidad = Integer.parseInt(txtCantidad.getText().trim());
            if (cantidad <= 0) throw new NumberFormatException();

            int yaEnCarrito = 0;
            for (Object[] row : carrito) {
                Producto pRow = (Producto) row[0];
                if (pRow.getIdProducto() == item.producto.getIdProducto()) {
                    yaEnCarrito += (int) row[1];
                }
            }

            if (yaEnCarrito + cantidad > item.producto.getStockActual()) {
                JOptionPane.showMessageDialog(this,
                    "Stock insuficiente considerando los ítems ya agregados al carrito.\nDisponible en bodega: " +
                    item.producto.getStockActual() + " | En carrito: " + yaEnCarrito,
                    "Control de Stock", JOptionPane.WARNING_MESSAGE);
                return;
            }

            double subtotal = item.producto.getPrecio() * cantidad;
            carrito.add(new Object[]{ item.producto, cantidad, subtotal });
            modeloCarrito.addRow(new Object[]{
                item.producto.getCodigoSku(),
                item.producto.getNombreProducto(),
                String.format("$%,.2f", item.producto.getPrecio()),
                cantidad,
                String.format("$%,.2f", subtotal)
            });
            actualizarTotal();
            txtCantidad.setText("1");
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Cantidad debe ser un número positivo.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void quitarDelCarrito() {
        int fila = tablaCarrito.getSelectedRow();
        if (fila >= 0) {
            carrito.remove(fila);
            modeloCarrito.removeRow(fila);
            actualizarTotal();
        }
    }

    private void actualizarTotal() {
        double total = 0;
        for (Object[] item : carrito) total += (double) item[2];
        lblTotal.setText("Total: $" + String.format("%,.2f", total));
    }

    private void procesarVenta() {
        if (carrito.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Agrega productos al carrito primero.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        ClienteItem clienteItem = (ClienteItem) cmbCliente.getSelectedItem();
        if (clienteItem == null) { JOptionPane.showMessageDialog(this, "Selecciona un cliente."); return; }

        int confirm = JOptionPane.showConfirmDialog(this,
            "¿Confirmar la venta y generar remisión en Kardex?",
            "Procesar Venta", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        double total = 0;
        for (Object[] item : carrito) total += (double) item[2];

        Venta venta = new Venta(0, new Date(), clienteItem.cliente.getIdCliente(),
            usuarioCtrl.getUsuarioLogueado().getIdUsuario(), total);

        List<DetalleVenta> detalles = new ArrayList<>();
        for (Object[] item : carrito) {
            Producto prod = (Producto) item[0];
            int cantidad = (int) item[1];
            double subtotal = (double) item[2];
            detalles.add(new DetalleVenta(0, 0, prod.getIdProducto(), cantidad, prod.getPrecio(), subtotal));
        }

        if (ventaCtrl.procesarVenta(venta, detalles)) {
            JOptionPane.showMessageDialog(this,
                "Venta #" + venta.getIdVenta() + " procesada exitosamente.\n" +
                "Remisión: REM-VTA-" + venta.getIdVenta() + " registrada en Kardex y Auditoría.\n" +
                "Total: $" + String.format("%,.2f", total),
                "Venta Exitosa", JOptionPane.INFORMATION_MESSAGE);

            carrito.clear();
            modeloCarrito.setRowCount(0);
            actualizarTotal();
            cargarProductos();
            cargarHistorial();
        } else {
            JOptionPane.showMessageDialog(this, "Error al registrar la venta. Verifique existencias de stock.",
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static class ClienteItem {
        Cliente cliente;
        ClienteItem(Cliente c) { this.cliente = c; }
        @Override public String toString() { return cliente.getNombreCliente() + " (" + cliente.getDni() + ")"; }
    }

    private static class ProductoItem {
        Producto producto;
        ProductoItem(Producto p) { this.producto = p; }
        @Override public String toString() {
            return "[" + producto.getCodigoSku() + "] " + producto.getNombreProducto() +
                   " - $" + String.format("%,.0f", producto.getPrecio()) +
                   " (Stock: " + producto.getStockActual() + ")";
        }
    }
}
