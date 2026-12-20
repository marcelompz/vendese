-- Cambio de esquema: agregar columna CATORDER a PRODUCTS_CAT
-- para que coincida con Derby, MySQL, PostgreSQL y Oracle.
-- Sin esto, el catalogo de productos no muestra ningun producto
-- porque la sentencia getProductCatalog hace JOIN con PRODUCTS_CAT
-- y ordena por CATORDER.
--
-- NOTA: Para bases de datos existentes con el esquema anterior de SQLite
-- (PRODUCTS_CAT sin columna CATORDER), ejecutar manualmente:
--   ALTER TABLE PRODUCTS_CAT ADD COLUMN CATORDER INTEGER DEFAULT 0;
-- Este script es auto-marcado (sin cambios de esquema automaticos) porque
-- SQLite no soporta IF NOT EXISTS en ALTER TABLE ADD COLUMN.

UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};
