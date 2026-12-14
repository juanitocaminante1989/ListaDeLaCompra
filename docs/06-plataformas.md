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
| Modelo de IA de recetas (`ModelDirectory`) | `platformModule` | `noBackupFilesDir/models` (fuera de Auto Backup) | `Application Support/models`, excluido de iCloud (`NSURLIsExcludedFromBackupKey`) |
| RAM del móvil (`DeviceMemory`) | `platformModule` | `ActivityManager.MemoryInfo.totalMem` | `NSProcessInfo.physicalMemory` |
| Idioma | `AppLocaleStore` | `AndroidAppLocaleStore` (AppCompat per-app locales) | `IosAppLocaleStore` (`AppleLanguages` en `NSUserDefaults`) |
| Programar recordatorios | `ReminderScheduler` | `WorkManagerReminderScheduler` (comprobación diaria) | `LocalNotificationReminderScheduler` (notificaciones locales programadas de antemano) |
| Mostrar notificación | — | `ReminderNotifier`, `ReminderWorker` | La muestra el sistema; `LocalNotificationReminderScheduler` también con la app abierta |
| Permiso de notificaciones | `rememberNotificationPermissionRequester`, `areRemindersSupported` | Pide `POST_NOTIFICATIONS` (Android 13+) | `requestAuthorization` de `UNUserNotificationCenter` |
| Guardar/abrir JSON y SQLite | `rememberJsonFileSaver/Opener`, `rememberDatabaseFileSaver/Opener` | Storage Access Framework (`CreateDocument`/`OpenDocument`) | `UIDocumentPickerViewController` |
| Archivos temporales | `temporaryFilePath`, `deleteFile` | `java.io.tmpdir` (= caché de la app) | `NSTemporaryDirectory()` |
| Leer en voz alta | `rememberTextReader()` → `TextReader` | `TextToSpeech` | `AVSpeechSynthesizer` |
| Leer el texto de una etiqueta (OCR) | `rememberLabelScanner(onText)` | Cámara por `TakePicture` + `FileProvider` (sin permiso `CAMERA`) y ML Kit (`text-recognition`, en el dispositivo) | `UIImagePickerController` (fototeca si no hay cámara) y Apple Vision (`VNRecognizeTextRequest`) |
| Compartir texto | `rememberTextSharer()` | Chooser de `ACTION_SEND` (`text/plain`) | `UIActivityViewController` |
| Compartir en formato de la app | `rememberTextSharer()` con el enlace | Como compartir texto | Como compartir texto |
| Abrir lo compartido | `ReceiveSharedLinkUseCase` | `intent-filter` `VIEW` (`listadelacompra://compartir`) en `MainActivity` (`singleTask`; `onCreate`/`onNewIntent`) | `CFBundleURLTypes` (`listadelacompra`) en `Info.plist`, `onOpenURL` → `MainViewControllerKt.receiveSharedLink` |
| Tema nativo (barra de estado) | `App(onDarkThemeChange)` | `MainActivity.syncLaunchWindowTheme` (`UiModeManager`, API 31+) | `overrideUserInterfaceStyle` en las ventanas |

## Android

- `app/` contiene solo: `ListaDelaCompraApp` (arranca Koin), `MainActivity` (`setContent { App() }`),
  manifest, recursos del lanzador y el tema XML de la ventana de arranque.
- **Permisos** (manifest): `POST_NOTIFICATIONS`. La foto de una etiqueta la hace la app de cámara del
  sistema, así que no se pide `CAMERA`; el `FileProvider` (`file_paths.xml`, caché `label_scans/`) le da el archivo. Además una `<queries>` para `TTS_SERVICE` (necesaria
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
- **Recordatorios en iOS**: iOS no garantiza un trabajo diario en segundo plano, así que
  `LocalNotificationReminderScheduler` programa de antemano una notificación local por recordatorio
  (identificador `purchase_reminder:<clave>`, a las `REMINDER_HOUR` del día que vence; ver
  `reminderTime`). Mientras están activados observa `ObserveUpcomingRemindersUseCase` (elementos,
  compras y nº de compras) y la vuelta a primer plano, y reprograma con `ClaimRemindersToNotifyUseCase`.
  Al desactivarlos quita las pendientes y las libera (`ReleasePendingRemindersUseCase`). Como mucho 60
  pendientes (iOS admite 64); el resto se programa en recálculos posteriores.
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
