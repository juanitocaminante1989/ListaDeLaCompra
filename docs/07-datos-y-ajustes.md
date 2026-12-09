# 7. Datos, copias de seguridad, ajustes y datos iniciales

## Ajustes

Almacén: **DataStore Preferences** (`SettingsDataStore`, archivo `settings.preferences_pb`). Un único
`SettingsRepositoryImpl` los implementa **todos** y se registra con `bind` de cinco interfaces
pequeñas, de modo que cada caso de uso depende solo de la suya:

| Interfaz | Ajustes | Clave DataStore |
|----------|---------|-----------------|
| `AppearanceSettingsRepository` | modo de tema (por defecto **oscuro**) | `is_dark_theme` |
| | paleta (por defecto `NIGHT`) | `theme_palette` |
| | vista de elementos (`FLAT` / `BY_CATEGORY`) | `items_view_mode` |
| | idioma | *no está en DataStore*: lo guarda la plataforma (`AppLocaleStore`) |
| `ReminderSettingsRepository` | recordatorios activados (def. `false`) | `notifications_enabled` |
| | nº de compras a considerar (def. 5; 2–50) | `notification_purchase_count` |
| | recordatorios ya notificados | `notified_reminders` (set de `"itemId:lastPurchaseAt"`) |
| | elementos que no se notifican | `muted_reminder_items` (set de ids de elemento) |
| `RecipeSettingsRepository` | lista de referencia de la dieta (y de las recetas sin lista propia) / vista de la dieta: semana o calendario (def. `WEEK`) | `reference_list_id`, `meal_plan_view` |
| `ListSettingsRepository` | lista fijada | `pinned_list_id` |
| `InitialDataRepository` | datos iniciales ya tratados | `initial_data_loaded` |

Valores guardados como nombre de enum: si un nombre ya no existe, se usa el valor por defecto
(`ThemePalette.DEFAULT`, `ViewMode.FLAT`…). Los ajustes **no** entran en las copias de seguridad.

> Añadir un ajuste: clave + flow + setter en `SettingsDataStore`; método en la interfaz de dominio
> adecuada (o una nueva); implementarlo en `SettingsRepositoryImpl`; casos de uso Get/Set; registrarlos
> en `UseCaseModule`; usarlo desde el ViewModel.

## Copias de seguridad

Dos mecanismos independientes, ambos desde **Ajustes** (`SettingsViewModel`, estado en
`BackupUiState`).

### 1. JSON — `BackupRepository`
- **Exportar** (`ExportDataUseCase`): `BackupDao.getAll()` lee todas las tablas en una transacción →
  `BackupData` → JSON con `prettyPrint`. Nombre de archivo con fecha (`exportFileName`).
- **Importar** (`ImportDataUseCase`): parsea, valida `version <= BackupData.CURRENT_VERSION` y llama
  a `BackupDao.replaceAll` → **borra todo** (hijos antes que padres) e inserta lo importado conservando
  ids, **en una transacción**: si cualquier fila apunta a un padre inexistente, falla la clave foránea
  y se revierte todo.
- Formato: `BackupData(version, exportedAt, lists, categories, items, listItems, supermarkets,
  supermarketItems, purchases, recipes, recipeIngredients, recipeLists, mealPlan, recurringMeals,
  recurringMealSkips)`. Es independiente de las entidades de Room (DTOs `Backup*`) para que cambiar el
  esquema no rompa archivos viejos. `ignoreUnknownKeys = true`; campos añadidos después tienen valor por
  defecto (p. ej. `BackupItem.createdAt` es opcional: si falta, se usa `exportedAt`; `BackupItem.nutrition`
  y `BackupSupermarketItem.nutrition` son opcionales: si faltan, el elemento queda sin producto de
  Open Food Facts, en general o en ese supermercado; `BackupSupermarketItem.price` también: si falta,
  queda sin precio en ese supermercado).
- Fechas de calendario van como días desde 1970-01-01; `meal` y `unit` como nombre de enum;
  `dayOfWeek` ISO 1–7.
- **Si cambias el formato de forma incompatible, sube `CURRENT_VERSION`** y mantén lectura de la
  anterior.
- Los pickers de archivo son `expect/actual` (ver [plataformas](06-plataformas.md)).

### 2. Archivo SQLite — `DatabaseFileRepository`
Pensado para abrir la BD en un *workbench* SQLite, editarla y volver a traerla.
- **Exportar**: `VACUUM INTO '<ruta temporal>'` (copia consistente que incluye lo pendiente en el WAL)
  y se entrega el archivo con el picker.
- **Importar**: `ATTACH` del archivo como `imported`; comprueba que `PRAGMA user_version` coincide con la
  BD actual (**misma versión de esquema**); en una transacción inmediata borra las tablas de datos
  (hijas antes) y copia las filas de `imported` **por nombre de columna**; `DETACH`; borra el archivo
  temporal; y llama a `invalidationTracker.refreshAsync()` para que las pantallas abiertas recarguen
  (se escribió con SQL plano, Room no se entera solo).
- La lista de tablas está en `DatabaseFileRepositoryImpl.TABLES`. **Si añades una tabla, añádela aquí
  y en `BackupDao`/`BackupData`**, y también en el mapa de claves foráneas de `DatabaseFileTablesTest`,
  que falla si a `TABLES` le falta una tabla o si una aparece antes que aquellas a las que apunta.

## Datos iniciales

Para que una instalación nueva no empiece vacía:

1. `AppViewModel.init` lanza `LoadInitialDataUseCase`.
2. Si `initial_data_loaded` ya es `true` ⇒ no hace nada.
3. Si no, lee `files/initial_data.json` (recurso de Compose: `Res.readBytes`) y llama a
   `BackupRepository.importDataIfEmpty`, que **solo inserta si TODAS estas tablas están vacías**:
   listas, categorías, elementos, supermercados y recetas (comprobación y escritura en la misma
   transacción).
4. Se marca `initial_data_loaded = true` tanto si importó como si se omitió por haber datos, de modo
   que **quien borre los datos de ejemplo no los recupera** al reiniciar.
5. Si el archivo está roto, se ignora el error y se reintenta en el siguiente arranque.

`initial_data.json` tiene el **mismo formato** que una exportación JSON: para regenerarlo, prepara
datos en la app, exporta desde Ajustes y sustituye el archivo (los datos iniciales actuales incluyen
1 lista, 17 categorías en español —Verduras, Frutas, Lácteos, Carne…—, 74 elementos, 4
supermercados y 7 compras; **no incluyen recetas**). Las categorías y nombres iniciales están en **español** independientemente del idioma.

## Recordatorios de compra (resumen de punta a punta)

```
Ajustes: activar ─► SetNotificationsEnabledUseCase ─► DataStore
                                                    └► (pide permiso POST_NOTIFICATIONS en Android 13+)
App arranca ─► SyncReminderScheduleUseCase ─► WorkManager.schedule()/cancel()   (Android)
Cada día ~10:00 ─► ReminderWorker ─► TakeDueRemindersUseCase
                     ├─ purchaseReminders(items, purchases, purchaseCount)
                     ├─ filtra vencidos y no notificados  (clave itemId:lastPurchaseAt)
                     └─ guarda las claves notificadas ─► ReminderNotifier.show(...)
Cada compra marcada ─► tabla purchases ─► alimenta el cálculo
```

Cálculo y reglas finas: [dominio](04-dominio-y-reglas.md#recordatorios-de-compra).
