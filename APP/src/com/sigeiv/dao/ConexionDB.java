package com.sigeiv.dao;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Gestor Centralizado de Conexión y Pool de Alto Rendimiento para Supabase PostgreSQL.
 *
 * Arquitectura de Optimización:
 * 1. Connection Pool Inteligente: Mantiene un conjunto de conexiones físicas TCP/SSL persistentes hacia Supabase.
 * 2. Proxy Transparente: Cuando los DAOs ejecutan 'conn.close()' en bloques try-with-resources,
 *    el proxy intercepta la invocación, restaura el estado y devuelve la conexión física al pool
 *    sin cerrar el socket de red. Esto elimina por completo el handshake SSL (1.1s) en cada consulta.
 * 3. Auto-recuperación y Keep-Alive: Valida la salud de la conexión (isValid) antes de cederla.
 * 4. 100% PostgreSQL en Nube: Exclusivamente conectado al cluster Supabase.
 */
public class ConexionDB {

    private static ConexionDB instancia;

    // Parámetros por defecto para Supabase PostgreSQL (Proyecto: proyecto-integrador-volcano)
    private String urlPostgres = "jdbc:postgresql://aws-0-us-east-1.pooler.supabase.com:5432/postgres?sslmode=require&tcpKeepAlive=true&connectTimeout=10&socketTimeout=30";
    private String userPostgres = "volcano_app.qzomudsrcwbywqkgfvqq";
    private String passPostgres = "Volcano2026*";

    // Parámetros de Pool
    private int minConnections = 2;
    private int maxConnections = 6;
    private int timeoutSegundos = 10;

    // Estructuras del Pool
    private final BlockingQueue<Connection> poolDisponibles = new LinkedBlockingQueue<>();
    private final Set<Connection> todasLasConexiones = Collections.synchronizedSet(new HashSet<>());
    private final AtomicBoolean cerrado = new AtomicBoolean(false);

    private String motorActual = "POSTGRESQL";
    private String descripcionConexion = "Supabase Cloud PostgreSQL (Host: aws-0-us-east-1.pooler.supabase.com)";

    /**
     * Constructor privado Singleton.
     * Carga configuración, registra driver PostgreSQL e inicializa el pool precalentado.
     */
    private ConexionDB() {
        cargarConfiguracion();
        cargarDriver();
        inicializarPool();
        registrarShutdownHook();
    }

