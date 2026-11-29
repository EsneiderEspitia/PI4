# PROYECTO INTEGRADOR — FASE II (SEMESTRE 4)
## SISTEMA DE GESTIÓN Y CONTROL DE INVENTARIOS DE PRODUCTO TERMINADO (ASADORES) PARA VOLCANO BARRILES (SIGEIV-VOLCANO FASE II)

---

### PORTADA INSTITUCIONAL Y DATOS DEL PROYECTO

* **Institución:** Institución Universitaria Antonio José Camacho (UNIAJC)  
* **Facultad:** Facultad de Ingenierías  
* **Programa Académico:** Tecnología en Sistemas de Información (PTSI)  
* **Asignaturas Integradoras (Semestre 4):**  
  * *Ingeniería de Software I* (Grupo 411)  
  * *Programación II* (Grupo 411)  
  * *Bases de Datos II* (Grupo 411)  
* **Periodo Académico:** 2026-2  
* **Equipo de Desarrollo:**  
  * Carlos Esneider Espitia Paz  
  * Angel Esteban Cuenú  
  * Kevin García Montoya  
  * Angela Perdomo Vélez  
* **Docente Asesor:** Javier Humberto Cortés  
* **Ubicación:** Santiago de Cali, Valle del Cauca, Colombia  
* **Fecha:** Noviembre de 2026  
* **Repositorio Oficial Git:** `https://github.com/CarlosEsneider/PI3`  

---

## 1. INTRODUCCIÓN Y CONTEXTO DEL NEGOCIO

### 1.1 Contexto Organizacional y Naturaleza Manufacturera
La microempresa **Volcano Barriles**, ubicada en Santiago de Cali, es una unidad productiva dedicada al **diseño, manufactura metalmecánica, ensamble, personalización y comercialización de asadores tipo barril en acero inoxidable** (láminas AISI 430 y AISI 304 de alta durabilidad) y accesorios parrilleros complementarios (parrillas abatibles, garfios descolgadores, termómetros análogos, fundas impermeables y carbón vegetal).

A diferencia de una simple empresa comercializadora de mercancías que compra productos terminados a distribuidores, **Volcano Barriles es una empresa MANUFACTURERA**. Sus dinámicas operativas y de información giran en torno a la sincronización bidireccional entre el **taller metalmecánico de fabricación** y la **bodega general de almacenamiento de producto terminado**:
1. **Flujo de Entrada:** Cada asador ingresa formalmente al inventario mediante **Lotes de Producción** respaldados por una *Orden de Entrega de Producción*, tras superar los procesos de corte, rolado, soldadura TIG, pulido, ensamble y control de calidad.
2. **Flujo de Salida:** Egresa a través de *Remisiones de Despacho por Venta*, *Devoluciones de Clientes* (con dictamen técnico de calidad) o *Actas de Baja por Merma Técnica* (daños irreparables durante flete o manufactura).

### 1.2 Transición de Fase I a Fase II
Durante el Semestre 3 (Fase I), el equipo desarrolló un prototipo enfocado en un esquema genérico de tienda comercial (CRUD básico de clientes, productos, ventas y compras). 

En el **Semestre 4 (Fase II)**, a partir de visitas de campo, entrevistas y levantamiento riguroso de información, se reestructuró el sistema para resolver la problemática medular de la empresa: **la ausencia de un Kardex automatizado e inmutable, la carencia de trazabilidad de lotes, la falta de un flujo jerárquico de autorizaciones y la inexistencia de alertas preventivas de stock**.

---

## 2. DIAGNÓSTICO OPERATIVO Y FORMULACIÓN DEL PROBLEMA

### 2.1 Problemáticas Operativas Identificadas
1. **Carencia de Trazabilidad Integral en Lotes y Despachos:** El catálogo activo supera las 65 referencias de producto terminado distribuidas en 5 líneas principales (Mini, Pequeño, Mediano, Grande, Jumbo y Accesorios). Los lotes ingresaban sin identificación formal de lote, fecha ni orden de producción (OP), imposibilitando rastrear hacia atrás garantías por fallas de soldadura o acabados.
2. **Ausencia de Flujo Jerárquico de Autorizaciones y Segregación de Funciones:** Cualquier colaborador podía retirar o ingresar asadores sin validación escrita ni aprobación del Administrador/Gerente, facilitando extracciones arbitrarias y diluyendo responsabilidades.
3. **Inexistencia de un Kardex Automatizado e Inmutable:** El control manual en libretas y hojas de cálculo no vinculadas provocaba mensualmente **discrepancias críticas de hasta el 18% entre el inventario físico en bodega y las existencias registradas**.
4. **Descontrol e Informalidad en los Ajustes Físicos:** Los descuadres se cuadraban empíricamente sin acta técnica de justificación de causa raíz (robos hormiga, errores de despacho o conteo) y sin autorización gerencial.
5. **Carencia de Registro Clasificado de Bajas:** No existía procedimiento formal para clasificar asadores golpeados, con defectos estéticos irreparables o dados de baja por flete.
6. **Inexistencia de Alertas Preventivas de Stock Mínimo:** La producción operaba de forma reactiva, generando sobreinventario en referencias de baja rotación (Jumbo) y quiebres de inventario (*stockouts*) en modelos de alta demanda (Medianos).
7. **Demoras en Consultas y Consolidación de Reportes:** Consultar existencias tomaba entre **8 y 12 minutos** por cliente (traslado físico a bodega), ocasionando pérdida de ventas. La consolidación contable de inventario requería hasta 3 días hábiles.

