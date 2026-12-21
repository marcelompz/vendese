-- Script de auto-marcado para la version 3.86.4.
-- El esquema SQLite se normaliza de forma idempotente en el arranque con
-- SQLiteSchemaMigrator; este script solo actualiza el marcador de version.
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};
