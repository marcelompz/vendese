-- Sin cambios de esquema 3.83.2 -> 3.83.3 (atajo de teclado F2/Ctrl+F para abrir el buscador).
-- Solo actualiza el marcador de version de la base de datos.
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};
