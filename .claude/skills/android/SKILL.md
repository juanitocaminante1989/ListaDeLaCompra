---
name: android
description: Trabajo en la parte específica de Android de la app KMP - módulo :app (Application, MainActivity, manifest, tema de arranque, iconos), código androidMain de :shared (actual de expect, WorkManager y notificaciones de recordatorios, TextToSpeech, pickers SAF, idioma por app), builds, instalación y pruebas en dispositivo. Úsala al tocar algo de Android, compilar/instalar el APK o depurar un fallo que solo pasa en Android.
---

# Android

Regla general: **todo lo posible en `commonMain`**. En Android solo va lo que necesita APIs
nativas. La UI (Compose Multiplatform) es la misma que en iOS.

## Dónde está cada cosa

| Qué | Ruta |
|-----|------|
| App (casi vacía) | `app/src/main/java/com/example/listadelacompra/ListaDelaCompraApp.kt` (arranca Koin: `initKoin { androidLogger(); androidContext(this) }`), `MainActivity.kt` (`setContent { App(...) }`) |
| Manifest / recursos | `app/src/main/AndroidManifest.xml`, `app/src/main/res/` (temas `values`/`values-night`, iconos, `xml/backup_rules.xml`, `data_extraction_rules.xml`) |
| Build de la app | `app/build.gradle.kts` (`applicationId = com.example.listadelacompra`, R8 desactivado, sin firma de release) |
| Código Android compartido | `shared/src/androidMain/kotlin/com/example/listadelacompra/` |
| Koin de plataforma | `.../di/PlatformModule.android.kt` (Room builder con `getDatabasePath`, DataStore, `AndroidAppLocaleStore`, `WorkManagerReminderScheduler`, `ReminderNotifier`, `ModelDirectory` del modelo de recetas en `noBackupFilesDir/models`, `DeviceMemory` con `ActivityManager.MemoryInfo.totalMem`). `minSdk 26` por Llamatik; su AAR trae librerías nativas de llama.cpp para las cuatro ABIs (~50-60 MB cada una) |
| Recordatorios | `.../data/reminder/WorkManagerReminderScheduler.kt`, `ReminderWorker.kt`, `.../presentation/notification/ReminderNotifier.kt` |
| `actual` de UI | `.../presentation/common/FilePickers.android.kt` (SAF `CreateDocument`/`OpenDocument`), `NotificationPermission.android.kt` (`POST_NOTIFICATIONS`, Android 13+), `TextReader.android.kt` (`TextToSpeech`), `TextSharer.android.kt` (chooser de `ACTION_SEND` en `text/plain`) |
| Otros `actual` | `.../data/local/TemporaryFiles.android.kt`, `AndroidAppLocaleStore.kt` |
| Tests JVM | `shared/src/androidHostTest/.../di/KoinGraphTest.kt` (verifica el grafo; tipos de plataforma y argumentos de navegación en `extraTypes`) |

## Puntos delicados

- ⚠️ **No renombres ni muevas `ReminderWorker`**: WorkManager guarda su nombre de clase en el
  trabajo ya programado (`purchase_reminders`, periódico diario, política `KEEP`, ~10:00).
- Si no hay permiso de notificaciones, el worker **no consume** los recordatorios.
- Manifest: `POST_NOTIFICATIONS` y `<queries>` para `TTS_SERVICE` (Android 11+).
  `MainActivity` con `configChanges="uiMode"`, `adjustResize` y `launchMode="singleTask"`, y un
  `intent-filter` `VIEW` (`listadelacompra://compartir`) para abrir lo compartido en formato de la
  app: `MainActivity` pasa `intent.dataString` a `ReceiveSharedLinkUseCase`. Para probarlo:
  `adb shell am start -a android.intent.action.VIEW -d '<enlace>'`.
- Tema de arranque: la ventana inicial sale del XML y sigue el modo **del sistema**; en API 31+
  `MainActivity` llama a `UiModeManager.setApplicationNightMode` para alinearla con el tema elegido.
- Idioma: `AppCompatDelegate.setApplicationLocales` (persiste y recrea la actividad).
- Algo nuevo de plataforma ⇒ contrato en `commonMain` (`expect` o interfaz + Koin) e
  implementación en **Android e iOS** (aunque iOS sea NoOp). Si es servicio inyectado, añadirlo a
  `extraTypes` de `KoinGraphTest`.
- `.idea/` está parcialmente versionado: no commitear cambios locales del IDE.

## Comandos

```bash
./gradlew :app:assembleDebug                  # APK en app/build/outputs/apk/debug/
./gradlew :shared:testAndroidHostTest         # todos los tests (comunes + JVM)
./gradlew :shared:compileAndroidMain          # compilar solo el código compartido para Android
./gradlew :app:installDebug                   # instalar (ver aviso abajo)
```

## Dispositivo

El dispositivo conectado por adb inalámbrico es **el móvil personal del usuario, con datos reales
y en uso**. **Pregunta siempre antes de instalar** (una build nueva migra la BD real) y mantén
cualquier manejo de UI corto; si una captura muestra otra app, para. `adb` no está en el `PATH`
de este equipo: usa `/home/juan/Android/Sdk/platform-tools/adb` (`sdk.dir` de `local.properties`).
