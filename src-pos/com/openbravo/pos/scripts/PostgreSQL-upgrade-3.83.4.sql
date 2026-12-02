-- Sin cambios de esquema 3.83.4 -> 3.83.5 (total en verde fluor + denominaciones PYG en el pago).
-- Solo actualiza el marcador de version de la base de datos.
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};
