-- Sin cambios de esquema 3.83.6 -> 3.83.7 (ajustes de moneda PYG y buscador).
-- Solo actualiza el marcador de version de la base de datos.
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};
