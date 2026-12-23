-- Auto-marcado + DDL módulo ligero de compras (3.92.0). Idempotente via SQLiteSchemaMigrator en runtime.
-- Tablas nuevas: SUPPLIERS, PRODUCT_SUPPLIER, PURCHASE_ORDERS, PURCHASE_ORDERLINES.
-- (DDL completo en SQLite-create.sql; aquí solo marcador para BDs existentes gestionadas por el migrador.)
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};
