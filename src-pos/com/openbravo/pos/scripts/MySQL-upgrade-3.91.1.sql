-- Sin cambios de esquema. Script de auto-marcado para la version 3.91.1 (patch cancelacion/NC FacturaSend):
-- solo actualiza el marcador de version de la base de datos.
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};
