-- Sin cambios de esquema 3.83.1 -> 3.83.8 (ajustes en VM).
-- Solo actualiza el marcador de version de la base de datos.
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};