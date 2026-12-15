# Plan de ajustes para vendese

Basado en el README, el árbol de carpetas, el git log y los build\*.xml del repositorio marcelompz/vendese (fork de uniCenta oPOS, v3.83.10). Fecha: 15 de diciembre de 2026\. Revisado con ACTIVE.md y el plan de integración con OmniFlow.

**Alcance de la revisión:** no se revisó el código fuente (.java), solo la estructura, el historial y el build. Los puntos marcados con **\[verificar\]** dependen de lo que se encuentre al revisar el código. Como el proyecto se trabaja con varios equipos, cada fase debe ir en su propia rama y con PR.

## Resumen ejecutivo

vendese es un fork bien mantenido y más ordenado que la mayoría de los forks de uniCenta: historial claro, ramas y PRs, planes con ciclo de vida documentado, CI con JDK 8 y 17, build modernizado y mejoras reales de seguridad. Sus puntos débiles son la higiene del repositorio (posibles binarios y artefactos versionados), las dependencias antiguas en lib/, una CI que aún no prueba contra los motores de producción ni escanea dependencias, y la deuda estructural heredada de la interfaz Swing. Posicionamiento: vendese es el nodo local (offline-first) y OmniFlow es la nube, así que la multi-tenencia y el alojamiento pertenecen a OmniFlow. Decisiones del plan: SQLite reemplaza a Derby (una caja), PostgreSQL reemplaza a MariaDB (varias cajas e integración), los motores con scripts pasan de cinco a dos más Derby transitorio, y SIFEN queda fuera de este plan (el plan de integración delega la facturación electrónica en OmniLedger).

## Alineación con los planes activos

Los planes registrados en ACTIVE.md necesitan cinco ajustes para encajar con los cambios de motor y con el papel de OmniFlow.

| Plan activo | Versión | Efecto de los cambios de motor | Ajuste propuesto |
| :---- | :---- | :---- | :---- |
| PLAN-SAAS-POSTGRESQL | 3.87.0, borrador | Se solapa con la migración a PostgreSQL y con el papel de OmniFlow | Reducirlo a PostgreSQL multi-caja; multi-tenencia y alojamiento quedan en OmniFlow |
| PLAN-INTEGRACION-OMNIFLOW-ECOSYSTEM | 3.88.0 | INTEGRATION\_OUTBOX está en 5 motores y en \*-upgrade-3.82.sql | Solo SQLite y PostgreSQL, en el script de la versión siguiente |
| PLAN-MEJORA-FASE-5-DATOS | 3.86.0 | Menos dialectos que parametrizar y probar | Hacerlo sobre SQLite y PostgreSQL; acordar el orden de sentencias en los scripts |
| PLAN-MEJORA-FASE-4-CALIDAD | 3.85.0 | JPanelTicket, DataLogicSales y JRootApp están en su tope de líneas | Extraer clases antes de la Fase 2 de OmniFlow (importador de pre-cuentas) |
| PLAN-APERTURA-CAJA-2026-12-03 | 3.89.0 | Amplía CLOSEDCASH en 5 motores | Hacerlo solo en SQLite y PostgreSQL |

PLAN-SAAS-POSTGRESQL sigue sin documento propio. Con OmniFlow como oferta en la nube, en vendese solo debería quedar omniflow.tenant.id como parámetro de configuración, y la versión 3.87.0 reservada puede usarse para el cambio de motores.

## Fase 0: Diagnóstico (1 día)

Antes de tocar nada, fijar una línea base.

* git ls-files \| grep \-c '\\.class\$' y lo mismo para .jar, .zip y .jpg. Con git count-objects \-vH se mide el tamaño real del repositorio.  
* Ejecutar ant clean test dist en JDK 8 y en JDK 17 y guardar el resultado (tests, tiempo, tamaño del ZIP).  
* Listar qué .jar de lib/ se usan de verdad: jdeps \-cp "lib/\*" build/jar/vendese.jar y búsqueda de import por paquete.

