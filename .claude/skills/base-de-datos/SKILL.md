---
name: base-de-datos
description: Trabajo con el esquema de la base de datos Room de la app (lista_de_la_compra.db, versión 16) - las 13 tablas y sus claves foráneas y reglas de borrado, entidades, DAOs, convertidores, migraciones, JSON de schemas/, y las dos copias de seguridad (JSON y archivo SQLite) que dependen del esquema. Úsala antes de añadir, cambiar o borrar una tabla o columna, escribir una consulta, tocar una migración, depurar datos que desaparecen o no se importan, o cuando una petición pueda afectar a la estructura de datos.
---

# Base de datos

Room multiplataforma sobre SQLite embebido (`BundledSQLiteDriver`). Archivo
`lista_de_la_compra.db`, **versión 16**, `exportSchema = true`. Documento de referencia completo:
`docs/03-modelo-de-datos.md`; receta para cambiar el esquema: `docs/08-guia-de-contribucion.md`
(recetas A, B y C).

Ruta base: `S = shared/src/commonMain/kotlin/com/example/listadelacompra`

## Fuente de verdad

Si este documento y el código no coinciden, manda el código. El esquema exacto de la versión
actual está en `shared/schemas/com.example.listadelacompra.data.local.AppDatabase/16.json`
(lo genera Room al compilar). Para ver los `CREATE` reales:

```bash
python3 -I -c 'import json,sys
d=json.load(open(sys.argv[1]))["database"]
for e in d["entities"]:
    t=e["tableName"]; print(e["createSql"].replace("${TABLE_NAME}",t)+";")
    for i in e.get("indices",[]): print(i["createSql"].replace("${TABLE_NAME}",t)+";")
' shared/schemas/com.example.listadelacompra.data.local.AppDatabase/16.json
```

## Mapa de ficheros

| Pieza | Fichero |
|-------|---------|
| Base de datos | `S/data/local/AppDatabase.kt` (`entities`, `version`, DAOs) |
| Entidades (una por tabla) | `S/data/local/entity/*Entity.kt`; proyecciones de JOIN: `ShoppingItemRow`, `RecipeIngredientRow` |
| DAOs | `S/data/local/dao/` — `ShoppingListDao`, `ShoppingItemDao` (items, list_items, supermarket_items, purchases), `CategoryDao`, `SupermarketDao`, `RecipeDao`, `MealPlanDao`, `BackupDao` |
| Convertidores | `S/data/local/Converters.kt` (`ItemUnit`, `MealType` ⇄ `String` por `name`) |
| Migraciones | `S/data/local/Migrations.kt` (`MIGRATION_1_2` … `MIGRATION_14_15`), registradas en `S/di/DatabaseModule.kt` |
| Transacciones | `S/data/local/RoomTransactionRunner.kt` (puerto `domain/repository/TransactionRunner`) |
| Mappers | `S/data/mapper/*Mapper.kt` (entidad ⇄ dominio), `BackupMapper` (entidad ⇄ JSON) |
| Copia JSON | `S/data/local/dao/BackupDao.kt` (`BackupTables`, `getAll`, `replaceAll`), `S/data/backup/BackupData.kt` (`CURRENT_VERSION`), `S/data/mapper/BackupMapper.kt` |
| Copia SQLite | `S/data/repository/DatabaseFileRepositoryImpl.kt` (`VACUUM INTO` para exportar; `TABLES` para importar) |
| Builder por plataforma | `shared/src/androidMain/.../di/PlatformModule.android.kt` (`getDatabasePath`), `shared/src/iosMain/.../di/PlatformModule.ios.kt` (`Documents/`) |

## Esquema (v16)

`products` es la tabla central: listas, supermercados y recetas la referencian mediante tablas de
unión. Borrar una lista, un supermercado o una receta borra el vínculo, nunca el elemento.

| Área | Tabla | Columnas | Claves foráneas (ON DELETE) |
|------|-------|----------|-----------------------------|
| Catálogo | `categories` | `id` PK, `name` **único** | — |
| | `products` | `id` PK, `name`, `unit`, `categoryId?`, `createdAt`; Open Food Facts (todas nulables, `@Embedded NutritionColumns`): `offCode?`, `offName?`, `offBrand?`, `energyKcal?`, `fat?`, `saturatedFat?`, `carbohydrates?`, `sugars?`, `fiber?`, `proteins?`, `salt?` (por 100 g; producto **general**) | `categoryId → categories` **SET NULL** |
| | `supermarkets` | `id` PK, `name` (no único) | — |
| | `supermarket_items` | PK (`supermarketId`, `itemId`); las mismas columnas Open Food Facts nulables (producto del elemento **en ese supermercado**); precio allí (v15, `@Embedded PriceColumns`, nulables): `price?` (€), `priceGrams?` (g o ml; nulo = por unidad), `priceDate?` (días); enlace a EasyCompra (v16, `@Embedded StoreLinkColumns`, nulables): `storeChain?`, `storeProductId?`, `storeProductName?`, y `priceFromStore`, `nutritionFromStore` (0/1, def. 0: si el precio y el producto vienen de ese enlace y se refrescan) | ambas CASCADE: quitar el elemento del supermercado borra su producto y su precio |
| Listas | `shopping_lists` | `id` PK, `name`, `createdAt` | — |
| | `list_items` | PK (`listId`, `itemId`), `quantity`, `isChecked` | ambas CASCADE |
| | `purchases` | `id` PK, `itemId`, `listId?`, `purchasedAt` | `itemId` CASCADE, `listId` **SET NULL** |
| Recetas | `recipes` | `id` PK, `name`, `instructions`, `prepMinutes?`, `servings` (def. 2, v14), `createdAt` | — |
| | `recipe_ingredients` | PK (`recipeId`, `itemId`), `quantity` | ambas CASCADE |
| | `recipe_lists` | `recipeId` PK, `listId` | ambas CASCADE (≤ 1 lista por receta) |
| Dieta | `meal_plan` | `id` PK, `date`, `meal`, `recipeId`; único (`date`, `meal`, `recipeId`) | `recipeId` CASCADE |
| | `meal_plan_recurring` | `id` PK, `dayOfWeek` 1–7, `meal`, `recipeId`, `startDate`, `endDate?` | `recipeId` CASCADE |
| | `meal_plan_recurring_skips` | PK (`recurringId`, `date`) | `recurringId` CASCADE |