    private void cargarDriver() {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("[ERROR CRÍTICO] Driver PostgreSQL JDBC no encontrado en classpath.");
        }
    }

    private void cargarConfiguracion() {
        Properties props = new Properties();
        File f1 = new File("config.properties");
        File f2 = new File("APP/config.properties");
        File configFile = f1.exists() ? f1 : (f2.exists() ? f2 : null);

        if (configFile != null && configFile.exists()) {
            try (InputStream is = new FileInputStream(configFile)) {
                props.load(is);
                if (props.containsKey("URL_POSTGRES")) urlPostgres = props.getProperty("URL_POSTGRES").trim();
                if (props.containsKey("USER_POSTGRES")) userPostgres = props.getProperty("USER_POSTGRES").trim();
                if (props.containsKey("PASS_POSTGRES")) passPostgres = props.getProperty("PASS_POSTGRES").trim();
                if (props.containsKey("POOL_MIN_CONNECTIONS")) {
                    minConnections = Integer.parseInt(props.getProperty("POOL_MIN_CONNECTIONS").trim());
                }
                if (props.containsKey("POOL_MAX_CONNECTIONS")) {
                    maxConnections = Integer.parseInt(props.getProperty("POOL_MAX_CONNECTIONS").trim());
                }
                if (props.containsKey("TIMEOUT_CONEXION_SEG")) {
                    timeoutSegundos = Integer.parseInt(props.getProperty("TIMEOUT_CONEXION_SEG").trim());
                }
            } catch (Exception e) {
                System.err.println("Aviso: Error leyendo config.properties (" + e.getMessage() + "). Usando valores por defecto.");
            }
        }
    }

    /**
     * Precalienta el pool creando las conexiones mínimas en segundo plano
     * para que la primera pantalla del usuario responda de inmediato.
     */
    private void inicializarPool() {
        System.out.println("[DB-POOL] Inicializando pool de conexiones para Supabase (" + minConnections + " conexiones base)...");
        for (int i = 0; i < minConnections; i++) {
            try {
                Connection conn = crearConexionFisica();
                if (conn != null) {
                    todasLasConexiones.add(conn);
                    poolDisponibles.offer(conn);
                }
            } catch (Exception e) {
                System.err.println("[DB-POOL] Advertencia al precalentar conexión " + (i + 1) + ": " + e.getMessage());
            }
        }
        System.out.println("[DB-POOL] Pool listo. Conexiones activas: " + poolDisponibles.size());
    }

    /**
     * Establece una nueva conexión física directa con Supabase PostgreSQL.
     */
    private Connection crearConexionFisica() throws SQLException {
        DriverManager.setLoginTimeout(timeoutSegundos);
        Connection conn = DriverManager.getConnection(urlPostgres, userPostgres, passPostgres);
        conn.setAutoCommit(true);
        return conn;
    }

    /**
     * Obtiene la instancia única Singleton.
     */
    public static synchronized ConexionDB getInstancia() {
        if (instancia == null) {
            instancia = new ConexionDB();
        }
        return instancia;
    }

    /**
     * Entrega una conexión gestionada mediante un Proxy dinámico.
     * Al hacer 'conn.close()', la conexión física NO se destruye;
     * se limpia y se reincorpora al pool para reutilización inmediata (0ms de latencia de conexión).
     */
    public Connection getConexion() throws SQLException {
        if (cerrado.get()) {
            throw new SQLException("El gestor de conexiones a la base de datos ha sido cerrado.");
        }

        Connection fisica = obtenerConexionFisicaValida();
        return envolverEnProxy(fisica);
    }

    /**
     * Obtiene una conexión física viva del pool o crea una nueva si no hay disponibles
     * y el límite máximo lo permite.
     */
    private Connection obtenerConexionFisicaValida() throws SQLException {
        Connection conn = null;
        int intentos = 0;

        while (conn == null && intentos < 3) {
            intentos++;
            // 1. Intentar tomar una disponible sin bloquear
            conn = poolDisponibles.poll();

            // 2. Si no hay disponible, pero no hemos alcanzado el máximo, crear una nueva
            if (conn == null && todasLasConexiones.size() < maxConnections) {
                synchronized (todasLasConexiones) {
                    if (todasLasConexiones.size() < maxConnections) {
                        try {
                            conn = crearConexionFisica();
                            todasLasConexiones.add(conn);
                            return conn;
                        } catch (SQLException e) {
                            System.err.println("[DB-POOL] Error creando conexion fisica adicional: " + e.getMessage());
                        }
                    }
                }
            }

            // 3. Si alcanzamos el máximo, esperar hasta que alguna se libere
            if (conn == null) {
                try {
                    conn = poolDisponibles.poll(timeoutSegundos, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new SQLException("Espera interrumpida al solicitar conexion del pool.", e);
                }
            }

            // 4. Validar que la conexión esté realmente viva
            if (conn != null) {
                try {
                    if (conn.isClosed() || !conn.isValid(1)) {
                        descartarConexionFisica(conn);
                        conn = null;
                    }
                } catch (SQLException e) {
                    descartarConexionFisica(conn);
                    conn = null;
                }
            }

            // 5. Si después de validar quedó nula, forzar creación si hay cupo
            if (conn == null) {
                try {
                    conn = crearConexionFisica();
                    todasLasConexiones.add(conn);
                } catch (SQLException ex) {
                    // Reintentará en el ciclo
                }
            }
        }

        if (conn == null) {
            throw new SQLException("No se pudo obtener una conexion valida hacia Supabase PostgreSQL (Timeout de pool).");
        }

        return conn;
    }

    /**
     * Descarta una conexión física rota y la elimina del registro.
     */
    private void descartarConexionFisica(Connection conn) {
        if (conn != null) {
            todasLasConexiones.remove(conn);
            try {
                conn.close();
            } catch (Exception ignored) {}
        }
    }

    /**
     * Devuelve una conexión física sana al pool disponible.
     */
    private void devolverAlPool(Connection fisica) {
        if (cerrado.get() || fisica == null) {
            descartarConexionFisica(fisica);
            return;
        }

        try {
            if (fisica.isClosed()) {
                descartarConexionFisica(fisica);
                return;
            }

            // Limpieza de estado transaccional previo
            if (!fisica.getAutoCommit()) {
                fisica.rollback();
                fisica.setAutoCommit(true);
            }
            fisica.clearWarnings();

            poolDisponibles.offer(fisica);
        } catch (SQLException e) {
            descartarConexionFisica(fisica);
        }
    }

    /**
     * Envuelve la conexión física en un Proxy dinámico para interceptar 'close()'.
     */
    private Connection envolverEnProxy(Connection fisica) {
        InvocationHandler handler = new InvocationHandler() {
            private boolean proxyCerrado = false;

            @Override
            public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                String methodName = method.getName();

                if ("close".equals(methodName)) {
                    if (!proxyCerrado) {
                        proxyCerrado = true;
                        devolverAlPool(fisica);
                    }
                    return null;
                }

                if ("isClosed".equals(methodName)) {
                    return proxyCerrado || fisica.isClosed();
                }

                if (proxyCerrado) {
                    throw new SQLException("Esta conexion logica ya fue cerrada.");
                }

                if ("equals".equals(methodName)) {
                    return proxy == (args != null && args.length > 0 ? args[0] : null);
                }

                if ("hashCode".equals(methodName)) {
                    return System.identityHashCode(proxy);
                }

                if ("toString".equals(methodName)) {
                    return "PooledConnectionProxy[Supabase PostgreSQL, id=" + System.identityHashCode(fisica) + "]";
                }

                try {
                    return method.invoke(fisica, args);
                } catch (InvocationTargetException ite) {
                    throw ite.getCause() != null ? ite.getCause() : ite;
                }
            }
        };

        return (Connection) Proxy.newProxyInstance(
            Connection.class.getClassLoader(),
            new Class<?>[]{ Connection.class },
            handler
        );
    }

    private void registrarShutdownHook() {
        Runtime.getRuntime().addShutdownHook(new Thread(this::cerrarConexion, "Shutdown-DB-Pool"));
    }

    public synchronized void cerrarConexion() {
        if (cerrado.compareAndSet(false, true)) {
            System.out.println("[DB-POOL] Cerrando conexiones fisicas de Supabase...");
            for (Connection c : todasLasConexiones) {
                try {
                    if (c != null && !c.isClosed()) {
                        c.close();
                    }
                } catch (Exception ignored) {}
            }
            todasLasConexiones.clear();
            poolDisponibles.clear();
            System.out.println("[DB-POOL] Todas las conexiones cerradas correctamente.");
        }
    }

    public boolean esPostgres() {
        return true;
    }

    public String getMotorActual() {
        return motorActual;
    }

    public String getDescripcionConexion() {
        return descripcionConexion;
    }

    public int getConexionesDisponibles() {
        return poolDisponibles.size();
    }

    public int getTotalConexionesActivas() {
        return todasLasConexiones.size();
    }
}
