# PLAN-INFRA-MODERNIZACION-STACK-JAVA — Actualización de `@vendese` (uniCenta) a un stack Java moderno

- **ID:** `PLAN-INFRA-MODERNIZACION-STACK-JAVA`
- **Dominio:** `infra` / `arquitectura`
- **Estado:** `borrador`
- **Versión objetivo:** `3.84+` / `4.0`
- **Fecha:** `2026-12-22`

## 1. Objetivo y alcance
Modernizar de forma progresiva (*strangler fig*) toda la base tecnológica de **`@vendese`** (derivada de uniCenta 3.82/3.83+) hacia un **stack Java moderno (JDK 21 LTS, Maven, JUnit 5, drivers JDBC actuales)**, manteniendo la operación local-first del punto de venta sin reescribir la aplicación de golpe ni romper la compatibilidad con el hardware/periféricos de caja.

**Stack objetivo:**
- **Runtime y compilación:** JDK 21 LTS (`--release 21`) y empaquetado nativo con `jpackage`.
- **Build y dependencias:** Apache Maven (estructura multimódulo: `core`, `persistence`, `ui-swing`, `sync`).
- **Núcleo de dominio:** Servicios puros desacoplados de Swing (`TicketPricingService`, `TicketPrintService`, impuestos, outbox) con pruebas en **JUnit 5**.
- **Persistencia:** MariaDB 11.x / PostgreSQL 16+ (con `scram-sha-256` y TLS), pool moderno (p. ej. HikariCP en módulos nuevos) y migraciones versionadas (Flyway/Liquibase).
- **UI y reportes (transición):** Swing aislado del I/O mediante `SwingWorker`, y auditoría/recompilación progresiva de reportes `JasperReports`.

**Fuera de alcance:**
- Reescritura completa de la interfaz de escritorio a web o JavaFX en esta etapa.
- Integración de negocio con `OmniFlow` / `OmniGastro` / `OmniLedger` (cubierta en `PLAN-INTEGRACION-OMNIFLOW-ECOSYSTEM`).

## 2. Entrada para registrar en `docs/plans/ACTIVE.md`
| id | dominio | título | estado | versión objetivo | alcance breve | enlace |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| PLAN-INFRA-MODERNIZACION-STACK-JAVA | infra / arquitectura | Modernización gradual de uniCenta/`@vendese` a JDK 21, Maven multimódulo y BD moderna | **borrador** | 3.84+ | Migración por fases desde Ant + Java 8 hacia JDK 21 LTS, Maven, JUnit 5, drivers JDBC modernos, extracción de servicios fuera del EDT y empaquetado nativo. | [plan-modernizacion-stack-java-moderno.md](infra/plan-modernizacion-stack-java-moderno.md) |

## 3. Fases de implementación (Strangler Fig)

### Fase 0: Congelar base y aislar el build actual
1. Verificar que el build actual con Ant y la suite JUnit pasen en verde antes de tocar versiones.
2. Documentar la versión base de JVM (`java -version`), librerías en `lib/` y reportes `.jasper` críticos.
3. Registrar los umbrales de tamaño/presupuesto de líneas en `JPanelTicket` y `JRootApp` para evitar regresiones durante la migración.

### Fase 1: Subir runtime a JDK 21 LTS y actualizar drivers JDBC
1. Ajustar propiedades de compilación (`source`/`target` o `--release 21`) y ejecutar compilación limpia registrando advertencias por módulos eliminados en Java 9+ (CORBA, JAXB, JavaFX, accesos reflexivos de Swing/Jasper).
2. Reemplazar los drivers JDBC antiguos en `lib/` por conectores modernos para **MariaDB 10.11+/11.x** y **PostgreSQL 15+/16+** (`scram-sha-256` y TLS).
3. Validar `sql_mode` estricto, codificación `utf8mb4` y scripts de creación/actualización (`upgrade`) en instancias limpias.
4. Definir flags JVM mínimos (`--add-opens`, `--add-exports`, escalado HiDPI) en `start.sh` y `start.bat`.

### Fase 2: Migrar el sistema de build de Ant a Maven (multimódulo)
1. Crear un `pom.xml` raíz (parent) y separar progresivamente el código en módulos:
   - `vendese-core`: dominio puro, cálculos de precios, impuestos y contratos sin dependencias de Swing.
   - `vendese-persistence`: `Session`, `SessionDBPostgreSQL`, `SessionDBMySQL`, DAOs y migraciones.
   - `vendese-sync`: patrón Outbox y clientes HTTP nativos (`java.net.http.HttpClient`).
   - `vendese-ui-swing`: pantallas Swing (`JPanelTicket`, `JRootApp`), recursos y punto de entrada.
2. Reemplazar los `.jar` sueltos de `lib/` por coordenadas GAV (`groupId`, `artifactId`, `version`) en Maven.
3. Integrar **JUnit 5** en el ciclo de vida estándar (`mvn test`, `mvn verify`) y actualizar el workflow de GitHub Actions.

### Fase 3: Desacoplar servicios y sacar el I/O del EDT
1. Continuar la extracción de lógica de negocio desde `JPanelTicket` y `JRootApp` hacia servicios en `vendese-core` (`TicketPricingService`, `TicketPrintService`, etc.).
2. Mover consultas JDBC y llamadas de red fuera del *Event Dispatch Thread* (EDT) usando `SwingWorker` o ejecutores asíncronos.
3. Incorporar pruebas unitarias para cada servicio extraído sin levantar UI ni base de datos real.

### Fase 4: Modernizar reportes, periféricos y distribución nativa
1. Auditar y recompilar plantillas `JasperReports` (`.jrxml` → `.jasper`) contra JDK 21; reemplazar únicamente las que presenten incompatibilidades de fuentes o serialización.
2. Generar instaladores nativos por sistema operativo mediante `jpackage` para evitar depender de un JRE preinstalado en las cajas.
3. Ejecutar validación integral en VM/hardware real: apertura de caja, ventas, impresión térmica ESC/POS, factura preimpresa y cierre Z.

## 4. Criterios de aceptación (DoD)
- [ ] Compilación y pruebas automatizadas en verde bajo **JDK 21 LTS** (`mvn clean verify`).
- [ ] Conexión verificada contra **MariaDB 11.x** (con `sql_mode` estricto) y **PostgreSQL 16+** (con `scram-sha-256`) sin degradar seguridad del servidor.
- [ ] Estructura multimódulo Maven operativa y CI en GitHub Actions ejecutando pruebas y empaquetado sin `.jar` sueltos en el repositorio.
- [ ] Servicios de negocio extraídos de `JPanelTicket` / `JRootApp` con cobertura unitaria en JUnit 5 y sin bloqueos del EDT en pruebas de carga/red.
- [ ] Reportes clave, impresión térmica/preimpresa y cierre Z validados en VM o terminal física.
- [ ] Documentación actualizada (`README.md`, `ARCHITECTURE.md` y `docs/plans/ACTIVE.md`).

## 5. Evidencia
- Commits / PRs: *(pendiente)*
- Resultados de CI y validación en VM: *(pendiente)*