# E2E de integración OmniFlow (catálogo + 50 ventas offline)

Harnesses de extremo a extremo para repetir las pruebas de Fase 3 contra el
backend de **OrderFlow** configurable (por defecto `http://127.0.0.1:3010`).
No dependen de una VM ni de un terminal físico: usan SQLite in-memory para el
outbox y el backend OrderFlow como receptor.

## Prerrequisitos

- `@vendese` compilado (`build/classes` actualizado). Si falta, `run-e2e.sh`
  ejecuta `ant -f build.xml jar` automáticamente.
- `lib/*.jar` (incluye `sqlite-jdbc`).
- Backend OrderFlow en ejecución y un tenant activo con API key y secreto
  `VENDESE_WEBHOOK_SECRET`.

## Uso

```bash
chmod +x scripts/e2e/run-e2e.sh
scripts/e2e/run-e2e.sh
```

Variables de entorno (valores por defecto para localhost):

| Variable | Valor por defecto | Descripción |
| --- | --- | --- |
| `VENDESE_API_URL` | `http://127.0.0.1:3010` | Base URL del backend OrderFlow |
| `VENDESE_TENANT_ID` | `11111111-1111-4111-8111-111111111111` | ID del tenant |
| `VENDESE_API_KEY` | `e2e-vendese-local-key-20261216` | API key del tenant |
| `VENDESE_WEBHOOK_SECRET` | `fc33c8a5...` | Secreto HMAC del receptor (VENDESE_WEBHOOK_SECRET) |
| `VENDESE_TERMINAL_ID` | `e2e-terminal` | ID de terminal (idempotency key) |
| `VENDESE_BILLS_CSV` | *(vacío)* | CSV `billId,totalCents` para referenciar bills existentes |

### Solo catálogo

`run-e2e.sh` compila los harnesses a `build/e2e-classes`. Para ejecutar solo el
harness de catálogo:

```bash
scripts/e2e/run-e2e.sh                    # compila y ejecuta ambos
# luego, solo catálogo:
VENDESE_API_URL=http://127.0.0.1:3010 \
VENDESE_TENANT_ID=11111111-1111-4111-8111-111111111111 \
VENDESE_API_KEY=e2e-vendese-local-key-20261216 \
java -cp "build/classes:build/e2e-classes:lib/*" \
  com.openbravo.pos.integration.E2ECatalog
```

Verifica que `CatalogSync.sync` devuelve `count>0` y que `EXTERNAL_ENTITY_MAP`
queda poblada.

### 50 ventas offline

```bash
VENDESE_BILLS_CSV=scripts/e2e/bills.example.csv \
scripts/e2e/run-e2e.sh
```

Encola 50 envelopes `sale.completed` (`bill_id` apunta a bills con total
coincidente → `mismatches=0`) y los despacha con `OutboxDispatcher.pollOnce`.
Impresiones esperadas:

```
inserted PENDING: 50 (bills=50)
PENDING: 0 SENT: 50 FAILED: 0 DEAD: 0
reconciliation: events=50 gross_cents=110000000 tax_cents=0 net_cents=110000000 mismatches=0 ledger_delivered=0 bi_delivered=0
```

- `ledger_delivered`/`bi_delivered` quedan en `0` si el tenant no tiene URLs
  downstream (`VENDESE_LEDGER_WEBHOOK_URL`/`VENDESE_BI_WEBHOOK_URL`) configuradas;
  es un concern de fan-out aparte del despacho offline.
- Sin `VENDESE_BILLS_CSV` los envelopes no llevan `bill_id`; la reconciliación
  mostrará `mismatches=50` (deltas nulos por falta de bill). Para `mismatches=0`
  referencia bills existentes con `total_cents` coincidente.

## Notas

- Cada ejecución encola eventos con UUIDs nuevos, así que es idempotente y no
  colisiona con reintentos previos. La reconciliación se consulta con una
  ventana de ~1 hora alrededor de la ejecución para no mezclar con eventos
  antiguos.
- Los harnesses no se integran en `ant test` (dependen de un backend real y no
  deben correr en CI): se ejecutan manualmente en entornos de prueba con
  `scripts/e2e/run-e2e.sh`.
