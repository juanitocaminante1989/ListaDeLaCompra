---
name: ios
description: Trabajo en la parte específica de iOS de la app KMP - proyecto Xcode iosApp (SwiftUI que aloja Compose), código iosMain de :shared (actual de expect, MainViewController, AVSpeechSynthesizer, UIDocumentPicker, idioma), framework Shared, targets iOS y su compilación. Úsala al tocar algo de iOS, añadir un actual para iOS o depurar un fallo que solo pasa en iOS.
---

# iOS

La UI es la misma Compose Multiplatform que Android; iOS solo aporta el arranque nativo y los
`actual` que necesitan APIs de Apple.

## Dónde está cada cosa

| Qué | Ruta |
|-----|------|
| App SwiftUI | `iosApp/iosApp/iOSApp.swift` (`init() { MainViewControllerKt.startKoin() }`), `ContentView.swift` (`UIViewControllerRepresentable` que devuelve `MainViewControllerKt.MainViewController()`, con `.ignoresSafeArea()`) |
| Proyecto | `iosApp/iosApp.xcodeproj`, `iosApp/iosApp/Info.plist`, `Assets.xcassets` |
| Configuración | `iosApp/Configuration/Config.xcconfig` (`TEAM_ID`, `PRODUCT_BUNDLE_IDENTIFIER = com.example.listadelacompra.ios$(TEAM_ID)`, versión 1.0). Cada desarrollador pone su `TEAM_ID`. |
| Entrada Compose | `shared/src/iosMain/kotlin/com/example/listadelacompra/MainViewController.kt` (`ComposeUIViewController { App(onDarkThemeChange = …) }`, ajusta `overrideUserInterfaceStyle`) |
| Koin de plataforma | `.../di/PlatformModule.ios.kt` (BD y DataStore en `Documents/`, `IosAppLocaleStore`, `NoOpReminderScheduler`) |
| `actual` de UI | `.../presentation/common/FilePickers.ios.kt` (`UIDocumentPickerViewController`), `NotificationPermission.ios.kt` (`areRemindersSupported = false`), `TextReader.ios.kt` (`AVSpeechSynthesizer`), `TextSharer.ios.kt` (`UIActivityViewController`; usa `topViewController()` de `FilePickers.ios.kt`) |
| Otros | `.../data/local/IosAppLocaleStore.kt` (`AppleLanguages` en `NSUserDefaults`), `TemporaryFiles.ios.kt` (`NSTemporaryDirectory()`), `.../data/reminder/NoOpReminderScheduler.kt` |
| Gradle | `shared/build.gradle.kts`: targets `iosX64`, `iosArm64`, `iosSimulatorArm64`; framework **estático** `Shared`; `-Xexpect-actual-classes` (por el `expect object AppDatabaseConstructor` de Room) |

## Puntos delicados

- **Sin recordatorios en iOS**: `NoOpReminderScheduler` y la sección de notificaciones se oculta
  con `areRemindersSupported = false`. Implementarlos = `ReminderScheduler` real (p. ej.
  notificaciones locales / `BGTaskScheduler`), registrarlo en `PlatformModule.ios.kt` y cambiar el flag.
- Idioma: iOS no recrea la pantalla al cambiarlo; funciona porque `App()` recompone con
  `key(language)`. `NSLocale.preferredLanguages` sigue a `AppleLanguages`.
- Todo `expect` nuevo en `commonMain` necesita su `actual` en `iosMain`, o falla la compilación de
  los targets iOS (aunque Android compile).
- Código Swift mínimo: la lógica va en Kotlin (`commonMain`), no en Swift.
- APIs de Apple desde Kotlin/Native: `platform.UIKit.*`, `platform.Foundation.*`,
  `platform.AVFAudio.*`; muchas exigen `@OptIn(ExperimentalForeignApi::class)`.

## Compilar

```bash
./gradlew :shared:compileKotlinIosSimulatorArm64   # comprobar que iosMain/commonMain compilan para iOS
```

⚠️ Los targets Kotlin/Native de iOS **solo compilan en macOS** (con Xcode). Este equipo es Linux:
ahí esas tareas se omiten o fallan, así que no puedes validar iOS localmente. En ese caso, revisa a
mano que cada `expect` nuevo tenga su `actual` en `iosMain` con la misma firma, y avisa al usuario
de que la compilación iOS queda sin verificar. La app iOS se ejecuta abriendo
`iosApp/iosApp.xcodeproj` en Xcode (el build de Xcode invoca a Gradle para generar `Shared`).