### 2.2 Formulación de la Pregunta de Investigación
> *¿De qué manera el desarrollo de un sistema de información especializado en la gestión y control del inventario de producto terminado, fundamentado en un Kardex multievento con documentos soporte, flujo jerárquico de autorizaciones, trazabilidad de lotes y alertas preventivas de stock, optimizará la exactitud de existencias y la eficiencia operativa en la empresa manufacturera Volcano Barriles?*

---

## 3. OBJETIVOS Y MATRIZ DE ALINEACIÓN TRANSVERSAL

### 3.1 Objetivo General
Desarrollar un sistema de información para la gestión y control integral del inventario de producto terminado (asadores y accesorios) en la microempresa manufacturera Volcano Barriles, que garantice la trazabilidad de existencias en tiempo real mediante el registro riguroso de movimientos de almacén (entradas por lotes de producción, salidas por ventas, devoluciones de clientes, ajustes físicos y bajas autorizadas), respaldado por un esquema formal de validación y autorización según la jerarquía organizacional, optimizando la exactitud del Kardex y la toma de decisiones comerciales y operativas.

### 3.2 Objetivos Específicos (SMART)
* **OE1 (Módulo de Catálogo y Clasificación Técnica):** Administrar códigos SKU alfanuméricos únicos, especificaciones técnicas de ensamble, dimensiones, precios de venta, costos estándar de fabricación y umbrales de stock mínimo de seguridad.
* **OE2 (Módulo de Kardex Multievento y Trazabilidad Documental):** Registrar, clasificar y asentar en un Kardex inmutable los movimientos de almacén a partir de documentos soporte formales numerados consecutivamente (lotes validados por Producción, despachos de venta y devoluciones con dictamen técnico).
* **OE3 (Módulo de Gestión de Autorizaciones Jerárquicas, Ajustes Físicos y Bajas):** Construir el subsistema de conciliación y control interno que permita a los roles facultados autorizar digitalmente las transacciones que alteran saldos (actas de ajuste por conteo físico y actas de baja por merma técnica).
* **OE4 (Módulo de Alertas Preventivas de Stock y Reportes Analíticos Gerenciales):** Diseñar el componente analítico que emita alertas visuales automáticas de stock crítico y preventivo por semaforización, calcule la rotación de asadores y valorice económicamente el inventario disponible.

### 3.3 Matriz de Alineación Transversal del Proyecto

#### Tabla 1
*Matriz de Concordancia Transversal: Problema Identificado, Necesidad, Objetivo, Solución y Requerimientos*

| Situación Problemática | Necesidad Operativa Concreta | Objetivo Específico | Solución Esperada en el Sistema | Requerimientos Asociados |
|---|---|---|---|---|
| **Dispersión en el catálogo activo:** >65 referencias sin SKU homogéneo, dimensiones ni umbrales de seguridad. | Estandarizar catálogo con identificación única, ficha técnica y stock mínimo. | **OE1** (Catálogo Técnico) | Módulo de catálogo con SKU único, especificaciones técnicas, dimensiones, costo estándar y umbral de seguridad. | `RF-02`, `RF-03`, `RF-04`, `RNF-01` |
| **Registro empírico sin Kardex ni documentos soporte:** 18% de descuadre mensual y nula trazabilidad. | Disponer de un registro cronológico, secuencial e inalterable que calcule saldos a partir de documentos soporte. | **OE2** (Kardex Multievento) | Subsistema de Kardex automatizado con entradas por lote (OP), salidas por venta y devoluciones con dictamen técnico. | `RF-05`, `RF-06`, `RF-07`, `RF-10`, `RNF-02`, `RNF-04` |
| **Ausencia de autorizaciones y descontrol en ajustes/bajas:** Movimientos arbitrarios y ajustes sin justificación. | Establecer barreras de control interno y segregación de funciones donde toda alteración requiera firma digital del rol competente. | **OE3** (Autorizaciones y Bajas) | Bandeja centralizada de autorizaciones pendientes, actas de ajuste con causa raíz y registro tipificado de bajas de mercancía. | `RF-01`, `RF-08`, `RF-09`, `RNF-03`, `RNF-05` |
| **Carencia de alertas preventivas y reportes lentos:** Demoras de 8-12 min por consulta, compras reactivas y demora de 3 días en reportes. | Contar con alertas tempranas de desabastecimiento y reportes analíticos instantáneos de rotación y valorización. | **OE4** (Alertas y Reportes) | Tablero analítico con semaforización de alertas (verde, amarillo, rojo), reportes de rotación y valorización económica del stock. | `RF-11`, `RF-12`, `RNF-06`, `RNF-07` |

