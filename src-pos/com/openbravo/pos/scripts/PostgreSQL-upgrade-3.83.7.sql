-- Sin cambios de esquema 3.83.7 -> 3.83.8 (instalador Windows con Java incluido).
-- Solo actualiza el marcador de version de la base de datos.
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};