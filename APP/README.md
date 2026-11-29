# SIGEIV-Volcano 
## Sistema de Gestion de Inventario y Ventas - Tienda Volcano Barriles
### Proyecto Integrador Cuarto Semestre (PI 411/412/413) — UNIAJC

### Descripcion
Aplicacion de escritorio orientada a objetos desarrollada en **Java** bajo el patron arquitectonico **Modelo-Vista-Controlador (MVC)**, interfaz grafica **Java Swing** y base de datos relacional en la nube **Supabase Cloud PostgreSQL** con **Connection Pooling** y caché en memoria para alto rendimiento, disenada para gestionar de manera sistematica el inventario, las compras a proveedores, los clientes y las ventas de la tienda *Volcano Barriles*.

### Autores
* **Kevin Garcia** (Desarrollo y Controladores MVC)
* **Carlos Esneider Espitia Paz**
* **Esteban Munoz Ordonez**
* **Leandro Caldon Fernandez**
* **Mauricio Alberto Ledesma**

### Tecnologias y Herramientas
| Componente | Tecnologia |
|---|---|
| Lenguaje | Java 17 LTS / 21 |
| Arquitectura | MVC (Modelo - Vista - Controlador) + DAO + Singleton + DTO + Connection Pool |
| Interfaz Grafica | Java Swing (Tema oscuro alto contraste con pestañas analíticas) |
| Base de Datos | **Supabase Cloud PostgreSQL** (`aws-0-us-east-1.pooler.supabase.com:5432`) |
| Gestor de Conexiones | `ConexionDB.java` con Connection Pooling, Proxy dinámico y validación keep-alive |
| Rendimiento | Caché en memoria para catálogos maestros (`CategoriaDAO`, `ProveedorDAO`, `RolDAO`) |
| Conector JDBC | `postgresql-42.7.13.jar` (PostgreSQL JDBC Driver oficial) |
| Seguridad | Hashing criptografico SHA-256 y bloqueo preventivo por intentos fallidos |
| Exportacion | Formato CSV con delimitador `;` y codificacion UTF-8 BOM compatible con Excel |

### Estructura de Paquetes
```
APP/
├── sql/
│   ├── supabase_schema.sql     # Script DDL PostgreSQL para Supabase con datos iniciales
│   └── sigeiv_volcano.sql      # Script DDL de referencia relacional
├── src/com/sigeiv/
│   ├── modelo/                 # POJOs y DTOs analíticos:
│   │   ├── Producto.java (con SKU, dimensiones, costo estándar)
│   │   ├── MovimientoInventario.java, DetalleMovimiento.java, Kardex.java, Auditoria.java
│   │   ├── ValorizacionInventarioDTO.java
│   │   ├── RotacionProductoDTO.java
│   │   └── BajaMermaDTO.java
│   ├── dao/                    # Capa DAO con PreparedStatement, Pooling y transacciones ACID:
│   │   ├── ConexionDB.java (Singleton con Connection Pool a Supabase PostgreSQL)
│   │   ├── CategoriaDAO.java (con caché en memoria)
│   │   ├── ProveedorDAO.java (con caché en memoria)
│   │   ├── RolDAO.java (con caché en memoria)
│   │   ├── ProductoDAO.java, UsuarioDAO.java
│   │   ├── MovimientoInventarioDAO.java, KardexDAO.java
│   │   ├── AuditoriaDAO.java y ReporteDAO.java
│   ├── controlador/            # Logica de negocio y Controladores MVC:
│   │   ├── UsuarioController.java (5 roles jerárquicos)
│   │   ├── ProductoController.java (SKU y control de stock)
│   │   ├── MovimientoInventarioController.java (Lotes, devoluciones, ajustes, bajas)
│   │   ├── KardexController.java (Trazabilidad y saldos)
│   │   ├── VentaController.java (Transaccional)
│   │   ├── CompraController.java (Transaccional)
│   │   ├── InventarioController.java (Semaforización y métricas en memoria)
│   │   └── ReporteController.java (5 módulos analíticos y exportación CSV)
│   ├── vista/                  # Paneles interactivos Swing desacoplados:
│   │   ├── LoginFrame.java (Bloqueo preventivo tras 3 intentos)
│   │   ├── MainFrame.java (Sidebar dinámico por rol)
│   │   ├── ProductoPanel.java (Ficha técnica completa SKU/dimensiones/costo y stock protegido)
│   │   ├── MovimientoInventarioPanel.java (5 pestañas: Producción, Devolución, Ajuste SP, Baja, Historial)
│   │   ├── AutorizacionesPanel.java (Bandeja de aprobación y rechazo)
│   │   ├── KardexPanel.java (Visor interactivo con saldos valorizados)
│   │   ├── InventarioPanel.java (Semaforización tricolor optimizada)
│   │   └── ReportePanel.java (5 pestañas analíticas con exportador CSV)
│   ├── util/                   # Utilidades de seguridad (HashUtil SHA-256)
│   └── test/                   # Suites de pruebas automatizadas:
│       ├── AppTestSuite.java (Suite maestra integral)
│       ├── TestVerificacionFase6.java (Reportes, auditoría y roles)
│       ├── TestVerificacionFase5.java (Kardex, trazabilidad)
│       └── TestVerificacionS4.java (Transaccionalidad)
├── lib/
│   └── postgresql-42.7.13.jar
├── config.properties           # Credenciales y pooler de conexión Supabase
├── SIGEIV-Volcano.jar          # Ejecutable empaquetado autónomo
├── package.bat                 # Script de compilación, testing y distribución jpackage
└── README.md
```