*Nota.* Elaboración propia bajo los lineamientos metodológicos de Ingeniería de Software I y Bases de Datos II (UNIAJC).

---

## 4. ESPECIFICACIÓN FORMAL DE REQUERIMIENTOS

### 4.1 Requerimientos Funcionales (RF-01 a RF-12)
* **`RF-01` Autenticación y Control de Sesión de Usuarios:** Acceso mediante credenciales con hash SHA-256, carga dinámica de permisos según los 5 roles jerárquicos y bloqueo preventivo tras 3 intentos fallidos consecutivos.
* **`RF-02` Gestión de Cuentas de Usuario, Roles y Niveles de Aprobación (CRUD):** Administración de colaboradores con asignación de rol, correo institucional, facultad de autorización (`puede_autorizar`) y borrado lógico (`activo = false`).
* **`RF-03` Gestión de Categorías y Líneas de Asadores:** Clasificación en líneas comerciales de fabricación: Barril Mini, Pequeño, Mediano, Grande, Jumbo, Accesorios Parrilleros y Carbón.
* **`RF-04` Gestión del Catálogo de Productos Terminados (Asadores):** Ficha técnica con SKU alfanumérico único, nombre, dimensiones/calibre, costo estándar de fabricación en taller, precio comercial, stock mínimo y borrado lógico. El stock físico inicial es cero y **solo se altera mediante documentos soporte autorizados**.
* **`RF-05` Registro y Autorización de Entradas por Lotes de Producción:** Generación de la *Orden de Entrega de Producción* por Almacén (N.° lote, OP origen, cantidades) en estado `PENDIENTE`. Certificación de acabados y autorización digital por el Jefe de Producción/Calidad para impactar stock y Kardex.
* **`RF-06` Registro y Autorización de Salidas por Ventas y Despachos:** Emisión de la *Remisión de Despacho de Venta* avalada por el Asesor Comercial y confirmada por Almacén, descontando existencias y asentando en Kardex en tiempo real.
* **`RF-07` Registro, Dictamen Técnico y Autorización de Devoluciones de Clientes:** Radicación de devolución asociada a factura original, emisión obligatoria de *Dictamen Técnico de Calidad* (Apto para reingreso, Requiere reproceso en taller o Daño no imputable) y actualización del Kardex según procedencia.
* **`RF-08` Control y Autorización de Ajustes por Inventario Físico (Faltantes y Sobrantes):** Registro de conteo físico comparativo, cálculo automático de discrepancia (sobrante = entrada, faltante = salida) con justificación obligatoria de causa raíz y **autorización indelegable de Gerencia General**.
* **`RF-09` Registro y Autorización de Salidas por Bajas y Mermas:** Retiro definitivo de asadores con averías irreparables mediante *Acta de Baja de Mercancía*, solicitada por Producción/Almacén y **aprobada exclusivamente por Gerencia General**.
* **`RF-10` Consulta del Kardex y Trazabilidad Documental:** Hoja de vida inmutable de cada referencia con historial cronológico de entradas, salidas, saldos resultantes, documentos soporte asociados y firmas de usuarios creadores y autorizadores.
* **`RF-11` Monitoreo de Stock en Tiempo Real y Alertas de Reabastecimiento:** Tablero con semaforización visual de stock: Verde (Óptimo), Amarillo (Preventivo: $\le 1.5 \times \text{stock\_minimo}$) y Rojo (Crítico o Agotado: $\le \text{stock\_minimo}$).
* **`RF-12` Generación de Reportes Analíticos de Inventario, Rotación y Auditoría:** Generación instantánea de informes consolidados de valorización económica (por costo estándar y valor de venta), rotación de modelos, histórico de mermas y bitácora de auditoría forense con exportación a PDF/Excel.

