#!/usr/bin/env bash
#
# vendese - Touch Friendly Point Of Sale
#
# Ejecuta los harnesses de E2E de integración OmniFlow contra el backend de
# OrderFlow configurable (por defecto http://127.0.0.1:3010).
#
# Variables de entorno (sobrescribibles; ver README.md):
#   VENDESE_API_URL            http://127.0.0.1:3010
#   VENDESE_TENANT_ID          11111111-1111-4111-8111-111111111111
#   VENDESE_API_KEY            e2e-vendese-local-key-20261216
#   VENDESE_WEBHOOK_SECRET     fc33c8a5... (secreto HMAC del receptor)
#   VENDESE_TERMINAL_ID        e2e-terminal
#   VENDESE_BILLS_CSV          CSV "billId,totalCents" opcional para bill_id
#
# Requiere: build/classes actualizado (ejecutar `ant -f build.xml jar` si es
# necesario) y las librerías en lib/. Compila los harnesses a build/e2e-classes.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
BUILD="$ROOT/build"
E2E_CLASSES="$BUILD/e2e-classes"

mkdir -p "$E2E_CLASSES"

if [ ! -f "$BUILD/classes/com/openbravo/pos/integration/CatalogSync.class" ]; then
  echo "build/classes no existe o está desactualizado; compilando el proyecto..."
  (cd "$ROOT" && ant -f build.xml jar)
fi

CP="$BUILD/classes:$E2E_CLASSES"
for j in "$ROOT"/lib/*.jar; do
  CP="$CP:$j"
done

echo "Compilando harnesses E2E..."
javac -cp "$CP" -d "$E2E_CLASSES" \
  "$ROOT/scripts/e2e/E2ECatalog.java" \
  "$ROOT/scripts/e2e/E2E50.java"

echo
echo "===== E2E de catálogo (1 sincronización) ====="
java -cp "$CP" com.openbravo.pos.integration.E2ECatalog
echo

echo "===== E2E de 50 ventas offline ====="
java -cp "$CP" com.openbravo.pos.integration.E2E50

echo
echo "E2E completado."
