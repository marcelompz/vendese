-- Sin cambios de esquema. Script de auto-marcado para la version 3.86.1 (Fase 0 SQLite):
-- solo actualiza el marcador de version de la base de datos.
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};