### 4.2 Requerimientos No Funcionales (RNF-01 a RNF-08)
* **`RNF-01` (Arquitectura):** Implementación bajo el patrón Modelo-Vista-Controlador (MVC) desacoplando presentación, persistencia y reglas de negocio.
* **`RNF-02` (Rendimiento):** Tiempo de respuesta en consultas de inventario, filtrado de Kardex y autorizaciones inferior a 1.5 segundos.
* **`RNF-03` (Seguridad):** Cifrado criptográfico unidireccional SHA-256 para contraseñas; prohibido texto plano.
* **`RNF-04` (Integridad y Prevención de Inyección SQL):** Uso del 100% de consultas preparadas (`PreparedStatement`) y llamadas a Stored Procedures (`CallableStatement`).
* **`RNF-05` (Usabilidad):** Interfaz gráfica ergonómica en Java Swing con bandeja centralizada de autorizaciones y semaforización visual.
* **`RNF-06` (Concurrencia):** Control transaccional ACID en motor de base de datos relacional con nivel de aislamiento *Read Committed*.
* **`RNF-07` (Manejo de Excepciones):** Captura rigurosa (`try-catch` con `SQLException`) con cuadros de diálogo comprensibles para el usuario (`JOptionPane`).
* **`RNF-08` (Portabilidad):** Compatibilidad con Java SE 17 LTS o superior sobre sistemas operativos Microsoft Windows 10/11 x64.

---

## 5. ESTRUCTURA DE ROLES Y MATRIZ DE AUTORIZACIONES

Para garantizar el control interno en una manufacturera, cada rol cuenta con responsabilidades estrictamente delimitadas:

```mermaid
graph TD
    A["Administrador / Gerente General (Nivel Directivo)"] --> B["Jefe de Producción y Calidad (Nivel Táctico)"]
    A --> C["Encargado de Almacén y Bodega (Nivel Operativo)"]
    A --> D["Asesor Comercial y Ventas (Nivel Comercial)"]
    A -.-> E["Auditor / Consultor Externo (Fiscalización)"]

    B -- "Autoriza Lotes de Fabricación" --> C
    D -- "Autoriza Remisiones de Venta" --> C
    B -- "Emite Dictamen Técnico Devolución" --> C
    A -- "Autoriza Ajustes Físicos y Bajas" --> C
```

#### Tabla 2
*Matriz de Control de Acceso y Nivel de Autorización por Documento Soporte*

| Módulo / Documento Soporte | Administrador / Gerente | Jefe de Producción y Calidad | Encargado de Almacén | Asesor Comercial | Auditor / Consultor |
|---|:---:|:---:|:---:|:---:|:---:|
| **Autenticación y Sesión** | Total | Total | Total | Total | Total |
| **Gestión Usuarios y Roles** | Total (CRUD) | Sin Acceso | Sin Acceso | Sin Acceso | Sin Acceso |
| **Catálogo de Asadores** | Total (CRUD) | Crear / Editar Ficha | Consulta Técnica | Solo Precios | Solo Consulta |
| **Entrada Lote Producción** | Supervisión | **Autoriza Lote (Certifica)** | **Registra Recepción** | Sin Acceso | Solo Consulta |
| **Salida Venta / Despacho** | Supervisión | Sin Acceso | **Despacho Físico** | **Autoriza Venta** | Solo Consulta |
| **Devoluciones de Clientes** | Supervisión | **Dictamen y Aval Técnico** | Reingreso Físico | **Radica Solicitud** | Solo Consulta |
| **Ajuste Inventario Físico** | **Autoriza Ajuste** | Sin Acceso | **Registra Conteo** | Sin Acceso | Solo Consulta |
| **Baja de Mercancía / Merma** | **Aprueba Baja** | **Solicita Baja Técnica** | Custodia Merma | Sin Acceso | Solo Consulta |
| **Kardex y Trazabilidad** | Total | Kardex de Taller | Movimientos Propios | Stock Disponible | Total Auditoría |
| **Reportes Analíticos** | Total y Exportar | Reporte Producción | Reporte Existencias | Sin Acceso | Total y Exportar |
| **Bitácora de Auditoría** | Total (Inalterable) | Sin Acceso | Sin Acceso | Sin Acceso | Total (Inalterable) |

---

## 6. MODELADO DE DATOS (MER EN 3FN) Y OBJETOS AVANZADOS

El sistema se normalizó en **Tercera Forma Normal (3FN)** articulando 9 tablas relacionales:

