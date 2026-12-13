# 1. Primeros pasos

Cómo pasar de un `git clone` a la app funcionando y los tests en verde.

## Requisitos

| Herramienta        | Detalle                                                                                  |
|--------------------|------------------------------------------------------------------------------------------|
| **Android Studio** | Una versión reciente que soporte AGP 9.4 y Kotlin 2.4. Instala el plugin **Kotlin Multiplatform**. |
| **JDK**            | El daemon de Gradle pide **JDK 25** (`gradle/gradle-daemon-jvm.properties`). El plugin *foojay* (`settings.gradle.kts`) lo **descarga solo** si no lo tienes. El bytecode generado es Java 11. |
| **Android SDK**    | `compileSdk 37` / `targetSdk 37` / `minSdk 26` (lo exige Llamatik, el modelo de recetas en el móvil). Android Studio lo ofrece al sincronizar. |
| **Xcode** (solo para iOS) | Necesita un Mac. En Linux/Windows el código de iOS solo se *compila* (ver más abajo). |
| **Git**            | —                                                                                        |

No hay que instalar Gradle: usa siempre el wrapper (`./gradlew`, Gradle 9.6.0).

## Poner en marcha (Android)

1. Clona y abre la carpeta raíz en Android Studio.
2. Android Studio crea `local.properties` con `sdk.dir=...` (está en `.gitignore`; si compilas
   desde terminal sin IDE, créalo a mano con la ruta de tu SDK).
3. Espera a la sincronización de Gradle (la primera vez descarga dependencias y quizá el JDK 25).
4. Ejecuta la configuración **`app`** en un emulador o dispositivo (API 26+).

Desde terminal:

```bash
./gradlew :app:assembleDebug     # genera el APK en app/build/outputs/apk/debug/
./gradlew :app:installDebug      # lo instala en el dispositivo/emulador conectado
```

En la **primera ejecución** la app se rellena con datos de ejemplo (lista, categorías, elementos,
recetas…) desde `shared/src/commonMain/composeResources/files/initial_data.json`. Ver
[datos iniciales](07-datos-y-ajustes.md#datos-iniciales).

## Poner en marcha (iOS)

Requiere macOS con Xcode.

1. Abre `iosApp/iosApp.xcodeproj`.
2. En `iosApp/Configuration/Config.xcconfig` pon **tu** `TEAM_ID` (Apple Developer) si vas a usar un
   dispositivo real; en simulador no hace falta. El `PRODUCT_BUNDLE_IDENTIFIER` incluye el team id.
3. Ejecuta el esquema `iosApp`. Xcode compila el framework estático `Shared` (Kotlin/Native) con
   Gradle y lo enlaza.

Desde Linux/Windows `kotlin.native.enableKlibsCrossCompilation=true` (en `gradle.properties`)
permite compilar —no enlazar— las fuentes de iOS, útil para comprobar que el código común y
`iosMain` compilan antes de subir cambios.

> **Recordatorios en iOS**: funcionan con notificaciones locales programadas de antemano, no con una
> comprobación diaria como en Android. Ver [plataformas](06-plataformas.md).

## Tests

```bash
./gradlew :shared:testAndroidHostTest     # todos los tests (comunes + los de JVM como KoinGraphTest)
```

- `shared/src/commonTest` — 30 clases de test y ≈ 120 tests: casos de uso, lógica pura de dominio,
  mappers y ViewModels, con *fakes* en memoria (`domain/usecase/fakes`).
- `shared/src/androidHostTest` — `KoinGraphTest`: verifica que **todas las dependencias del grafo
  de Koin se pueden resolver**. Si añades una dependencia nueva y olvidas registrarla, falla aquí.
- `app/src/androidTest` — solo el test instrumentado de plantilla (`ExampleInstrumentedTest`); no hay
  tests de UI.

Ejecutar una clase concreta:

```bash
./gradlew :shared:testAndroidHostTest --tests "com.example.listadelacompra.domain.usecase.ShoppingItemUseCasesTest"
```

## Comandos útiles

| Comando                                              | Para qué                                                       |
|------------------------------------------------------|----------------------------------------------------------------|
| `./gradlew :shared:kspAndroid`                       | Regenerar el código de Room (DAOs, esquema) para Android       |
| `./gradlew :shared:compileKotlinIosSimulatorArm64`   | Comprobar que el código de iOS compila (también desde Linux)   |
| `./gradlew clean`                                    | Limpiar compilaciones                                          |
| `./gradlew --stop`                                   | Parar el daemon (útil si cambias de JDK)                       |

Configuration cache está activada (`org.gradle.configuration-cache=true`). Si ves errores raros tras
cambiar scripts de build, prueba con `--no-configuration-cache` o `clean`.

## Problemas frecuentes

| Síntoma                                                        | Causa / solución |
|----------------------------------------------------------------|------------------|
| `SDK location not found`                                       | Falta `local.properties` con `sdk.dir`. |
| Falla al resolver el toolchain JDK 25                          | Necesita red la primera vez (foojay) o instala un JDK 25 a mano. |
| Error de Room: *"Schema … changed but version not updated"* / *"Migration didn't properly handle"* | Cambiaste una entidad sin subir `version` y añadir migración. Ver [guía](08-guia-de-contribucion.md#cambiar-el-esquema-de-la-base-de-datos). |
| `KoinGraphTest` falla con `NoDefinitionFoundException`         | Dependencia nueva sin registrar en `di/`. |
| Recursos (`Res.string.x`) no se encuentran                     | Se generan al compilar; sincroniza Gradle. El paquete es `com.example.listadelacompra.resources`. |
| Carpeta `.kotlin/` aparece modificada en git                   | Ver [problemas conocidos](09-glosario-y-problemas-conocidos.md). |
