-- Sin cambios de esquema 3.83.9 -> 3.83.10 (agente GitHub de Kilo en CI, fix de presupuesto ArchitectureBudgetTest).
-- Solo actualiza el marcador de version de la base de datos.
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};
