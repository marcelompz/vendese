Implementa el cierre de seguridad de verificación SHA-256 del instalador en @vendese (PLAN-AJUSTES-2026-12-15) sobre los cambios sin commit en UpdateInfo.java y UpdateService.java.

Contexto y restricciones del repo:
- Base 3.93.0, Java 17 único (source/target 17, bytecode 61), Ant único (build.xml), sin NetBeans.
- Mantener es_ES por defecto, cabeceras GPL v3 y sin hacer push a origin/main ni publicar releases.
- Referencia de plan y seguimiento: docs/plans/infra/plan-ajustes-2026-12-15.md y docs/plans/ACTIVE.md.

Cambios requeridos en UpdateService.java y UpdateInfo.java:
1. Fail-closed por defecto en UpdateService.download(): si expectedSha256 es null/vacío o tiene formato inválido, borrar cualquier archivo descargado/parcial y fallar con error explícito de integridad. Si se permite un bypass, que sea solo detrás de una propiedad/flag explícita no activa por defecto.
2. Normalización y comparación en tiempo constante: aceptar digest con prefijo sha256: (insensible a mayúsculas), recortar espacios, validar hex de 64 caracteres y comparar bytes con MessageDigest.isEqual (nunca String.equals).
3. Extracción acotada al asset: verificar que la extracción por llaves en check() corresponda al objeto del asset objetivo (nombre/URL del instalador) y no a otro digest del JSON.
4. Limpieza de streams y archivos: usar lectura buffered/try-with-resources en sha256(File) y eliminar el archivo destino tanto en mismatch como en fallos de I/O o digest.

Pruebas y verificación:
- Agregar pruebas unitarias en test/com/openbravo/pos/updates/UpdateServiceTest.java (digest válido con/sin prefijo y mayúsculas, mismatch borrando archivo, digest faltante/inválido fail-closed, extracción con múltiples assets) y registrarlas en build.xml si aplica.
- Ejecutar `ant -f build.xml clean test dist` con JDK 17. Documentar aparte el fallo ambiental previo conocido (`Exec failed, error: 2`) si persiste.
- Preparar un commit atómico con código, pruebas y actualización de evidencia en plan-ajustes-2026-12-15.md / ACTIVE.md (sin push).