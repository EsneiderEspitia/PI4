package com.sigeiv.dao;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Gestor de Conexión a Base de Datos con Patrón Singleton y Soporte Híbrido:
 * 1. Supabase PostgreSQL (Motor de Producción en la Nube - Proyecto proyecto-integrador-volcano).
 * 2. SQLite Local (Motor de Contingencia / Respaldo Offline).
 * 
 * Permite conmutación automática o configurada a través de 'config.properties'.
 */
public class ConexionDB {

    private static ConexionDB instancia;
    private Connection conexion;
    private boolean esPostgres = false;
    private String motorActual = "SQLITE";
    private String descripcionConexion = "SQLite Local";

    // Parámetros por defecto para Supabase PostgreSQL
    private String urlPostgres = "jdbc:postgresql://aws-0-us-east-1.pooler.supabase.com:5432/postgres?sslmode=require";
    private String userPostgres = "volcano_app.qzomudsrcwbywqkgfvqq";
    private String passPostgres = "Volcano2026*";

    // Parámetro para SQLite
    private String urlSqlite = "jdbc:sqlite:sigeiv_volcano.db";
    private String tipoConfigurado = "POSTGRESQL";

    /**
     * Constructor privado Singleton.
     * Carga drivers JDBC y lee propiedades de configuración.
     */
    private ConexionDB() {
        cargarConfiguracion();
        cargarDrivers();
    }

    private void cargarDrivers() {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("Aviso: Driver PostgreSQL JDBC no encontrado en classpath.");
        }

        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            System.err.println("Aviso: Driver SQLite JDBC no encontrado en classpath.");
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
                if (props.containsKey("TIPO_BD")) tipoConfigurado = props.getProperty("TIPO_BD").trim().toUpperCase();
                if (props.containsKey("URL_POSTGRES")) urlPostgres = props.getProperty("URL_POSTGRES").trim();
                if (props.containsKey("USER_POSTGRES")) userPostgres = props.getProperty("USER_POSTGRES").trim();
                if (props.containsKey("PASS_POSTGRES")) passPostgres = props.getProperty("PASS_POSTGRES").trim();
                if (props.containsKey("URL_SQLITE")) urlSqlite = props.getProperty("URL_SQLITE").trim();
            } catch (Exception e) {
                System.err.println("Aviso: No se pudo leer config.properties (" + e.getMessage() + "). Usando valores por defecto.");
            }
        }
    }

    private String resolverRutaSqlite() {
        if (new File("sigeiv_volcano.db").exists()) {
            return "jdbc:sqlite:sigeiv_volcano.db";
        } else if (new File("APP/sigeiv_volcano.db").exists()) {
            return "jdbc:sqlite:APP/sigeiv_volcano.db";
        }
        return urlSqlite;
    }

    public static synchronized ConexionDB getInstancia() {
        if (instancia == null) {
            instancia = new ConexionDB();
            instancia.inicializarConexion();
        }
        return instancia;
    }

    /**
     * Establece la conexión inicial priorizando Supabase PostgreSQL si está configurado.
     */
    private void inicializarConexion() {
        try {
            if ("POSTGRESQL".equalsIgnoreCase(tipoConfigurado)) {
                conectarPostgres();
            } else {
                conectarSqlite();
            }
        } catch (Exception e) {
            System.err.println("Error en conexión inicial: " + e.getMessage());
            conectarSqlite();
        }
    }

    private boolean conectarPostgres() {
        try {
            DriverManager.setLoginTimeout(6);
            conexion = DriverManager.getConnection(urlPostgres, userPostgres, passPostgres);
            esPostgres = true;
            motorActual = "POSTGRESQL";
            descripcionConexion = "Supabase Cloud PostgreSQL (Host: aws-0-us-east-1.pooler.supabase.com)";
            System.out.println("[DB-CONNECT] Conexión establecida exitosamente con " + descripcionConexion);
            return true;
        } catch (Exception e) {
            System.err.println("[DB-CONNECT] No fue posible conectar a Supabase PostgreSQL: " + e.getMessage());
            System.out.println("[DB-CONNECT] Activando modo de contingencia: Conectando a SQLite local...");
            return conectarSqlite();
        }
    }

    private boolean conectarSqlite() {
        try {
            String ruta = resolverRutaSqlite();
            conexion = DriverManager.getConnection(ruta);
            esPostgres = false;
            motorActual = "SQLITE";
            descripcionConexion = "SQLite Local (" + ruta + ")";
            try (Statement stmt = conexion.createStatement()) {
                stmt.execute("PRAGMA foreign_keys = ON;");
            }
            System.out.println("[DB-CONNECT] Conectado exitosamente a " + descripcionConexion);
            verificarEstructuraSqlite();
            return true;
        } catch (Exception e) {
            System.err.println("[DB-CONNECT] Error critico al conectar a SQLite: " + e.getMessage());
            return false;
        }
    }

    private void verificarEstructuraSqlite() {
        try (Statement stmt = conexion.createStatement()) {
            ResultSet rs = stmt.executeQuery("SELECT name FROM sqlite_master WHERE type='table' AND name='usuario'");
            if (!rs.next()) {
                System.out.println("Inicializando base de datos SQLite por primera vez...");
                rs.close();

                File file = new File("sql/sqlite_schema.sql");
                if (!file.exists()) file = new File("APP/sql/sqlite_schema.sql");

                if (file.exists()) {
                    String script = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
                    String[] sentencias = script.split(";");
                    for (String sentencia : sentencias) {
                        if (!sentencia.trim().isEmpty()) {
                            stmt.execute(sentencia.trim());
                        }
                    }
                    System.out.println("Base de datos SQLite inicializada correctamente.");
                }
            } else {
                rs.close();
            }
        } catch (Exception ignored) {}
    }

    /**
     * Obtiene la conexión activa a la base de datos.
     * Si está cerrada o nula, reconecta automáticamente.
     */
    public synchronized Connection getConexion() throws SQLException {
        if (conexion == null || conexion.isClosed()) {
            if ("POSTGRESQL".equalsIgnoreCase(tipoConfigurado)) {
                if (!conectarPostgres()) {
                    conectarSqlite();
                }
            } else {
                conectarSqlite();
            }
        }
        return conexion;
    }

    public boolean esPostgres() {
        return esPostgres;
    }

    public String getMotorActual() {
        return motorActual;
    }

    public String getDescripcionConexion() {
        return descripcionConexion;
    }

    public synchronized void cerrarConexion() {
        try {
            if (conexion != null && !conexion.isClosed()) {
                conexion.close();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
