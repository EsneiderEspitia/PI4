package com.sigeiv.vista;

import com.sigeiv.controlador.UsuarioController;
import com.sigeiv.modelo.Usuario;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.HashMap;
import java.util.Map;

/**
 * Ventana principal del sistema SIGEIV-Volcano.
 * Contiene navegacion lateral con desplazamiento fluido, tema oscuro consistente,
 * carga bajo demanda por modulo y control de acceso estricto segun Matriz de Roles (RF-01, RF-02).
 */
public class MainFrame extends JFrame {

    private final UsuarioController usuarioCtrl;
    private JPanel panelContenido;
    private CardLayout cardLayout;
    private final Map<String, JPanel> modulosMap = new HashMap<>();

    public static void aplicarTema() {
        try {
            // 1. Cargar Look & Feel del sistema PRIMERO para evitar que sobreescriba nuestros UIDefaults
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());

            // 2. Aplicar paleta oscura global DESPUES del L&F
            UIManager.put("Panel.background", COLOR_FONDO);
            UIManager.put("Label.foreground", COLOR_TEXTO);
            UIManager.put("CheckBox.background", COLOR_PANEL);
            UIManager.put("CheckBox.foreground", COLOR_TEXTO);
            UIManager.put("RadioButton.background", COLOR_PANEL);
            UIManager.put("RadioButton.foreground", COLOR_TEXTO);

            UIManager.put("ComboBox.background", COLOR_CAMPO);
            UIManager.put("ComboBox.foreground", COLOR_TEXTO);
            UIManager.put("ComboBox.selectionBackground", COLOR_PRIMARIO);
            UIManager.put("ComboBox.selectionForeground", Color.WHITE);
            UIManager.put("ComboBox.buttonBackground", COLOR_CAMPO);
            UIManager.put("ComboBox.buttonShadow", COLOR_BORDE);

            UIManager.put("TextField.background", COLOR_CAMPO);
            UIManager.put("TextField.foreground", COLOR_TEXTO);
            UIManager.put("PasswordField.background", COLOR_CAMPO);
            UIManager.put("PasswordField.foreground", COLOR_TEXTO);
            UIManager.put("TextArea.background", COLOR_CAMPO);
            UIManager.put("TextArea.foreground", COLOR_TEXTO);

            UIManager.put("OptionPane.background", COLOR_PANEL);
            UIManager.put("OptionPane.messageForeground", COLOR_TEXTO);
            UIManager.put("OptionPane.foreground", COLOR_TEXTO);

            UIManager.put("Table.background", COLOR_PANEL);
            UIManager.put("Table.foreground", COLOR_TEXTO);
            UIManager.put("Table.gridColor", COLOR_BORDE);
            UIManager.put("TableHeader.background", new Color(35, 35, 50));
            UIManager.put("TableHeader.foreground", COLOR_TEXTO);

            UIManager.put("ScrollPane.background", COLOR_FONDO);
            UIManager.put("Viewport.background", COLOR_PANEL);

            UIManager.put("TabbedPane.background", COLOR_FONDO);
            UIManager.put("TabbedPane.foreground", COLOR_TEXTO);
            UIManager.put("TabbedPane.contentAreaColor", COLOR_FONDO);
            UIManager.put("TabbedPane.selected", COLOR_PANEL);
            UIManager.put("TabbedPane.focus", COLOR_PRIMARIO);
            UIManager.put("TabbedPane.contentOpaque", Boolean.TRUE);

            UIManager.put("ToolTip.background", COLOR_PANEL);
            UIManager.put("ToolTip.foreground", COLOR_TEXTO);
            UIManager.put("ToolTip.border", new LineBorder(COLOR_BORDE, 1));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Colores oficiales del tema Volcano
    static final Color COLOR_FONDO = new Color(18, 18, 24);
    static final Color COLOR_SIDEBAR = new Color(22, 22, 32);
    static final Color COLOR_PANEL = new Color(28, 28, 38);
    static final Color COLOR_PRIMARIO = new Color(255, 107, 53);
    static final Color COLOR_PRIMARIO_HOVER = new Color(255, 133, 89);
    static final Color COLOR_TEXTO = new Color(230, 230, 240);
    static final Color COLOR_TEXTO_SEC = new Color(160, 160, 180);
    static final Color COLOR_CAMPO = new Color(38, 38, 52);
    static final Color COLOR_BORDE = new Color(58, 58, 78);
    static final Color COLOR_EXITO = new Color(76, 175, 80);
    static final Color COLOR_ALERTA = new Color(255, 193, 7);
    static final Color COLOR_ERROR = new Color(255, 82, 82);
    static final Color COLOR_BTN_SIDEBAR = new Color(32, 32, 46);
    static final Color COLOR_BTN_ACTIVE = new Color(45, 30, 30);

    private JButton btnActivo = null;

    public MainFrame(UsuarioController ctrl) {
        this.usuarioCtrl = ctrl;
        configurarVentana();
        inicializarComponentes();
        setVisible(true);
    }

    private void configurarVentana() {
        Usuario u = usuarioCtrl.getUsuarioLogueado();
        setTitle("SIGEIV-Volcano - " + u.getNombreUsuario() + " [" + obtenerNombreRol(u.getIdRol()) + "]");
        setSize(1240, 760);
        setMinimumSize(new Dimension(1024, 640));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(COLOR_FONDO);
    }

    private void registrarModulo(String clave, JPanel panel) {
        modulosMap.put(clave, panel);
        panelContenido.add(panel, clave);
    }

    private void inicializarComponentes() {
        setLayout(new BorderLayout());

        // === SIDEBAR ===
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(COLOR_SIDEBAR);
        sidebar.setPreferredSize(new Dimension(205, 0));
        sidebar.setBorder(new MatteBorder(0, 0, 0, 1, COLOR_BORDE));

        // Cabecera del sidebar
        JPanel sidebarTop = new JPanel();
        sidebarTop.setLayout(new BoxLayout(sidebarTop, BoxLayout.Y_AXIS));
        sidebarTop.setBackground(COLOR_SIDEBAR);

        JPanel logoPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
        logoPanel.setBackground(COLOR_SIDEBAR);
        logoPanel.setBorder(new EmptyBorder(18, 0, 8, 0));
        logoPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lblLogo = new JLabel("SIGEIV-Volcano");
        lblLogo.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblLogo.setForeground(COLOR_PRIMARIO);
        logoPanel.add(lblLogo);
        logoPanel.setMaximumSize(new Dimension(205, 52));
        sidebarTop.add(logoPanel);

        sidebarTop.add(crearSeparador());

        JPanel userPanel = new JPanel();
        userPanel.setLayout(new BoxLayout(userPanel, BoxLayout.Y_AXIS));
        userPanel.setBackground(COLOR_SIDEBAR);
        userPanel.setBorder(new EmptyBorder(8, 15, 8, 15));
        userPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        userPanel.setMaximumSize(new Dimension(205, 48));

        Usuario u = usuarioCtrl.getUsuarioLogueado();
        JLabel lblUsuario = new JLabel(u.getNombreUsuario());
        lblUsuario.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblUsuario.setForeground(COLOR_TEXTO);
        lblUsuario.setAlignmentX(Component.LEFT_ALIGNMENT);
        userPanel.add(lblUsuario);

        JLabel lblRol = new JLabel(obtenerNombreRol(u.getIdRol()));
        lblRol.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        lblRol.setForeground(COLOR_TEXTO_SEC);
        lblRol.setAlignmentX(Component.LEFT_ALIGNMENT);
        userPanel.add(lblRol);
        sidebarTop.add(userPanel);

        sidebarTop.add(crearSeparador());
        sidebar.add(sidebarTop, BorderLayout.NORTH);

        // === PANEL DE CONTENIDO ===
        cardLayout = new CardLayout();
        panelContenido = new JPanel(cardLayout);
        panelContenido.setBackground(COLOR_FONDO);

        registrarModulo("productos", new ProductoPanel(usuarioCtrl));
        registrarModulo("clientes", new ClientePanel(usuarioCtrl));
        registrarModulo("proveedores", new ProveedorPanel(usuarioCtrl));
        registrarModulo("categorias", new CategoriaPanel(usuarioCtrl));
        registrarModulo("usuarios", new UsuarioPanel(usuarioCtrl));
        registrarModulo("ventas", new VentaPanel(usuarioCtrl));
        registrarModulo("compras", new CompraPanel(usuarioCtrl));
        registrarModulo("movimientos", new MovimientoInventarioPanel(usuarioCtrl));
        registrarModulo("inventario", new InventarioPanel(usuarioCtrl));
        registrarModulo("kardex", new KardexPanel(usuarioCtrl));
        registrarModulo("autorizaciones", new AutorizacionesPanel(usuarioCtrl));
        registrarModulo("reportes", new ReportePanel(usuarioCtrl));

        // Botones del sidebar en contenedor desplazable
        JPanel menuPanel = new JPanel();
        menuPanel.setLayout(new BoxLayout(menuPanel, BoxLayout.Y_AXIS));
        menuPanel.setBackground(COLOR_SIDEBAR);
        menuPanel.setBorder(new EmptyBorder(6, 0, 6, 0));

        JButton btnProductos = crearBotonSidebar("Productos", "productos");
        JButton btnClientes = crearBotonSidebar("Clientes", "clientes");
        JButton btnProveedores = crearBotonSidebar("Proveedores", "proveedores");
        JButton btnCategorias = crearBotonSidebar("Categorías", "categorias");
        JButton btnUsuarios = crearBotonSidebar("Usuarios", "usuarios");
        JButton btnVentas = crearBotonSidebar("Ventas", "ventas");
        JButton btnCompras = crearBotonSidebar("Compras", "compras");
        JButton btnMovimientos = crearBotonSidebar("Movimientos", "movimientos");
        JButton btnInventario = crearBotonSidebar("Inventario", "inventario");
        JButton btnKardex = crearBotonSidebar("Kardex", "kardex");
        JButton btnAutorizaciones = crearBotonSidebar("Autorizaciones", "autorizaciones");
        JButton btnReportes = crearBotonSidebar("Reportes", "reportes");

        // Control de visibilidad segun Matriz de Control de Acceso (PDF S4 págs. 40-41)
        // Roles: 1=Admin/Gerente, 2=Jefe Produccion, 3=Almacen, 4=Asesor Comercial, 5=Auditor
        int idRol = u.getIdRol();
        boolean esAdmin    = (idRol == 1);
        boolean esJefeProd = (idRol == 2);
        boolean esAlmacen  = (idRol == 3);
        boolean esAsesor   = (idRol == 4);
        boolean esAuditor  = (idRol == 5);

        btnClientes.setVisible(esAdmin || esAlmacen || esAsesor);
        btnProveedores.setVisible(esAdmin);
        btnCategorias.setVisible(esAdmin || esJefeProd);
        btnUsuarios.setVisible(esAdmin);
        btnVentas.setVisible(esAdmin || esAlmacen || esAsesor);
        btnCompras.setVisible(esAdmin);
        btnMovimientos.setVisible(!esAuditor);
        btnInventario.setVisible(true); // Todos consultan disponibilidad/semaforizacion (RF-11)
        btnKardex.setVisible(!esAsesor);
        btnAutorizaciones.setVisible(true);
        btnReportes.setVisible(!esAsesor);

        menuPanel.add(btnProductos);
        menuPanel.add(btnClientes);
        menuPanel.add(btnProveedores);
        menuPanel.add(btnCategorias);
        menuPanel.add(btnUsuarios);
        menuPanel.add(Box.createVerticalStrut(4));
        menuPanel.add(crearSeparador());
        menuPanel.add(Box.createVerticalStrut(4));
        menuPanel.add(btnVentas);
        menuPanel.add(btnCompras);
        menuPanel.add(btnMovimientos);
        menuPanel.add(btnInventario);
        menuPanel.add(btnKardex);
        menuPanel.add(btnAutorizaciones);
        menuPanel.add(btnReportes);

        JScrollPane scrollMenu = new JScrollPane(menuPanel);
        ProductoPanel.estilizarScroll(scrollMenu);
        scrollMenu.setBorder(BorderFactory.createEmptyBorder());
        scrollMenu.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollMenu.getViewport().setBackground(COLOR_SIDEBAR);
        sidebar.add(scrollMenu, BorderLayout.CENTER);

        // Pie fijo con Cerrar Sesion
        JPanel sidebarFooter = new JPanel();
        sidebarFooter.setLayout(new BoxLayout(sidebarFooter, BoxLayout.Y_AXIS));
        sidebarFooter.setBackground(COLOR_SIDEBAR);
        sidebarFooter.add(crearSeparador());
        JButton btnCerrar = crearBotonSidebar("Cerrar Sesión", null);
        btnCerrar.addActionListener(e -> {
            int opcion = JOptionPane.showConfirmDialog(this,
                "¿Deseas cerrar la sesión actual?", "Cerrar Sesión",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (opcion == JOptionPane.YES_OPTION) {
                usuarioCtrl.cerrarSesion();
                dispose();
                new LoginFrame();
            }
        });
        sidebarFooter.add(btnCerrar);
        sidebarFooter.add(Box.createVerticalStrut(8));
        sidebar.add(sidebarFooter, BorderLayout.SOUTH);

        // Activar primer panel
        activarBoton(btnProductos);
        cardLayout.show(panelContenido, "productos");

        add(sidebar, BorderLayout.WEST);
        add(panelContenido, BorderLayout.CENTER);
    }

    private JButton crearBotonSidebar(String texto, String panelName) {
        JButton btn = new JButton(texto);
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        btn.setForeground(COLOR_TEXTO);
        btn.setBackground(COLOR_SIDEBAR);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setBorder(new EmptyBorder(9, 15, 9, 15));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setMaximumSize(new Dimension(205, 38));

        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                if (btn != btnActivo) btn.setBackground(COLOR_BTN_SIDEBAR);
            }
            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                if (btn != btnActivo) btn.setBackground(COLOR_SIDEBAR);
            }
        });

        if (panelName != null) {
            btn.addActionListener(e -> {
                activarBoton(btn);
                cardLayout.show(panelContenido, panelName);
                JPanel pnl = modulosMap.get(panelName);
                if (pnl instanceof Refrescable) {
                    setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
                    try {
                        ((Refrescable) pnl).refrescarDatos();
                    } finally {
                        setCursor(Cursor.getDefaultCursor());
                    }
                }
            });
        }

        return btn;
    }

    private void activarBoton(JButton btn) {
        if (btnActivo != null) {
            btnActivo.setBackground(COLOR_SIDEBAR);
            btnActivo.setForeground(COLOR_TEXTO);
        }
        btnActivo = btn;
        btnActivo.setBackground(COLOR_BTN_ACTIVE);
        btnActivo.setForeground(COLOR_PRIMARIO);
    }

    private JSeparator crearSeparador() {
        JSeparator sep = new JSeparator();
        sep.setForeground(COLOR_BORDE);
        sep.setBackground(COLOR_SIDEBAR);
        sep.setAlignmentX(Component.LEFT_ALIGNMENT);
        sep.setMaximumSize(new Dimension(205, 1));
        return sep;
    }

    private String obtenerNombreRol(int idRol) {
        switch (idRol) {
            case 1: return "Administrador / Gerente";
            case 2: return "Jefe de Producción";
            case 3: return "Encargado de Almacén";
            case 4: return "Asesor Comercial";
            case 5: return "Auditor / Consultor";
            default: return "Desconocido";
        }
    }
}