**Entregable:** docs/plans/calidad/linea-base-2026-12.md con esos números.

## Fase 1: Higiene del repositorio (1–2 días)

1. Crear .gitignore con build/, \*.class, .venv/, \*.log y los ZIP generados.  
2. Si hay .class versionados: git rm \-r \--cached de esos archivos. (El árbol mostraba 649 .class junto a los .java; puede que solo sean artefactos locales sin versionar, por eso primero se verifica.)  
3. Mover scraper\_catalogo.py, salida\_catalogo/ y catalogo\_cabral\_para\_vm.zip a un repositorio aparte (por ejemplo vendese-tools) o a un asset de release.  
4. Borrar build\_original.xml (queda en el historial). Fusionar build\_working.xml dentro de build.xml y actualizar las referencias en README y docs.  
5. Arreglar o eliminar migrate.sh, que el propio README declara roto.  
6. Podar Bonus/ y assets/Images/Currency/ dejando solo lo útil (PYG y genérico). Los idiomas que no se usen pueden quedar en un directorio opcional.  
7. Opcional y al final: reescribir el historial con git filter-repo para sacar binarios viejos. Rompe los clones existentes, así que solo si el tamaño del repositorio lo justifica y todos los equipos lo coordinan.

**Criterio de cierre:** clon limpio de tamaño razonable y ant test dist pasando igual que en la línea base.

## Fase 2: Ampliar la CI (2–3 días)

Va antes de tocar dependencias, para que los tests sirvan de red de seguridad. La CI ya compila con JDK 8 y 17, genera el instalador de Windows y ejecuta ArchitectureBudgetTest; esta fase añade lo que falta.

* Sobre la matriz JDK 8 y 17 que ya existe: ant clean test dist y subida del ZIP como artefacto.  
* Escaneo de secretos (gitleaks) y análisis de dependencias (OWASP Dependency-Check sobre lib/).  
* Test que verifique que cada cambio de versión tiene su script \*-upgrade-\<anterior\>.sql para cada motor. El README describe justamente ese fallo: la app no arranca sin el script.  
* Revisar el workflow kilo.yml existente: permisos mínimos y que no corra con datos sensibles.  
* Matriz de motores en CI: SQLite (archivo temporal) y PostgreSQL como service container de GitHub Actions. La suite de integración corre contra ambos.

## Fase 3: Dependencias y seguridad (1–2 semanas)

### Podar

Con el resultado de la Fase 0, eliminar lo no usado. Candidatos inmediatos: axis, jaxrpc, saaj, wsdl4j, anet-java-sdk, JLinkPointTxn, ojdbc6, hsqldb, mysql-connector-java-5.1.26 y postgresql-9.2. Los drivers de Derby (derby.jar, derbyclient.jar) se retiran al cerrar la Fase 4, y los de MariaDB y MySQL cuando se decida dejar de soportarlos. Definir qué motores quedan como soportados y reflejarlo en el README.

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

## Fase 4: Cambio de motores de base de datos (3–4 semanas, estimado)

SQLite embebido reemplaza a Derby para instalaciones de una caja, y PostgreSQL reemplaza a MariaDB como servidor para varias cajas y para la integración con OmniFlow. Derby queda solo como origen de migración y se retira en la versión siguiente. Los scripts por motor pasan de cinco a dos, lo que abarata cada cambio de esquema y cada parche de versión, que hoy exigen cinco archivos de actualización.

| Escenario | Motor | Observaciones |
| :---- | :---- | :---- |
| Una caja | SQLite (archivo local) | Predeterminado del instalador de Windows |
| Varias cajas, servidor, OmniFlow | PostgreSQL | Recomendado; el driver postgresql-42.7.7.jar ya está en lib/ |
| Bases existentes en Derby | Solo migración | Aviso al iniciar y asistente; se retira después |
| MariaDB y MySQL | Legado | Sin pruebas en CI; decidir si se eliminan |
| Oracle y HSQLDB | Retirar | HSQLDB ya figura como no recomendado en el README y Oracle exige un servidor aparte; eliminar scripts y drivers |

