-- Sin cambios de esquema 3.83.0 -> 3.83.8 (factura preimpresa).
-- Solo actualiza el marcador de version de la base de datos.
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};