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
| Koin de plataforma | `.../di/PlatformModule.ios.kt` (BD y DataStore en `Documents/`, `IosAppLocaleStore`, `LocalNotificationReminderScheduler`, `ModelDirectory` del modelo de recetas en `Application Support/models` excluido de iCloud, `DeviceMemory` con `NSProcessInfo.physicalMemory`). Destino mínimo iOS 16.6, por Llamatik |
| `actual` de UI | `.../presentation/common/FilePickers.ios.kt` (`UIDocumentPickerViewController`), `NotificationPermission.ios.kt` (`requestAuthorization` de `UNUserNotificationCenter`), `TextReader.ios.kt` (`AVSpeechSynthesizer`), `TextSharer.ios.kt` (`UIActivityViewController`); todos se muestran con `presentOnTop()` de `SystemPresenter.ios.kt` |
| Otros | `.../data/local/IosAppLocaleStore.kt` (`AppleLanguages` en `NSUserDefaults`), `TemporaryFiles.ios.kt` (`NSTemporaryDirectory()`), `.../data/reminder/LocalNotificationReminderScheduler.kt` |
| Gradle | `shared/build.gradle.kts`: targets `iosX64`, `iosArm64`, `iosSimulatorArm64`; framework **estático** `Shared`; `-Xexpect-actual-classes` (por el `expect object AppDatabaseConstructor` de Room) |

## Puntos delicados

- **Recordatorios en iOS**: no hay comprobación diaria como en Android. `LocalNotificationReminderScheduler`
  programa de antemano una notificación local por recordatorio y la reprograma cuando cambian los
  elementos, las compras o los ajustes, o la app vuelve a primer plano. Marca como notificado al
  programar (`ClaimRemindersToNotifyUseCase`), como mucho 60 pendientes, y las muestra también con la
  app abierta (delegado de `UNUserNotificationCenter`). Probar en un iPhone real.
- **Mostrar controladores del sistema** (compartir, selector de archivos): siempre con `presentOnTop()`
  (`SystemPresenter.ios.kt`), que los presenta en una ventana propia transparente por encima de todo y
  la quita al cerrarlos (`closePresentationWindow()`). Compose pone sus hojas y menús en otra ventana
  (nivel 2001, sin controlador) que se vuelve la activa al tocarla; presentar desde la ventana de la
  app justo después de cerrar una hoja fallaba (en iPad no salía nada). En iPad el compartir es un
  popover centrado y sin flecha.
- **Abrir lo compartido**: `Info.plist` registra el esquema `listadelacompra` en `CFBundleURLTypes`;
  `ContentView.swift` pasa la URL de `onOpenURL` a `MainViewControllerKt.receiveSharedLink`, que
  llama a `ReceiveSharedLinkUseCase` con `absoluteString`.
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
