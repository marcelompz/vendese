-- Sin cambios de esquema 3.83.3 -> 3.83.4 (el buscador obvia el stock por defecto).
-- Solo actualiza el marcador de version de la base de datos.
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};
