---
name: ajustes
description: Trabajo en la pantalla de Ajustes y lo que gestiona - tema claro/oscuro, paletas de color, idioma, recordatorios de compra, exportar/importar JSON y archivo SQLite, datos iniciales y el DataStore de preferencias. Úsala al añadir o cambiar un ajuste, tocar las copias de seguridad o depurar cualquier cosa de Ajustes.
---

# Ajustes

Pantalla: `S/presentation/settings/SettingsScreen.kt` + `SettingsViewModel.kt` + `BackupUiState.kt`.
Se abre desde el menú lateral (`Screen.Settings`). Grupos, en orden: Tema, Colores (paletas),
Idioma, Notificaciones (solo si `areRemindersSupported`) y Datos (exportar/importar). Los registros
de compra ya no están aquí: se abren desde el menú lateral (ver skill `elementos`).

Ruta base: `S = shared/src/commonMain/kotlin/com/example/listadelacompra`

## Dónde se guarda cada cosa

DataStore Preferences (`S/data/local/SettingsDataStore.kt`, fichero `settings.preferences_pb`).
`S/data/repository/SettingsRepositoryImpl.kt` implementa **cinco interfaces pequeñas**
(`bind` en `RepositoryModule`):

| Interfaz (`S/domain/repository/`) | Ajuste | Clave |
|-----------------------------------|--------|-------|
| `AppearanceSettingsRepository` | tema (def. oscuro) / paleta (def. `NIGHT`) / vista de elementos | `is_dark_theme`, `theme_palette`, `items_view_mode` |
| | idioma | **no** en DataStore: `AppLocaleStore` de cada plataforma |
| `ReminderSettingsRepository` | activados (def. false), nº compras (def. 5, 2–50), ya notificados, elementos sin notificar | `notifications_enabled`, `notification_purchase_count`, `notified_reminders`, `muted_reminder_items` |
| `RecipeSettingsRepository` | lista de referencia de la dieta / vista de la dieta (def. `WEEK`) | `reference_list_id`, `meal_plan_view` |
| `ListSettingsRepository` | lista fijada | `pinned_list_id` |
| `InitialDataRepository` | datos iniciales ya tratados | `initial_data_loaded` |

Enums guardados por nombre; si el nombre ya no existe se usa el valor por defecto. Los ajustes
**no** entran en las copias de seguridad.

## Añadir un ajuste (pasos)

1. Clave + `Flow` + setter en `SettingsDataStore`.
2. Método en la interfaz de dominio adecuada (o una nueva) e implementación en `SettingsRepositoryImpl`.
3. Casos de uso `GetX`/`SetX` en `S/domain/usecase/settings/` (o `reminder/`), registrados en `S/di/UseCaseModule.kt`.
4. Inyectarlos en `SettingsViewModel` (se construye con `viewModelOf`, no hay que tocar `ViewModelModule`) y exponer `StateFlow`.
5. UI en `SettingsScreen` con los componentes existentes (`GroupTitle`, `SegmentedTabs`, `ActionGroup` en rejilla de 2, `NavigationRow` para abrir otra pantalla, filas `toggleable` con `Switch`).
6. Textos en `values/strings.xml` y `values-en/strings.xml`.
7. Si la interfaz nueva la usa otro fake, implementarla en `shared/src/commonTest/.../fakes/`.

## Tema, paletas, idioma

- `ThemeMode` solo `LIGHT`/`DARK`, arranca oscuro (no sigue al sistema, a propósito).
- Paletas en `S/ui/theme/Color.kt` (`colorSchemeFor(palette, dark)`), enum `ThemePalette`; la
  etiqueta de cada una en `SettingsScreen` (`labelRes`). Paleta nueva ⇒ ver `docs/05-presentacion.md`.
- Idioma: `AppLanguage` (es/en; tag desconocido → español). `App()` usa `key(language)` para
  recomponer toda la UI conservando la navegación.

## Copias de seguridad (dos mecanismos distintos)

1. **JSON** (`ExportDataUseCase` / `ImportDataUseCase`, `S/data/backup/BackupData.kt`,
   `BackupDao`, `BackupMapper`): formato propio con `version` (`CURRENT_VERSION` = 1). Importar
   **borra todo** e inserta en una transacción. Campos nuevos ⇒ opcionales con valor por defecto;
   cambio incompatible ⇒ subir `CURRENT_VERSION` y seguir leyendo el anterior.
2. **Archivo SQLite** (`ExportDatabaseUseCase` / `ImportDatabaseUseCase`,
   `DatabaseFileRepositoryImpl`): `VACUUM INTO` para exportar; importar exige **la misma
   `user_version`**, copia por nombre de columna las tablas de `TABLES` y refresca Room.
- ⚠️ Tabla nueva ⇒ añadirla a `BackupDao`/`BackupData`/`BackupMapper` **y** a
  `DatabaseFileRepositoryImpl.TABLES` (orden padre → hijo). Problema conocido: `TABLES` no incluye
  `recipe_lists` (ver `docs/09-glosario-y-problemas-conocidos.md`).
- Pickers de archivo `expect/actual`: `rememberJsonFileSaver/Opener`, `rememberDatabaseFileSaver/Opener`.

## Datos iniciales

`LoadInitialDataUseCase` (lanzado por `AppViewModel`) importa
`composeResources/files/initial_data.json` una vez y solo si listas, categorías, elementos,
supermercados y recetas están vacíos. Mismo formato que una exportación JSON: para regenerarlo,
exportar desde Ajustes y sustituir el fichero.

## Recordatorios

Cálculo en `S/domain/reminder/PurchaseReminders.kt`; `TakeDueRemindersUseCase` notifica una vez
por compra (clave `itemId:lastPurchaseAt`); `SyncReminderScheduleUseCase` alinea el planificador
al arrancar. La ejecución diaria es solo Android (skill `android`); en iOS la opción se oculta.

## Verificar

```bash
./gradlew :shared:testAndroidHostTest --tests "*Backup*" --tests "*Reminder*" --tests "*AppViewModel*" --tests "*KoinGraph*"
./gradlew :app:assembleDebug
```
