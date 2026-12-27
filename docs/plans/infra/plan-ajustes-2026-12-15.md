# Plan de ajustes para vendese

- **ID:** `PLAN-AJUSTES-2026-12-15`
- **Dominio:** `infra` (higiene de repositorio / CI / seguridad; transversal a datos y calidad)
- **Estado:** `propuesto`
- **Versión objetivo:** sin línea propia (no implica bump de `AppLocal.APP_VERSION`; sus acciones aterrizan en las versiones de cada plan activo)
- **Fecha:** 2026-12-15 (alineado el mismo día contra `ACTIVE.md`, `ROADMAP.md`, `featurelist.json`, el código y el build; ver «Decisiones de alineación»)

Basado en el README, el árbol de carpetas, el git log y los build\*.xml del repositorio marcelompz/vendese (fork de uniCenta oPOS, v3.83.10). Fecha: 15 de diciembre de 2026. Revisado con ACTIVE.md y el plan de integración con OmniFlow.

**Alcance de la revisión:** no se revisó el código fuente (.java), solo la estructura, el historial y el build. Los puntos marcados con **\[verificar\]** dependen de lo que se encuentre al revisar el código. Como el proyecto se trabaja con varios equipos, cada fase debe ir en su propia rama y con PR.

## Resumen ejecutivo

vendese es un fork bien mantenido y más ordenado que la mayoría de los forks de uniCenta: historial claro, ramas y PRs, planes con ciclo de vida documentado, CI con JDK 8 y 17 (JDK 17 único desde `3.93.0`), build modernizado y mejoras reales de seguridad. Sus puntos débiles son la higiene del repositorio (posibles binarios y artefactos versionados), las dependencias antiguas en lib/, una CI que aún no prueba contra los motores de producción ni escanea dependencias, y la deuda estructural heredada de la interfaz Swing. Posicionamiento: vendese es el nodo local (offline-first) y OmniFlow es la nube. Decisión de alineación (2026-12-15): **se mantiene lo planificado originalmente** —se conservan los 5 motores, la versión `3.87.0` conserva su alcance SaaS/PostgreSQL y la multi-tenencia sigue abierta como decisión de la Fase 2 del plan SaaS (no se asigna a OmniFlow en este plan)—; la propuesta de cambio de motores (SQLite/PostgreSQL) queda fuera de este plan. SIFEN queda fuera de este plan (el plan de integración delega la facturación electrónica en OmniLedger).

## Decisiones de alineación (2026-12-15)

Verificación de alineamiento contra `ACTIVE.md`/`ROADMAP.md`/`featurelist.json`, los scripts SQL, la CI y el código citado. En los cuatro puntos en conflicto se adopta seguir con lo planificado originalmente; la propuesta de cambio de motores no se adopta:

1. **Motores:** se mantienen los 5 motores (invariante de `AGENTS.md`). No hay SQLite embebido ni reemplazo de MariaDB en este plan, y `3.87.0` conserva su reserva para el plan SaaS.
2. **Multi-tenencia:** sigue abierta como decisión de arquitectura de la Fase 2 de [`PLAN-SAAS-POSTGRESQL`](../saas/plan-saas-postgresql-2026-12-15.md); este plan no la asigna a OmniFlow.
3. **SQLite:** descartado por ahora. No existe driver ni `SessionDBSQLite` en el repo: sería construcción nueva, no un ajuste. La nota sobre DECIMAL (línea de la antigua Etapa 2) queda como evaluación supeditada a una decisión futura.
4. **Fase 5 datos (`3.86.0`) y apertura de caja (`3.89.0`):** continúan sobre los 5 motores, como estaba planificado.

Acción conservada de la verificación, independiente de los motores: el DDL de `INTEGRATION_OUTBOX` en `*-upgrade-3.82.sql` es inalcanzable para BDs ya en `3.83.x` porque `JRootApp` ejecuta solo `*-upgrade-<versión guardada>.sql`. Debe viajar en el script de la próxima versión (`*-upgrade-3.83.10.sql`) en los 5 motores, con el orden de sentencias acordado con `3.86.0`.