```mermaid
erDiagram
    ROL ||--o{ USUARIO : asignado_a
    USUARIO ||--o{ MOVIMIENTO_INVENTARIO : registra
    USUARIO ||--o{ MOVIMIENTO_INVENTARIO : autoriza
    USUARIO ||--o{ AUDITORIA : ejecuta
    CATEGORIA ||--o{ PRODUCTO : clasifica
    TIPO_MOVIMIENTO ||--o{ MOVIMIENTO_INVENTARIO : clasifica
    MOVIMIENTO_INVENTARIO ||--|{ DETALLE_MOVIMIENTO : contiene
    PRODUCTO ||--|{ DETALLE_MOVIMIENTO : incluido_en
    PRODUCTO ||--|{ KARDEX : registra_saldo

    ROL {
        int id_rol PK
        string nombre_rol
        string descripcion
    }
    USUARIO {
        int id_usuario PK
        string nombre_completo
        string username UK
        string password_hash
        string email
        int id_rol FK
        boolean puede_autorizar
        boolean activo
    }
    CATEGORIA {
        int id_categoria PK
        string nombre_categoria UK
        string descripcion
    }
    PRODUCTO {
        int id_producto PK
        string codigo_sku UK
        string nombre_producto
        string dimensiones
        decimal costo_estandar
        decimal precio_venta
        int stock_actual
        int stock_minimo
        int id_categoria FK
        boolean activo
    }
    TIPO_MOVIMIENTO {
        int id_tipo_movimiento PK
        string codigo_movimiento UK
        string descripcion
        string naturaleza_afectacion
        string rol_autorizador_requerido
    }
    MOVIMIENTO_INVENTARIO {
        int id_movimiento PK
        string numero_documento_soporte UK
        datetime fecha_hora
        int id_tipo_movimiento FK
        int id_usuario_creador FK
        int id_usuario_autorizador FK
        string estado_autorizacion
        datetime fecha_autorizacion
        string observaciones
    }
    DETALLE_MOVIMIENTO {
        int id_detalle_movimiento PK
        int id_movimiento FK
        int id_producto FK
        int cantidad
        decimal costo_unitario
        int saldo_resultante
    }
    KARDEX {
        int id_kardex PK
        int id_producto FK
        datetime fecha_hora
        int id_movimiento FK
        string tipo_evento
        string numero_soporte
        int cantidad_entrada
        int cantidad_salida
        int saldo_stock
        decimal costo_unitario
        decimal costo_total_saldo
    }
    AUDITORIA {
        int id_auditoria PK
        datetime fecha_hora
        int id_usuario FK
        string accion
        string tabla_afectada
        int id_registro_afectado
        string detalle
    }
```

### 6.1 Objetos Avanzados de Base de Datos
* **Procedimiento Almacenado `sp_autorizar_movimiento_inventario`:** Valida el rol facultado, comprueba suficiencia de stock en salidas, actualiza `stock_actual` en `PRODUCTO`, genera la fila cronológica en `KARDEX` y sella la `AUDITORIA` dentro de una transacción `COMMIT/ROLLBACK`.
* **Procedimiento Almacenado `sp_solicitar_ajuste_inventario`:** Procesa conteos de bodega, determina discrepancias y crea el documento en estado `'PENDIENTE'`.
* **Trigger `trg_auditoria_autorizaciones`:** Dispara automáticamente la bitácora ante transacciones de aprobación o rechazo de documentos soporte.
* **Vistas Analíticas:** `vw_kardex_general` (historial consolidado con nombres de usuarios y soportes), `vw_alertas_stock_critico` (semaforización de existencias) y `vw_valorizacion_inventario` (valor económico del stock por línea).

---

## 7. DIAGNÓSTICO DEL ESTADO ACTUAL DE LA APLICACIÓN

### 7.1 Lo que ya está construido y probado en código (Backend Java):
* **Entidades POO completas:** `MovimientoInventario`, `DetalleMovimiento`, `Kardex`, `Auditoria`, `TipoMovimiento`, `EstadoAutorizacion`.
* **Reglas de Negocio en Java:** Métodos `autorizar(Usuario u)` y `rechazar(Usuario u, String motivo)` con validación de saldo suficiente en salidas, verificación de roles y sellado de fecha.
* **Persistencia Transaccional (DAO):** `MovimientoInventarioDAO.java` con transacciones ACID (`setAutoCommit(false)`, `commit()`, `rollback()`) sobre Supabase PostgreSQL.
* **Controladores MVC:** `MovimientoInventarioController.java` y `ProductoController.java`.
* **Suite de Pruebas Unitarias:** `TestVerificacionS4.java` (pruebas de integración superadas con 0 fallos).

