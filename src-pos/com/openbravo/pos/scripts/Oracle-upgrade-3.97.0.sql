-- Auto-marcado 3.97.0 (SaaS multi-tenant con tenant_id).
-- Sin cambios de esquema adicionales; solo actualiza el marcador de version.
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};
