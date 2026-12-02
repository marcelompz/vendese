-- Sin cambios de esquema 3.83.5 -> 3.83.6 (factura preimpresa con JasperReports).
-- Solo actualiza el marcador de version de la base de datos.
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};