### 7.2 Cierre Integral de la Brecha GUI y Culminación del Sistema:
La brecha existente entre el backend transaccional y la interfaz gráfica Swing ha sido **cerrada al 100%** mediante la ejecución rigurosa de las Fases 1 a 7:
1. **Flujos Documentales en GUI:** Se implementó `MovimientoInventarioPanel.java` con las 4 pestañas de radicación: Lotes de Producción (`ENT_PROD`), Devoluciones con Dictamen Técnico (`ENT_DEV`), Ajustes Físicos por Conteo (`AJU_POS`/`AJU_NEG`) y Bajas Técnicas por Merma (`SAL_BAJA`).
2. **Bandeja Centralizada de Autorizaciones:** `AutorizacionesPanel.java` permite a los roles autorizadores (`puede_autorizar = true`) aprobar o rechazar documentos pendientes con auditoría sellada.
3. **Visor Interactivo de Kardex:** `KardexPanel.java` proporciona la hoja de vida inmutable de cada referencia con historial cronológico, saldos valorizados y soportes.
4. **Ficha Técnica en Catálogo:** `ProductoPanel.java` incluye código SKU único, dimensiones, costo estándar y bloqueo del stock manual (`txtStockActual.setEditable(false)`).
5. **Seguridad y Control de Acceso:** `LoginFrame.java` con bloqueo tras 3 intentos fallidos y `MainFrame.java` con sidebar dinámico según la Matriz de Autorizaciones para los 5 roles.
6. **Módulo Analítico Avanzado:** `ReportePanel.java` integra 5 submódulos analíticos (Ventas, Valorización de inventario por línea, Rotación de modelos, Historial de bajas RF-09 y Bitácora de auditoría forense RF-12) con exportación a CSV delimitado por `;` con BOM UTF-8.
7. **Conectividad Cloud Supabase PostgreSQL con Connection Pooling:** Conexión nativa con pool inteligente de conexiones precalentadas y caché en memoria para catálogos maestros.

---

## 8. CUMPLIMIENTO Y VERIFICACIÓN DE FASES DE DESARROLLO (FASES 1 A 7)

El proyecto integrador ha culminado exitosamente el 100% de los requerimientos funcionales y no funcionales establecidos para el Semestre 4 (Nivel Relacional 5.0 UNIAJC):

### Conectividad Cloud de Alto Rendimiento: Supabase PostgreSQL + Connection Pooling
* **Base de Datos Oficial en la Nube:** Proyecto `proyecto-integrador-volcano` (ID: `qzomudsrcwbywqkgfvqq`) alojado en Supabase Cloud (AWS US-East-1).
  * **Pooler Endpoint:** `aws-0-us-east-1.pooler.supabase.com:5432` (compatible IPv4 / IPv6).
  * **Usuario de Aplicación:** `volcano_app.qzomudsrcwbywqkgfvqq` con permisos concedidos sobre el esquema `public`.
  * **Driver JDBC:** `postgresql-42.7.13.jar` integrado en `APP/lib/` y empaquetado en el JAR ejecutable.
  * **Archivo de Configuración:** `config.properties` gestiona las credenciales y URL de conexión en caliente sin recompilar.
* **Mecanismo de Alto Rendimiento:**
  * Clase `ConexionDB.java` implementa un pool de conexiones con proxy transparente que intercepta `close()` para devolver la conexión física al pool sin cerrar el socket TLS.
  * Caché en memoria en `CategoriaDAO`, `ProveedorDAO` y `RolDAO` para reducir a 0ms las consultas repetitivas de combos y catálogos.

### Fase 1: Alineación de Entidades POO y Formulario de Productos (RF-04) — [COMPLETADA]
* **Entidad `Producto.java`:** Atributos `codigoSku`, `dimensiones`, `costoEstandar`, `activo` con constructores, getters y setters.
* **Persistencia `ProductoDAO.java`:** Soporte completo de SKU, dimensiones y costo estándar en sentencias preparadas; implementación de borrado lógico (`UPDATE producto SET activo = false WHERE id_producto = ?`).
* **Interfaz `ProductoPanel.java`:** Campos de texto especializados y bloqueo de edición manual de stock (`txtStockActual.setEditable(false)`), forzando el ingreso o egreso exclusivamente a través de movimientos transaccionales y Kardex.

### Fase 2: Actualización de Seguridad, Roles y Navegación (RF-01, RF-02) — [COMPLETADA]
* **Modelo de 5 Roles Jerárquicos Oficiales:**
  1. `1 - Administrador / Gerente General` (`admin` / `admin123`)
  2. `2 - Jefe de Producción y Calidad` (`mauricio` / `vendedor123`)
  3. `3 - Encargado de Almacén y Bodega` (`ana.garcia` / `vendedor123`)
  4. `4 - Asesor Comercial / Ventas` (`pedro.lopez` / `vendedor123`)
  5. `5 - Auditor / Consultor Externo` (`juan.r` / `consultor123`)