Formatos:
- `createdAt`, `purchasedAt`: epoch **milisegundos**.
- `date`, `startDate`, `endDate`, `priceDate`: **días** desde 1970-01-01 (`LocalDate.toEpochDays()`). No mezclar.
- Enums como `TEXT` por nombre: `unit` ∈ `UNITS, GRAMS, KILOGRAMS, PACKS`; `meal` ∈
  `BREAKFAST, LUNCH, SNACK, DINNER`. **Renombrar un valor rompe los datos guardados.**
- Booleanos como `INTEGER` 0/1. Cantidades `Int` (no hay decimales: 0,5 kg ⇒ 500 `GRAMS`).

## Reglas

- **Todo cambio en una entidad exige migración**: subir `version`, añadir `MIGRATION_N_N+1` con
  SQL idéntico al que Room generaría, registrarla en `DatabaseModule`, compilar para generar
  `schemas/N+1.json` y **commitearlo**. No hay `fallbackToDestructiveMigration`: una migración que
  falte o falle hace que la app no abra la BD.
- Nunca editar una migración publicada ni los JSON de versiones anteriores. Una versión cuenta como
  publicada en cuanto existe un APK con ella: el usuario puede instalarlo por su cuenta. Si el esquema
  cambia después, sube la versión aunque no se haya hecho commit (pasó con la v12: el teléfono no
  abría la BD por hash distinto).
- Columnas nuevas: `ALTER TABLE … ADD COLUMN … NOT NULL DEFAULT …`, y en dominio con valor por
  defecto. Lo que `ALTER` no puede hacer (FK nueva, cambiar tipo, quitar columna) ⇒ reconstruir la
  tabla (`_new`, copiar, `DROP`, `RENAME`, índices), como en `MIGRATION_2_3`.
- Los DAOs y repositorios **solo persisten**. Las reglas de negocio van en casos de uso o
  funciones puras de `domain`; varias escrituras juntas ⇒ `TransactionRunner` en el caso de uso.
  `domain` no importa nada de Room.
- Mantener el KDoc de cada entidad: describe qué pasa al borrar.
- El estado comprado vive en `list_items.isChecked` pero es **compartido** entre listas (regla de
  dominio); pasar a comprado inserta en `purchases`, desmarcar no borra el historial.

## Tabla nueva: los sitios que se olvidan

1. `AppDatabase` (`entities = […]` y `abstract fun xDao()`).
2. `DatabaseModule` (`single { get<AppDatabase>().xDao() }`).
3. `BackupDao` + `BackupData` + `BackupMapper` (orden: borrar hijos antes que padres, insertar
   padres antes que hijos) y un test en `BackupMapperTest`.
4. `DatabaseFileRepositoryImpl.TABLES`, en orden padre → hijo.

Columna nueva en tabla existente: la copia SQLite la copia sola (por nombre de columna); la JSON
necesita el campo **opcional con valor por defecto** en `Backup*` para no invalidar copias antiguas
(si el cambio es incompatible, subir `BackupData.CURRENT_VERSION`).

## Problemas conocidos

- ⚠️ `DatabaseFileRepositoryImpl.TABLES` **no incluye `recipe_lists`**: al importar un archivo
  SQLite, las recetas pierden su lista propia (CASCADE al borrar `recipes`/`shopping_lists` y no se
  vuelve a copiar). La copia JSON sí la incluye. Arreglo probable: añadir `"recipe_lists"` después
  de `recipes` y `shopping_lists` (ver `docs/09-glosario-y-problemas-conocidos.md`).
- La importación SQLite exige la **misma versión de esquema** (`user_version`).
- Los ajustes (DataStore) no están en Room ni en las copias.

## Verificar

```bash
./gradlew :shared:kspAndroid                 # regenera shared/schemas/…/N.json
./gradlew :shared:testAndroidHostTest        # BackupMapperTest, casos de uso, KoinGraphTest
./gradlew :app:assembleDebug
./gradlew :shared:compileKotlinIosSimulatorArm64
```

No hay tests de DAOs ni de migraciones contra SQLite real: una migración se prueba instalando la
versión anterior con datos y actualizando. **El dispositivo ADB es el teléfono personal con datos
reales**: pregunta siempre antes de instalar una build que migre la BD.