### Etapa 1: inventario del código que depende del motor **\[verificar\]**

* Buscar referencias por motor en src-data y src-pos: grep \-rn \-i \-E "derby\|mysql\|postgres\|getDatabaseProductName" src-\*.  
* Listar los scripts \*-create.sql y \*-upgrade-\*.sql por motor, y las sentencias SQL con sintaxis propia: paginación, fechas, secuencias, booleanos y BLOB.  
* Revisar DriverLibraryResolutionTest y JdbcDriverCompatibilityTest, que deberán cubrir los dos motores nuevos.

### Etapa 2: SQLite como motor embebido

* **Driver y configuración.** Agregar sqlite-jdbc a lib/ y una entrada "SQLite" en el desplegable de la pestaña Database (autocompleta librería, clase y URL jdbc:sqlite:\<ruta\>). Confirmar que el driver trae la librería nativa para Windows de 32 bits, porque el instalador incluye un Java x86.  
* **Esquema.** Crear SQLite-create.sql para el esquema vigente y scripts SQLite-upgrade-\*.sql para las versiones siguientes. ALTER TABLE es limitado en SQLite, así que algunos cambios futuros exigirán recrear tablas.  
* **Importes.** SQLite guarda DECIMAL como número de coma flotante. Con PYG sin decimales conviene usar enteros, y probar totales, IVA incluido y redondeos antes de dar el motor por bueno.  
* **Fechas y BLOB.** Fijar un único formato de fecha (ISO 8601 o época) y probar las imágenes de producto y las plantillas almacenadas como BLOB.  
* **Integridad.** Ejecutar PRAGMA foreign\_keys=ON en cada conexión.  
* **Concurrencia.** Un solo escritor a la vez: activar modo WAL y busy\_timeout. Es adecuado para una caja; el archivo no se comparte por red.  
* **Respaldo.** Usar VACUUM INTO o la API de copia de seguridad. No copiar el archivo con la aplicación abierta, porque en modo WAL hay archivos auxiliares.

### Etapa 3: PostgreSQL como servidor

* **Pruebas reales.** El árbol ya incluye scripts PostgreSQL-\*, pero no vi evidencia de que se prueben en CI. Probar la creación desde cero y la cadena de upgrades 3.70 → 3.83.x contra un PostgreSQL real.  
* **Diferencias a cubrir.** Identificadores sin comillas pasan a minúsculas, tipo booleano propio, bytea para BLOB, secuencias y LIMIT/OFFSET.  
* **Seguridad.** Usuario propio con permisos solo sobre su base, autenticación scram-sha-256, pg\_hba.conf limitado a la subred de las cajas y TLS (sslmode=verify-full) si la red no es de confianza.  
* **Respaldo.** pg\_dump programado y prueba periódica de restauración.  
* **Documentación.** El README pasa a recomendar PostgreSQL en lugar de MariaDB (sección 4.2).

### Etapa 4: integración con OmniFlow **\[verificar\]**

El plan PLAN-INTEGRACION-OMNIFLOW-ECOSYSTEM ya resuelve lo esencial: comunicación por HTTP sin enlazar código propietario a la JVM GPLv3, outbox con reintentos exponenciales, omniflow.enabled=false por defecto, secretos con AES-GCM, firma HMAC X-Signature-256, eventos idempotentes y una prueba E2E contra staging con 4 de 4 eventos enviados al primer intento. Los puntos siguientes son los que cambian con la decisión de motores o siguen abiertos.

