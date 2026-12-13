-- Sin cambios de esquema 3.83.8 -> 3.83.9 (marca vendese en Window.Title heredado).
-- Solo actualiza el marcador de version de la base de datos.
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};
