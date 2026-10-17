# 6. Plataformas: Android e iOS

La regla: **todo lo posible en `commonMain`**. Solo va a `androidMain`/`iosMain` lo que necesita APIs
nativas. Las diferencias se resuelven de dos maneras:

| Mecanismo | Cuándo | Ejemplos |
|-----------|--------|----------|
| `expect`/`actual` | Funciones/valores/objetos sencillos o composables que envuelven un API nativo | `platformModule`, `temporaryFilePath`/`deleteFile`, `rememberJsonFileSaver`, `rememberTextReader`, `rememberNotificationPermissionRequester`, `areRemindersSupported` |
| Interfaz común + implementación inyectada (Koin) | Servicios con estado o ciclo de vida | `AppLocaleStore`, `ReminderScheduler` |

El compilador exige `-Xexpect-actual-classes` (configurado en `shared/build.gradle.kts`) para el
`expect object` que Room genera (`AppDatabaseConstructor`).

## Tabla de equivalencias

| Capacidad | Interfaz / expect (común) | Android (`androidMain`) | iOS (`iosMain`) |
|-----------|---------------------------|--------------------------|-----------------|
| Base de datos y DataStore | `platformModule` | Ruta de `getDatabasePath` / `preferencesDataStoreFile("settings")` | `Documents/lista_de_la_compra.db` y `Documents/settings.preferences_pb` |
| Idioma | `AppLocaleStore` | `AndroidAppLocaleStore` (AppCompat per-app locales) | `IosAppLocaleStore` (`AppleLanguages` en `NSUserDefaults`) |
| Programar recordatorios | `ReminderScheduler` | `WorkManagerReminderScheduler` | `NoOpReminderScheduler` (no hace nada) |
| Mostrar notificación | — (solo Android) | `ReminderNotifier`, `ReminderWorker` | — |
| Permiso de notificaciones | `rememberNotificationPermissionRequester`, `areRemindersSupported` | Pide `POST_NOTIFICATIONS` (Android 13+) | `areRemindersSupported = false` |
| Guardar/abrir JSON y SQLite | `rememberJsonFileSaver/Opener`, `rememberDatabaseFileSaver/Opener` | Storage Access Framework (`CreateDocument`/`OpenDocument`) | `UIDocumentPickerViewController` |
| Archivos temporales | `temporaryFilePath`, `deleteFile` | `java.io.tmpdir` (= caché de la app) | `NSTemporaryDirectory()` |
| Leer en voz alta | `rememberTextReader()` → `TextReader` | `TextToSpeech` | `AVSpeechSynthesizer` |
| Tema nativo (barra de estado) | `App(onDarkThemeChange)` | `MainActivity.syncLaunchWindowTheme` (`UiModeManager`, API 31+) | `overrideUserInterfaceStyle` en las ventanas |

## Android

- `app/` contiene solo: `ListaDelaCompraApp` (arranca Koin), `MainActivity` (`setContent { App() }`),
  manifest, recursos del lanzador y el tema XML de la ventana de arranque.
- **Permisos** (manifest): `POST_NOTIFICATIONS`. Además una `<queries>` para `TTS_SERVICE` (necesaria
  para localizar motores de voz desde Android 11).
- `MainActivity` declara `configChanges="uiMode"` y `windowSoftInputMode="adjustResize"`.
- **Tema de arranque**: la ventana inicial se dibuja desde XML antes de que corra nuestro código, así
  que sigue el modo nocturno **del sistema** (`values/themes.xml`, `values-night/themes.xml`,
  `launch_background`). Para que coincida con el tema elegido en la app, en Android 12+ se llama a
  `setApplicationNightMode` cuando cambia el ajuste.
- `backup_rules.xml` / `data_extraction_rules.xml`: reglas de copia automática de Android (la app
  usa `allowBackup="true"`).
- Release: `app/build.gradle.kts` tiene la optimización (R8) **desactivada** y `keepRules/rules.keep`.
  No hay configuración de firma: añadirla antes de publicar.
- Identidad: `applicationId = com.example.listadelacompra`, `versionCode 1`, `versionName "1.0"`.
  (`com.example` es un placeholder; hay que cambiarlo antes de publicar.)

### Recordatorios en Android
1. `WorkManagerReminderScheduler.schedule()` encola un trabajo **periódico diario** único
   (`purchase_reminders`, política `KEEP`) con retraso inicial hasta las **10:00** siguientes.
2. `ReminderWorker` (`CoroutineWorker` + `KoinComponent`) llama a `TakeDueRemindersUseCase` y muestra
   los resultados con `ReminderNotifier`. Si no hay permiso, **no consume** los recordatorios (los deja
   para otro intento).
3. `ReminderNotifier` crea el canal `purchase_reminders`, una notificación por elemento (id =
   `itemId`) agrupadas, con título "Toca comprar X" y la frecuencia en días ("Sueles comprarlo cada N días").
4. ⚠️ **No renombres ni muevas `ReminderWorker`**: WorkManager guarda su nombre de clase en el trabajo
   ya programado.

### Idioma
`AndroidAppLocaleStore` usa `AppCompatDelegate.setApplicationLocales`, que persiste la elección y
recrea la actividad. Como `App` usa `key(language)`, la UI se recompone igualmente.

## iOS

- `iosApp/` es un proyecto Xcode con SwiftUI mínimo:
  - `iOSApp.swift`: `init() { MainViewControllerKt.startKoin() }`.
  - `ContentView.swift`: `UIViewControllerRepresentable` que devuelve `MainViewControllerKt.MainViewController()`.
- El framework **`Shared`** (estático) se genera desde Gradle (`isStatic = true`, `baseName = "Shared"`).
- `shared/src/iosMain/.../MainViewController.kt` crea `ComposeUIViewController { App(onDarkThemeChange = …) }`.
- Targets: `iosX64`, `iosArm64`, `iosSimulatorArm64`.
- `Config.xcconfig`: `TEAM_ID`, `PRODUCT_BUNDLE_IDENTIFIER` (incluye el team id), versión `1.0`.
- **No hay recordatorios** en iOS (`NoOpReminderScheduler`; los ajustes ocultan la opción gracias a
  `areRemindersSupported = false`). Para implementarlos habría que crear un `ReminderScheduler` real
  (p. ej. `BGTaskScheduler` o notificaciones locales) y flip del flag.
- Locale: `NSLocale.preferredLanguages` sigue a `AppleLanguages`; la recomposición por idioma es
  necesaria porque iOS no recrea la pantalla.

## Cómo añadir algo específico de plataforma

1. Define el contrato en `commonMain`:
   - función/valor simple ⇒ `expect fun`/`expect val`;
   - servicio ⇒ `interface` en `domain` o `data` y regístrala en `platformModule`.
2. Implementa **ambas** plataformas (aunque iOS sea un `NoOp`). Si falta un `actual`, la compilación
   de ese target falla.
3. Si usas un servicio inyectado, añádelo a `extraTypes` de `KoinGraphTest`, que resuelve el grafo
   sin `platformModule`.
4. Comprueba iOS al menos compilando (`./gradlew :shared:compileKotlinIosSimulatorArm64`).
