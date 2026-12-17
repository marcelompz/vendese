-- Sin cambios de esquema 3.83.10 -> 3.85.0 (Fase 4 calidad, reestructuracion de código).
-- Solo actualiza el marcador de version de la base de datos.
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};
