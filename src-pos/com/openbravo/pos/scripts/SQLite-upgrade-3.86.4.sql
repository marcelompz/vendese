-- Cambio de esquema: agregar columnas faltantes a TAXES y CATEGORIES en SQLite
-- para que coincida con Derby/MySQL/PostgreSQL/Oracle/HSQLDB.
--
-- TAXES: agregar RATEORDER INTEGER (usado por DataLogicTicketStore y DataLogicCatalog)
-- CATEGORIES: agregar TEXTTIP TEXT DEFAULT NULL y CATSHOWNAME INTEGER NOT NULL DEFAULT 1
--
-- NOTA: SQLite no soporta IF NOT EXISTS en ALTER TABLE ADD COLUMN.
-- Para bases existentes, ejecutar cada ALTER TABLE individualmente y
-- ignorar el error "duplicate column name" si la columna ya existe.

ALTER TABLE TAXES ADD COLUMN RATEORDER INTEGER;
ALTER TABLE CATEGORIES ADD COLUMN TEXTTIP TEXT DEFAULT NULL;
ALTER TABLE CATEGORIES ADD COLUMN CATSHOWNAME INTEGER NOT NULL DEFAULT 1;

UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};
