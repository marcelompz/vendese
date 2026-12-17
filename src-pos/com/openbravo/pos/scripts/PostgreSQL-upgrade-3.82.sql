-- Sin cambios de esquema 3.82 -> 3.83.2 (rebranding a vendese + resolucion de db.driverlib).
-- Solo actualiza el marcador de version de la base de datos.

UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};