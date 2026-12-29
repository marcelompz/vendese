-- Auto-marcado 3.95.0 (módulo ligero de compras: UI de órdenes/recepción).
-- Sin cambios de esquema; solo actualiza el marcador de versión.
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};