* **Seguridad en `LoginFrame.java`:** Cifrado criptográfico SHA-256 unidireccional y contador de intentos fallidos con bloqueo preventivo temporal tras 3 fallos consecutivos.
* **Navegación Dinámica en `MainFrame.java`:** Sidebar reactivo que habilita o deshabilita módulos según los privilegios del rol autenticado, cumpliendo estrictamente la Matriz de Control de Acceso (Tabla 2).

### Fase 3: Bandeja Centralizada de Autorizaciones Pendientes (OE3, RNF-05) — [COMPLETADA]
* **Vista `AutorizacionesPanel.java`:** Visualización de documentos en estado `PENDIENTE` generados por cualquier área.
* **Control Jerárquico:** Verificación estricta de facultad (`puede_autorizar = true`) y compatibilidad de rol para la aprobación de lotes (Producción), despachos (Comercial), ajustes y bajas (Gerencia General).
* **Acciones Atómicas:** Botones `[Autorizar Documento]` y `[Rechazar Documento]` con solicitud obligatoria de justificación técnica y registro inmutable en auditoría.

### Fase 4: Registro de Movimientos de Inventario y Documentos Soporte (RF-05 a RF-09) — [COMPLETADA]
* **Vista `MovimientoInventarioPanel.java`:** 4 pestañas operativas:
  * *Pestaña 1 (Lote Producción - RF-05):* Entrada de producto ensamblado con N.° de Orden de Producción.
  * *Pestaña 2 (Devolución Cliente - RF-07):* Dictamen técnico obligatorio (Apto para reingreso / Requiere reproceso / Daño no imputable).
  * *Pestaña 3 (Ajuste Físico por Conteo - RF-08):* Comparación automática de conteo físico, determinación de sobrante/faltante y justificación de causa raíz.
  * *Pestaña 4 (Baja por Merma Técnica - RF-09):* Retiro definitivo de unidades averiadas con causa técnica.
* **Venta Transaccional `VentaPanel.java` (RF-06):** Emisión de remisiones de despacho conectadas al subsistema de inventario y Kardex.

### Fase 5: Visor Interactivo de Kardex y Semaforización Visual (RF-10, RF-11) — [COMPLETADA]
* **Visor `KardexPanel.java`:** Búsqueda interactiva por producto/SKU con grilla completa de movimientos: fecha, evento, soporte, creador, autorizador, entrada (+), salida (-), saldo físico y saldo valorizado.
* **Semaforización en `InventarioPanel.java`:** Renderer cromático en tabla:
  * **Verde (Óptimo):** $\text{Stock} > 1.5 \times \text{Stock Mínimo}$.
  * **Amarillo (Preventivo):** $\text{Stock Mínimo} < \text{Stock} \le 1.5 \times \text{Stock Mínimo}$.
  * **Rojo (Crítico / Agotado):** $\text{Stock} \le \text{Stock Mínimo}$.

### Fase 6: Reportes Analíticos de Inventario y Auditoría Forense (RF-12) — [COMPLETADA]
* **Objetos DTO Creados:**
  * `ValorizacionInventarioDTO.java`: Agrupa por línea de asadores cantidad en bodega, costo estándar total de fabricación, valor comercial y margen bruto potencial.
  * `RotacionProductoDTO.java`: SKU, descripción, stock actual, stock mínimo, salidas acumuladas, entradas acumuladas y clasificación técnica (`ALTA ROTACIÓN`, `ROTACIÓN MEDIA`, `INMOVILIZADO`).
  * `BajaMermaDTO.java`: N.° de documento soporte, fecha/hora, referencia de asador, unidades de baja, costo unitario, pérdida económica valorizada, motivo técnico y usuarios creador/autorizador.
* **Capa DAO Especializada:**
  * `ReporteDAO.java`: Consultas analíticas optimizadas para Supabase PostgreSQL con agregaciones `SUM`, `CASE` y agrupamientos por categoría.
  * `AuditoriaDAO.java`: Registro e inspección cronológica de bitácora forense (`id_auditoria`, `fecha_hora`, `usuario`, `accion`, `tabla_afectada`, `detalle`).
* **Controlador `ReporteController.java`:**
  * Métodos de negocio: `obtenerValorizacionInventario()`, `obtenerRotacionProductos()`, `obtenerHistorialBajasMermas()`, `obtenerBitacoraAuditoria()`.
  * Método utilitario de exportación: `exportarTablaACSV(JTable tabla, File archivoDestino)` con delimitador por punto y coma (`;`), entrecomillado seguro y cabecera **UTF-8 BOM (`\uFEFF`)** para apertura nativa e inmediata en Microsoft Excel.