### Compilacion y Ejecucion

#### 1. Compilar todo el codigo fuente
```bash
javac --release 17 -encoding UTF-8 -d bin -cp "lib/postgresql-42.7.13.jar" src/com/sigeiv/modelo/*.java src/com/sigeiv/util/*.java src/com/sigeiv/dao/*.java src/com/sigeiv/controlador/*.java src/com/sigeiv/vista/*.java src/com/sigeiv/test/*.java
```

#### 2. Ejecutar las Suites de Pruebas Automatizadas
```bash
# Suite Maestra:
java -cp "bin;lib/postgresql-42.7.13.jar" com.sigeiv.test.AppTestSuite

# Suite Fases 6 y 7:
java -cp "bin;lib/postgresql-42.7.13.jar" com.sigeiv.test.TestVerificacionFase6
```

#### 3. Ejecutar la Aplicacion GUI
```bash
# Desde clases compiladas:
java -cp "bin;lib/postgresql-42.7.13.jar" com.sigeiv.vista.LoginFrame

# O directamente desde el JAR empaquetado:
java -jar SIGEIV-Volcano.jar
```

### Credenciales de Prueba por Rol Jerárquico Oficial
| ID | Rol Oficial | Usuario | Contraseña | Facultades Principales |
|:---:|---|---|---|---|
| **1** | **Administrador / Gerente** | `admin` | `admin123` | Control total, gestión de usuarios, aprobación de ajustes físicos y bajas |
| **2** | **Jefe de Producción y Calidad** | `mauricio` | `vendedor123` | Certificación y autorización de lotes de ensamble, dictamen técnico devoluciones |
| **3** | **Encargado de Almacén y Bodega** | `ana.garcia` | `vendedor123` | Radicación de lotes de producción, conteo físico, custodia y despacho |
| **4** | **Asesor Comercial / Ventas** | `pedro.lopez` | `vendedor123` | Facturación de ventas, emisión de remisiones de despacho y radicación de devoluciones |
| **5** | **Auditor / Consultor Externo** | `juan.r` | `consultor123` | Fiscalización de sólo lectura: Kardex completo, bitácora forense y reportes analíticos |

### Modulos del Sistema
1. **Autenticación Segura y Roles (RF-01, RF-02):** Acceso seguro con hash SHA-256, bloqueo preventivo tras 3 intentos fallidos y menú reactivo según privilegios.
2. **Gestión de Catálogo y Ficha Técnica (RF-04):** Ficha técnica con código SKU, dimensiones de asador, costo estándar de taller y protección contra manipulación manual de stock.
3. **Movimientos de Almacén y Documentos Soporte (RF-05 a RF-09):** Radicación formal de lotes de producción (`ENT_PROD`), remisiones de venta (`SAL_VENT`), actas de devolución con dictamen (`ENT_DEV`), actas de ajuste físico (`AJU_POS`/`AJU_NEG`) y actas de baja por merma técnica (`SAL_BAJA`).
4. **Bandeja Centralizada de Autorizaciones (OE3, RNF-05):** Flujo de aprobación digital con segregación estricta de funciones antes de afectar existencias.
5. **Kardex Multievento y Trazabilidad (RF-10):** Consulta cronológica e inmutable por referencia de producto con cálculo dinámico de saldos físicos y valorizados.
6. **Monitoreo de Stock y Semaforización Visual (RF-11):** Semáforo cromático tricolor (Verde: Óptimo, Amarillo: Preventivo, Rojo: Crítico/Agotado).
7. **Reportes Analíticos de Negocio y Auditoría (RF-12):** 5 pestañas analíticas (Ventas comerciales, Valorización de inventario por línea, Rotación de asadores, Historial de bajas técnicas y Bitácora inmutable de auditoría) con exportación a `.csv` compatible con Excel.
8. **Conectividad Cloud de Alto Rendimiento:** Operación nativa conectada a **Supabase Cloud PostgreSQL** con Connection Pooling, reutilización de sockets y caché en memoria.