## Alineación con los planes activos

Los planes registrados en ACTIVE.md se alinean con la decisión del 2026-12-15 (se mantiene lo planificado originalmente; no hay cambio de motores):

| Plan activo | Versión | Efecto de los cambios de motor | Ajuste propuesto |
| :---- | :---- | :---- | :---- |
| PLAN-SAAS-POSTGRESQL | 3.87.0, borrador | Ninguno: conserva su alcance (PostgreSQL + decisión multi-tenant en su Fase 2) | Sin cambios: sigue lo planificado (documento ya creado el 2026-12-15 en `docs/plans/saas/`; la decisión multi-tenant queda abierta en su Fase 2) |
| PLAN-INTEGRACION-OMNIFLOW-ECOSYSTEM | 3.88.0 | INTEGRATION\_OUTBOX está en 5 motores y en \*-upgrade-3.82.sql | Mover el DDL de `INTEGRATION_OUTBOX` al script de la próxima versión (`*-upgrade-3.83.10.sql`) en los 5 motores |
| PLAN-MEJORA-FASE-5-DATOS | 3.86.0 | Ninguno: sigue sobre los 5 motores | Sin cambios: continúa sobre los 5 motores (`NormalBuilder` ya parametrizado; `QBFBuilder` pendiente); acordar el orden de sentencias en los scripts |
| PLAN-MEJORA-FASE-4-CALIDAD | 3.85.0 | JPanelTicket ya reducido a 775 líneas y fuera de la allowlist (PR #6, 2026-12-15); DataLogicSales y JRootApp siguen en su tope | Extraer DataLogicSales/JRootApp (Fases C/D de 3.85.0) antes de la Fase 2 de OmniFlow (importador de pre-cuentas) |
| PLAN-APERTURA-CAJA-2026-12-03 | 3.89.0 | Amplía CLOSEDCASH en 5 motores | Sin cambios: sobre los 5 motores, como está planificado |

PLAN-SAAS-POSTGRESQL ya tiene documento propio (`docs/plans/saas/plan-saas-postgresql-2026-12-15.md`). La versión 3.87.0 conserva su reserva SaaS; no se reutiliza para un cambio de motores (decisión 2026-12-15).

## Fase 0: Diagnóstico (1 día)

Antes de tocar nada, fijar una línea base.

* git ls-files \| grep \-c '\\.class\$' y lo mismo para .jar, .zip y .jpg. Con git count-objects \-vH se mide el tamaño real del repositorio.  
* Ejecutar ant clean test dist en JDK 17 (línea base desde `3.93.0`) y guardar el resultado (tests, tiempo, tamaño del ZIP).  
* Listar qué .jar de lib/ se usan de verdad: jdeps \-cp "lib/\*" build/jar/vendese.jar y búsqueda de import por paquete.

**Entregable:** docs/plans/calidad/linea-base-2026-12.md con esos números.

## Fase 1: Higiene del repositorio (1–2 días)

1. El `.gitignore` ya existe (`/build/`, `*.class`, `*.log`); extenderlo para cubrir `vendese.jar` en la raíz y artefactos locales análogos.  
2. Si hay .class versionados: git rm \-r \--cached de esos archivos. (Verificado el 2026-12-15: 0 .class versionados; los 649 del árbol son artefactos locales sin versionar.)  
3. Mover scraper\_catalogo.py, salida\_catalogo/ y catalogo\_cabral\_para\_vm.zip a un repositorio aparte (por ejemplo vendese-tools) o a un asset de release.  
4. Borrar build\_original.xml (queda en el historial). Fusionar build\_working.xml dentro de build.xml y actualizar las referencias en README y docs.  
5. Arreglar o eliminar migrate.sh, que el propio README declara roto.  
6. Podar Bonus/ (incluida Bonus/Images/Currency/) dejando solo lo útil (PYG y genérico). Los idiomas que no se usen pueden quedar en un directorio opcional.  
7. Opcional y al final: reescribir el historial con git filter-repo para sacar binarios viejos. Rompe los clones existentes, así que solo si el tamaño del repositorio lo justifica y todos los equipos lo coordinan.

**Criterio de cierre:** clon limpio de tamaño razonable y ant test dist pasando igual que en la línea base.

## Fase 2: Ampliar la CI (2–3 días)

Va antes de tocar dependencias, para que los tests sirvan de red de seguridad. La CI ya compila con JDK 17 (línea base desde `3.93.0`), genera el instalador de Windows y ejecuta ArchitectureBudgetTest; esta fase añade lo que falta.

* Sobre el job JDK 17 que ya existe: ant clean test dist (la subida del ZIP como artefacto ya existe en CI y se mantiene).  
* Escaneo de secretos (gitleaks) y análisis de dependencias (OWASP Dependency-Check sobre lib/).  
* Test que verifique que cada cambio de versión tiene su script \*-upgrade-\<anterior\>.sql para cada uno de los 5 motores. El README describe justamente ese fallo: la app no arranca sin el script.  
* Revisar el workflow kilo.yml existente: permisos mínimos y que no corra con datos sensibles.  
* Matriz de motores en CI: PostgreSQL como service container de GitHub Actions (y Derby embebido, que ya corre en la suite). La suite de integración corre contra PostgreSQL cuando exista conexión real (plan SaaS, Fases 0/1).

## Fase 3: Dependencias y seguridad (1–2 semanas)

### Podar

Con el resultado de la Fase 0, eliminar lo no usado. Candidatos inmediatos: axis, jaxrpc, saaj, wsdl4j, anet-java-sdk, JLinkPointTxn, ojdbc6, hsqldb, mysql-connector-java-5.1.26 y postgresql-9.2. Se conservan los drivers de los 5 motores soportados (invariante de `AGENTS.md`); solo se podan los JAR legacy no usados (p. ej. `mysql-connector-java-5.1.26-bin.jar`, `postgresql-9.2-1003.jdbc4.jar`, sustituidos por los drivers modernos ya presentes en `lib/`).

### Actualizar con bajo riesgo

* log4j-1.2.16 por reload4j (reemplazo directo).  
* commons-collections 3.2.1 a 3.2.2.  
* commons-httpclient 3.0.1: quitarlo o migrar a httpclient 4.5.x.  
* jasperreports 4.5.1, poi 3.8, bsh y velocity: se dejan para la Fase 5, porque afectan reportes y plantillas.

### Revisar código **\[verificar\]**

* **PasswordHasher:** sal única por usuario, iteraciones actuales (OWASP recomienda 600.000 para PBKDF2-HMAC-SHA256), comparación en tiempo constante y migración de hashes viejos al iniciar sesión.  
* **SecureEncrypter:** IV aleatorio de 12 bytes que nunca se repita, y permisos del archivo .unicentaopos.key (600 en Linux, ACL en Windows).  
* **UpdateService:** HTTPS, verificación de checksum o firma, y que nunca ejecute lo descargado sin confirmación.  
* **OutboxDispatcher y VendeseHttpClient:** validación TLS, timeouts, reintentos idempotentes y que no se registre la x-api-key en el log. Confirmar que el módulo está desactivado por defecto.  
* **ScriptSecurity:** lista blanca de lo que pueden hacer las plantillas BeanShell.  
* **Restricción de AGENTS.md.** No cambiar APP\_ID, KEY\_SALT ni el formato crypt:. Cualquier mejora de hash o cifrado debe leer el formato anterior y reescribirlo al iniciar sesión.

### Cambios de producto

* Primer arranque que obligue a poner contraseña a Administrator y desactive los demás usuarios hasta que se les asigne una. Hoy se crean cuatro sin clave.  
* Instalador: fijar la versión de Temurin y verificar su SHA-256 en lugar de descargar "latest".

## Fase 4: Motores de base de datos — decisión de alineación (sin cambio de motores)

**Decisión (2026-12-15): se mantiene lo planificado originalmente.** No se adopta el cambio de motores propuesto en el borrador inicial de este plan (SQLite embebido, PostgreSQL en lugar de MariaDB, retirar Oracle/HSQLDB): contradice el invariante de los 5 motores de `AGENTS.md`, reutilizaba la versión `3.87.0` reservada al plan SaaS y subestimaba el alcance (no existen driver SQLite ni `SessionDBSQLite`; sería construcción nueva). El detalle de aquella propuesta queda en el historial git (`a75c283`); retomarla exigiría un plan propio, decisión explícita y actualizar el invariante en `AGENTS.md`.

Lo que sí se conserva de esta fase, válido con cualquier motor, queda como verificaciones pendientes dentro del [plan de integración con OmniFlow](integracion/plan-integracion-omniflow-ecosystem-2026-11-27.md) (`3.88.0`) y del [plan SaaS](saas/plan-saas-postgresql-2026-12-15.md) (`3.87.0`), sin línea de versión nueva:

* **Script de actualización (verificado el 2026-12-15):** el DDL de `INTEGRATION_OUTBOX` está en los 5 `*-create.sql` y en los 5 `*-upgrade-3.82.sql`, pero `JRootApp` ejecuta solo `*-upgrade-<versión guardada>.sql`; una BD ya en `3.83.x` nunca recibe la tabla al actualizar. Debe viajar en `*-upgrade-3.83.10.sql` (la próxima versión) en los 5 motores, con el orden de sentencias acordado con `PLAN-MEJORA-FASE-5-DATOS`.
* **Escritura del outbox en PostgreSQL:** en ese motor un error dentro de la transacción la deja abortada aunque Java capture la excepción; envolver el insert del outbox en un `SAVEPOINT` y probarlo forzando un fallo **[verificar al probar contra PG real]**.
* **Varias cajas sobre una base:** cada instancia ejecuta su propio despachador; con PostgreSQL compartido deben reclamar filas con `SELECT … FOR UPDATE SKIP LOCKED` para no enviar el mismo evento dos veces (pertenece a las Fases 0/1 del plan SaaS).
* **Unidad de los importes:** filas en el contrato con exponente por moneda (PYG = 0) para que los cuatro sistemas cuadren sin factor de escala **[verificar]**.
* **Transporte y credenciales:** HTTPS con validación de certificado y una credencial por terminal revocable; ni `x-api-key` ni la firma en logs (hoy no se registran; `omniflow.api.url` no fuerza `https://`).
* **Observabilidad:** vista de eventos `DEAD`/pendientes para el administrador, política de purga de filas `SENT` y alerta por caja sin sincronizar.
* **Datos maestros sin dueño:** catálogo (baja de OmniFlow), clientes/RUC, usuarios y cantidades de stock sin fuente de verdad definida; `stock.adjusted` sigue diferido. Resolverlo antes de la Fase 3 de integración.
* **Contrato de eventos:** secuencia por terminal, hora del terminal + hora de recepción para relojes desajustados y versión mínima del sobre aceptada por OmniFlow.
* **Facturación electrónica:** delegada en OmniLedger (CDC/timbrado asíncronos); SIFEN queda fuera de vendese, como ya planifica la integración.
* **Licencia:** compartir con OmniFlow solo el contrato (JSON Schema/OpenAPI); el código de vendese que se copie al servidor queda bajo GPLv3 (confirmar con asesoramiento legal).

## Fase 5: Robustez para uso real (1–2 semanas)

* **Dinero y redondeo.** Pruebas explícitas en PYG sin decimales: IVA incluido en el precio (5% y 10%), totales con descuentos, anulaciones, devoluciones y cierre de caja. Es el lugar clásico de errores que en guaraníes se convierten en diferencias de caja.  
* **Multi-caja.** Prueba con PostgreSQL y dos o tres terminales a la vez: cierres simultáneos, stock concurrente y machine.hostname duplicado.  
* **Tests de integración** contra Derby embebido (ya en la suite) y PostgreSQL como servicio en CI cuando exista conexión real (plan SaaS, Fases 0/1).  
* **Migraciones.** Probar el camino real 3.70 → 3.83.x sobre copias de bases viejas.  
* **Respaldos.** Guía de backup automático según motor en uso (Derby embebido hoy; PostgreSQL con pg\_dump cuando exista conexión real, plan SaaS) y prueba de una restauración completa.  
* **Logs.** Rotación y verificación de que no se escriben contraseñas ni claves.  
* **Resiliencia offline.** La prueba pendiente del plan de integración (50 ventas sin conexión que se sincronizan sin duplicados ni pérdidas) se ejecuta con la configuración actual (Derby embebido, una caja) y, cuando exista conexión real a PostgreSQL (Fases 0/1 del plan SaaS), con dos cajas.

## Fase 6: Modernización (continua, meses)

1. Seguir extrayendo lógica de DataLogicSales y JRootApp (JPanelTicket ya quedó en 775 líneas y fuera de la allowlist en el PR #6), y bajar poco a poco el límite de ArchitectureBudgetTest.  
2. ~~Subir source/target de 1.7 a 11 (o 17) cuando se confirme que nadie depende de JDK 8.~~ **Cubierto por `PLAN-JAVA-17-BASELINE` (`3.93.0`)**: `source/target 17`, CI e instalador solo JDK 17 y scripts que exigen Java 17+ (impacto documentado para quienes usan el ZIP portable/Linux/macOS con Java 8).  
3. Pasar a Maven o Gradle una vez podado lib/, con las mismas dependencias desde Maven Central y la misma estructura de dist.  
4. Actualizar jasperreports, poi y las demás, usando los reportes como red de seguridad. Valorar FlatLaf si substance o weblaf dan problemas.  
5. Firmar el instalador de Windows (certificado de firma de código).

## Documentación (en paralelo)

* Unificar el tono (usted o voseo, no ambos).  
* Generar el conteo de tests desde CI en lugar de escribirlo a mano (los conteos escritos a mano ya derivaron en el pasado (114/124/126); al 2026-12-19 README/ARCHITECTURE están sincronizados con el build: 170 tests (39 suites), verificado con CI de `main` en verde en `f836a0e` y ejecución local).
* Dejar el README corto y mover lo avanzado a docs/manual/.  
* Mantener ROADMAP.md y featurelist.json sincronizados con cada release.  
* Actualizar las secciones 4, 9 y 10 del README (base de datos, migración y copias de seguridad) según los 5 motores vigentes; MariaDB sigue siendo la recomendación (§4.2) mientras el plan SaaS no aterrice PostgreSQL.  
* Unificar las instrucciones de build: algunos documentos usan ant \-f build\_working.xml test y otros ant \-f build.xml, y el plan de integración afirma que build.xml no define el target test.

## Orden recomendado

| Orden | Fase | Esfuerzo | Por qué primero |
| :---- | :---- | :---- | :---- |
| 1 | 0 y 1 | 2–3 días | Todo lo demás se apoya en una base limpia |
| 2 | 2 | 2–3 días | Completa la CI existente con motores reales y escaneo de dependencias |
| 3 | 3 | 1–2 semanas | Mayor reducción de riesgo |
| 4 | 5 | 1–2 semanas | Lo que más duele en un comercio; incluye las verificaciones OmniFlow de la antigua Fase 4 dentro de `3.88.0`. Sin cambio de motores (decisión 2026-12-15) |
| 5 | 6 | Continuo | Deuda estructural y modernización, sin urgencia (sin cambio de motores de por medio) |

## Próximo paso sugerido

Para convertir los puntos **\[verificar\]** de la Fase 3 en hallazgos concretos con parche sugerido, revisar línea por línea PasswordHasher, SecureEncrypter, UpdateService, OutboxDispatcher y ScriptSecurity.