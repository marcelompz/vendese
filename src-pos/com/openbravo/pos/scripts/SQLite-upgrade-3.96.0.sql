-- Auto-marcado 3.96.0 (ajuste de configuración de caja y bloqueo en restaurante).
-- Sin cambios de esquema; solo actualiza el marcador de versión.
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};
