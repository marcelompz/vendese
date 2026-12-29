-- Sin cambios de esquema. Script de auto-marcado para la version 3.87.2 (patch ClassCastException subcategorias):
-- solo actualiza el marcador de version de la base de datos.
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};
