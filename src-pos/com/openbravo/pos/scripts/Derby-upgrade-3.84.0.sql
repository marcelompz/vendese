-- Sin cambios de esquema 3.84.0 -> 3.85.0 (refactorizacion calidad fase 4).
-- Solo actualiza el marcador de version de la base de datos.
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};
