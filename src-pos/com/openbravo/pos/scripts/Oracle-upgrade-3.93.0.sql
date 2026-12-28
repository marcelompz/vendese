-- Auto-marcado 3.94.0 (linea base Java 17, retiro de Derby y FacturaSend 3.94.0).
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};