* **Script de actualización \[verificar\].** El DDL de INTEGRATION\_OUTBOX se consolidó en \*-upgrade-3.82.sql, pero el runtime ya está en 3.83.10. Una base que pasó a 3.83.x antes de ese cambio no volverá a ejecutar ese script y no tendría la tabla. Mover el DDL al script de la próxima versión, solo para SQLite y PostgreSQL.  
* **Escritura del outbox en PostgreSQL \[verificar\].** El plan dice que el escritor nunca bloquea una venta y que escribe en la misma transacción. En PostgreSQL un error dentro de la transacción la deja abortada aunque Java capture la excepción. Envolver el insert del outbox en un SAVEPOINT y probarlo forzando un fallo.  
* **Varias cajas sobre una base.** Cada instancia de vendese ejecuta su propio despachador. Con PostgreSQL compartido deben reclamar filas con SELECT … FOR UPDATE SKIP LOCKED; si no, dos cajas pueden enviar el mismo evento.  
* **Unidad de los importes \[verificar\].** La evidencia habla de centavos (1.375¢ y 1.400.000¢) mientras el POS usa PYG sin decimales. Fijar en el contrato la unidad mínima y el exponente de cada moneda (PYG \= 0\) para que los cuatro sistemas cuadren sin factor de escala.  
* **Transporte y credenciales.** La prueba E2E usó un túnel SSH a 127.0.0.1. En producción exigir HTTPS con validación de certificado y una credencial por terminal que se pueda revocar; el receptor ya tiene permisos propios para terminales. Ni x-api-key ni la firma deben aparecer en los logs.  
* **Observabilidad.** Falta una vista de eventos DEAD y pendientes para el administrador, una política de purga de filas SENT y una alerta cuando una caja lleva días sin sincronizar.  
* **Datos maestros sin dueño.** El catálogo baja de OmniFlow, pero clientes (RUC, hoy importados por CSV), usuarios y cantidades de stock no tienen fuente de verdad definida, y stock.adjusted sigue diferido. Resolverlo antes de la Fase 3 del plan de integración.  
* **Contrato de eventos.** Añadir secuencia por terminal para ordenar, hora del terminal más hora de recepción para relojes desajustados, y una versión mínima del sobre (hoy v1.0) que OmniFlow acepte.  
* **Facturación electrónica.** El plan delega en OmniLedger la emisión y el estado fiscal (CDC, timbrado), de forma asíncrona. Cuando se retome SIFEN hay que definir qué se imprime al vender sin conexión y cuánto puede tardar la emisión.  
* **Licencia.** Compartir con OmniFlow solo el contrato (JSON Schema u OpenAPI). El código de vendese que se copie al servidor, como el generador de eventos, queda bajo GPLv3. Conviene confirmarlo con un abogado.

### Etapa 5: migración de datos y retiro de Derby

* Ampliar la herramienta JFrmMigrate para Derby → SQLite y Derby → PostgreSQL. Validar conteos por tabla y totales de ventas por día antes y después, sobre copias de bases reales.  
* **Versión N:** SQLite y PostgreSQL disponibles, Derby marcado como obsoleto con aviso al iniciar, e instalador nuevo con SQLite por defecto.  
* **Versión N+1:** se retiran derby.jar, derbyclient.jar y los scripts de Derby. Quien siga en Derby debe migrar antes de actualizar.  
* Cada cambio de versión necesita su script \*-upgrade-\<anterior\>.sql para SQLite y para PostgreSQL, como ya exige el arranque de la aplicación.  
* Registrar el plan en ACTIVE.md como PLAN-MOTORES-SQLITE-POSTGRESQL, reutilizando la versión 3.87.0 reservada al plan SaaS, y sincronizar ROADMAP.md y featurelist.json. Ningún bump ni publicación sin autorización, según AGENTS.md.

**Criterio de cierre:** instalación limpia en Windows con SQLite que abre caja, vende, cierra caja y respalda; suite de integración en verde sobre SQLite y PostgreSQL en CI; una base Derby real migrada con los mismos conteos y totales que el origen.

