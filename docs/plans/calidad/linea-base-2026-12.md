# Línea base 2026-12 — Fase 0 del plan de ajustes

- **Origen:** `PLAN-AJUSTES-2026-12-15` ([`../infra/plan-ajustes-2026-12-15.md`](../infra/plan-ajustes-2026-12-15.md)), Fase 0 (Diagnóstico).
- **Fecha:** 2026-12-15, sobre `main` en `b9b8c2d` (merge PR #10).
- **Método:** conteos con `git ls-files` / `git count-objects -vH` / `git ls-tree -r -l HEAD`, conteo de tests en el build (`build_working.xml` al medir; consolidado en `build.xml` el mismo día) y `test/`, y resultado de CI del PR #10 (run `49658371271`, 2026-12-15). El host de trabajo no tiene `java` ni `ant` en PATH: los puntos que exigen JDK quedan marcados **[pendiente JDK]** y se cierran con la corrida en CI/VM, no con estimaciones.

## Repositorio

| Métrica | Valor |
|---|---|
| Ficheros trackeados | 2.875 |
| `.class` trackeados | **0** (los ~649 del árbol de trabajo son artefactos locales sin versionar) |
| `.jar` trackeados | 108 (todos en `lib/`) |
| `.zip` trackeados | 3 |
| `.jpg` / `.png` trackeados | 640 / 325 |
| `.git/` en disco | 91 MiB |
| `git count-objects -vH` | 4.446 objetos sueltos, 88,54 MiB, **0 en pack** (nunca se ejecutó `git gc`) |

Blobs más grandes en `HEAD`: `lib/poi-ooxml-schemas-3.8-20120326.jar` (4,5 MiB), `catalogo_cabral_para_vm.zip` (3,3 MiB), `lib/jasperreports-4.5.1.jar` (3,3 MiB), `lib/weblaf-1.18.jar` (3,0 MiB), `lib/spring.jar` (2,7 MiB).

## Higiene (estado para Fase 1)

| Ítem | Estado verificado |
|---|---|
| `.gitignore` | Existe (`/build/`, `*.class`, `*.jar~`, `*.log`, `/runtime/`…); **no cubre `vendese.jar` en la raíz** → corregido en esta rama |
| `scraper_catalogo.py` | Trackeado al medir (8,0 KiB); movido fuera del repo el 2026-12-15 |
| `salida_catalogo/` | Trackeado al medir: **542 ficheros, 4,9 MiB**; fuera del repo el 2026-12-15 (Fase 1.3 cerrada) |
| `catalogo_cabral_para_vm.zip` | Trackeado al medir (3,4 MiB); fuera del repo el 2026-12-15 |
| `Bonus/` | Trackeado: 209 ficheros, 3,2 MiB |

Los tres primeros son el candidato de la Fase 1.3 (mover a `vendese-tools` o a un asset de release): no se mueven en esta rama porque eso es una decisión de publicación aparte; quedan inventariados acá.

## Build y tests

| Métrica | Valor |
|---|---|
| Suites JUnit registradas en el build | 30 |
| Tests (`@Test` en `test/`) | 134 |
| CI `ant -f build.xml clean test dist` (JDK 8) | ✅ 37 s (run `49658371271`) |
| CI `ant -f build.xml clean test dist` (JDK 17) | ✅ 40 s (run `49658371271`) |
| CI `installer-windows` (Inno Setup) | ✅ 2 min 24 s (run `49658371271`) |
| Tamaño de los ZIP de `build/dist/` | **[pendiente JDK]** — registrar desde los artefactos de CI |
| `jdeps` sobre `lib/*.jar` usados de verdad | **[pendiente JDK]** — requiere `java`/`jdeps`; host sin JDK |

## Dependencias en `lib/`

108 JAR trackeados, todos directamente en `lib/`. Candidatos a poda ya identificados en la Fase 3 del plan de ajustes (a confirmar con `jdeps` + búsqueda de imports cuando haya JDK): `axis`, `jaxrpc`, `saaj`, `wsdl4j`, `anet-java-sdk`, `JLinkPointTxn`, `ojdbc6` (legacy junto a drivers modernos), `mysql-connector-java-5.1.26-bin.jar` y `postgresql-9.2-1003.jdbc4.jar` (sustituidos por los drivers modernos ya presentes). Se conservan los drivers de los 5 motores soportados (invariante de `AGENTS.md`).

## Próximos pasos (orden)

1. Fase 1 **cerrada el 2026-12-15**: `scraper_catalogo.py`, `salida_catalogo/` (542 ficheros) y `catalogo_cabral_para_vm.zip` movidos fuera del repo por el usuario y retirados del índice. También hecho ese día: build único `build.xml` (borrados `build_working.xml` y `build_original.xml`), `migrate.sh` reescrito desde `start.sh` (validado: `JFrmMigrate` arranca y lee la configuración) y poda de `Bonus/` opción B (quedan solo `Images/Currency/Generic/` + `Barcode_3of9.zip` + `FRE3OF9X.TTF`: 46 ficheros; verificado sin referencias en código/build/instalador).
2. Fase 3a ejecutada el 2026-12-15 (análisis de imports sobre los 3 árboles de fuente + contenido de cada JAR): podados 10 JARs sin uso o duplicados (`mysql-connector-java-5.1.26-bin`, `postgresql-9.2-1003.jdbc4`, `commons-httpclient-3.0.1`, `httpclient-4.0.1`, `httpcore-4.0.1`, `JLinkPointTxn`, `anet-java-sdk`, `commons-logging-1.1`, `bsh-2.1b5`, `jpos-1.13.0`) y swaps de bajo riesgo `log4j-1.2.16 → reload4j-1.2.26` y `commons-collections-3.2.1 → 3.2.2`; `lib/` bajó de 108 a 98 JARs. Se conservan la familia Axis (único consumidor: `PaymentGatewayPayPoint`) y `ojdbc6`/`hsqldb` (motores del invariante de 5). Queda para la Fase 0 bis: tamaños de ZIP de distribución desde los artefactos de CI.
3. Considerar `git gc` en los clones locales (objetos 100 % sueltos); la reescritura de historial con `git filter-repo` solo si los equipos lo coordinan (Fase 1.7 del plan).