* **Interfaz Gráfica `ReportePanel.java` Refactorizada:**
  * Arquitectura basada en `JTabbedPane` con 5 pestañas analíticas:
    1. *Ventas Comerciales:* KPIs de facturación, ticket promedio, top productos y filtros temporales.
    2. *Valorización de Inventario:* Resumen por línea de producción con totalizadores en tiempo real de unidades, inversión en taller y valor comercial.
    3. *Rotación de Asadores:* Indicadores de salidas vs. stock con etiquetas visuales de velocidad de rotación.
    4. *Historial de Bajas y Mermas (RF-09):* Trazabilidad de pérdidas financieras por descarte técnico.
    5. *Bitácora de Auditoría Forense (RF-12):* Registro histórico inmutable de operaciones sensibles con indicación del motor activo.
  * Botón interactivo global **[Exportar Tabla Activa a CSV / Excel]** que genera el archivo del reporte actualmente seleccionado.

### Fase 7: Validación Transaccional, Pruebas Automatizadas y Empaquetado — [COMPLETADA]
* **Batería de Pruebas Automatizadas (100% Exitosas):**
  1. `TestVerificacionFase6.java`: **24/24 pruebas aprobadas (100%)**
     * Conectividad y validación de motor Supabase PostgreSQL con Connection Pooling.
     * Reporte de Valorización Económica (10 categorías, valor positivo y márgenes coherentes).
     * Reporte de Rotación de Asadores (clasificación técnica Alta/Media/Inmovilizado).
     * Historial de Bajas y Mermas (cálculo de pérdida y causal).
     * Bitácora de Auditoría Forense (inserción, consulta y persistencia).
     * Exportación CSV con BOM UTF-8 y delimitador Excel (`;`).
     * Validación de login y permisos para los 5 roles jerárquicos.
  2. `AppTestSuite.java`: **30/30 pruebas aprobadas (100%)** (Suite maestra integral que abarca criptografía SHA-256, controladores MVC, transacciones ACID y semaforización).
  3. `TestVerificacionFase5.java`: **8/8 pruebas aprobadas (100%)** (Kardex, trazabilidad, semaforización y esquema de base de datos).
  4. `TestVerificacionS4.java`: **6/6 pruebas aprobadas (100%)** (Transacciones de inventario, suficiencia de stock y autorización de lotes).
  * **Balance Total:** **68/68 pruebas unitarias y de integración superadas con 0 fallos**.
* **Empaquetado y Distribución (`package.bat`):**
  * Script actualizado para incluir `postgresql-42.7.13.jar` en la compilación y en el classpath del manifiesto (`MANIFEST.MF`).
  * Generación exitosa de los 3 artefactos distribuibles:
    1. `APP/SIGEIV-Volcano.jar` (JAR ejecutable multiplataforma con dependencias referenciadas).
    2. `APP/dist_standalone/SIGEIV-Volcano/SIGEIV-Volcano.exe` (Aplicación nativa Windows con runtime integrado vía `jpackage`).
    3. `APP/SIGEIV-Volcano-Unico.exe` (Ejecutable portable autocontenido de un solo archivo).

---

## 9. REFERENCIAS BIBLIOGRÁFICAS (NORMAS APA 7.ª EDICIÓN)

* Ballou, R. H. (2004). *Logística: Administración de la cadena de suministro* (5.ª ed.). Pearson Educación.
* Chase, R. B., Jacobs, F. R., & Aquilano, N. J. (2018). *Administración de operaciones: Producción y cadena de suministros* (15.ª ed.). McGraw-Hill Interamericana.
* Date, C. J. (2004). *Introducción a los sistemas de bases de datos* (8.ª ed.). Pearson Educación.
* Deitel, P., & Deitel, H. (2017). *Java: Cómo programar* (10.ª ed.). Pearson Educación.
* Elmasri, R., & Navathe, S. B. (2016). *Fundamentals of database systems* (7.ª ed.). Pearson.
* Fowler, M. (2003). *Patterns of enterprise application architecture*. Addison-Wesley Professional.
* Kendall, K. E., & Kendall, J. E. (2011). *Análisis y diseño de sistemas* (8.ª ed.). Pearson Educación.
* Oracle Corporation. (2024). *MySQL 8.0 Reference Manual: Stored programs, triggers and views*. Oracle Documentation. https://dev.mysql.com/doc/
* Pressman, R. S. (2010). *Ingeniería del software: Un enfoque práctico* (7.ª ed.). McGraw-Hill Interamericana.
* Silberschatz, A., Korth, H. F., & Sudarshan, S. (2014). *Fundamentos de bases de datos* (6.ª ed.). McGraw-Hill Interamericana.
* Sommerville, I. (2016). *Ingeniería del software* (10.ª ed.). Pearson Educación.