## Fase 5: Robustez para uso real (1–2 semanas)

* **Dinero y redondeo.** Pruebas explícitas en PYG sin decimales: IVA incluido en el precio (5% y 10%), totales con descuentos, anulaciones, devoluciones y cierre de caja. Es el lugar clásico de errores que en guaraníes se convierten en diferencias de caja.  
* **Multi-caja.** Prueba con PostgreSQL y dos o tres terminales a la vez: cierres simultáneos, stock concurrente y machine.hostname duplicado.  
* **Tests de integración** con SQLite en archivo temporal y PostgreSQL como servicio en CI.  
* **Migraciones.** Probar el camino real 3.70 → 3.83.x sobre copias de bases viejas.  
* **Respaldos.** Backup automático de SQLite al cerrar caja (con VACUUM INTO) y guía de cron o Tareas programadas para PostgreSQL con pg\_dump. Probar una restauración completa.  
* **Logs.** Rotación y verificación de que no se escriben contraseñas ni claves.  
* **Resiliencia offline.** La prueba pendiente del plan de integración (50 ventas sin conexión que se sincronizan sin duplicados ni pérdidas) se ejecuta en SQLite con una caja y en PostgreSQL con dos cajas.

## Fase 6: Modernización (continua, meses)

1. Seguir extrayendo lógica de JPanelTicket, JRootApp y DataLogicSales, y bajar poco a poco el límite de ArchitectureBudgetTest.  
2. Subir source/target de 1.7 a 11 (o 17\) cuando se confirme que nadie depende de JDK 8\. Con el instalador ya trayendo Java 17, el impacto está en quienes usan el ZIP.  
3. Pasar a Maven o Gradle una vez podado lib/, con las mismas dependencias desde Maven Central y la misma estructura de dist.  
4. Actualizar jasperreports, poi y las demás, usando los reportes como red de seguridad. Valorar FlatLaf si substance o weblaf dan problemas.  
5. Firmar el instalador de Windows (certificado de firma de código).

## Documentación (en paralelo)

* Unificar el tono (usted o voseo, no ambos).  
* Generar el conteo de tests desde CI en lugar de escribirlo a mano (el README dice 114 tests, mientras que ACTIVE.md y el último rebuild registran 124).  
* Dejar el README corto y mover lo avanzado a docs/manual/.  
* Mantener ROADMAP.md y featurelist.json sincronizados con cada release.  
* Reescribir las secciones 4, 9 y 10 del README (base de datos, migración y copias de seguridad) para SQLite y PostgreSQL, y dejar de recomendar MariaDB.  
* Unificar las instrucciones de build: algunos documentos usan ant \-f build\_working.xml test y otros ant \-f build.xml, y el plan de integración afirma que build.xml no define el target test.

## Orden recomendado

| Orden | Fase | Esfuerzo | Por qué primero |
| :---- | :---- | :---- | :---- |
| 1 | 0 y 1 | 2–3 días | Todo lo demás se apoya en una base limpia |
| 2 | 2 | 2–3 días | Completa la CI existente con motores reales y escaneo de dependencias |
| 3 | 3 | 1–2 semanas | Mayor reducción de riesgo |
| 4 | 4 | 3–4 semanas | Define la base de datos de todo lo posterior; puede solaparse con la Fase 3 si hay dos equipos; reutiliza la versión 3.87.0 reservada al plan SaaS |
| 5 | 5 | 1–2 semanas | Lo que más duele en un comercio, ya sobre los motores nuevos |
| 6 | 6 | Continuo | Deuda estructural, sin urgencia |

## Próximo paso sugerido

Para convertir los puntos **\[verificar\]** de la Fase 3 en hallazgos concretos con parche sugerido, revisar línea por línea PasswordHasher, SecureEncrypter, UpdateService, OutboxDispatcher y ScriptSecurity.