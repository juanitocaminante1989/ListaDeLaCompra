# Arquitectura

App Kotlin Multiplatform (Android e iOS) con UI en Compose Multiplatform. Todo el código
compartido vive en `shared/`; `app/` e `iosApp/` solo alojan la UI.

Sigue **MVVM + Clean Architecture**, con tres capas en `shared/src/commonMain`:

```
presentation  ──►  domain  ◄──  data
 (Compose, ViewModels)  (modelos, casos de uso, interfaces)  (Room, DataStore, Ktor)
```

## Reglas de dependencia

- **`domain`** no importa nada de `data`, de `presentation` ni de ningún framework (Room, Android,
  Compose). Solo Kotlin, coroutines y kotlinx-datetime.
- **`data`** implementa las interfaces de `domain/repository` (y otros puertos como
  `TransactionRunner` o `ReminderScheduler`).
- **`presentation`** solo habla con casos de uso. Ningún ViewModel ni pantalla usa un repositorio
  o un DAO directamente.
- **`di`** es el único sitio que conoce las implementaciones. Se registran por constructor
  (`singleOf`, `factoryOf`, `viewModelOf`); `KoinGraphTest` falla si falta una dependencia.

## Dónde va cada cosa

- **Reglas de negocio → casos de uso** (o funciones puras de `domain`). Ejemplos: marcar como
  comprado registra una compra; añadir por nombre reutiliza el elemento existente. Si una regla
  toca varias escrituras, el caso de uso las agrupa con `TransactionRunner`.
- **DAOs y repositorios → solo persistencia**: consultas, inserciones y mapeo entre entidades y
  modelos. Sin decisiones de negocio.
- **ViewModels → estado de pantalla**: combinan casos de uso en un `UiState` y traducen eventos de
  la UI. La lógica de presentación que comparten varias pantallas va en una clase pura en
  `presentation/common` (por ejemplo `ItemFilterOptions`).
- **Composables → reciben estado y lambdas.** Solo la pantalla raíz obtiene su ViewModel; los
  hijos nunca lo reciben.
- **La hora** se inyecta como `kotlin.time.Clock`; nadie lee `Clock.System` salvo la DI.
- **Red → `data/remote`**: las fuentes remotas son Open Food Facts (`OpenFoodFactsApi`, valores
  nutricionales), su servicio de precios Open Prices (`OpenPricesApi`) y los catálogos diarios de
  supermercados españoles de EasyCompra-datos (`EasyCompraApi`, JSON en GitHub), con Ktor; el `HttpClient`,
  compartido, está en `di/NetworkModule`. En builds Debug (`BuildMode`, que da cada `platformModule`:
  `FLAG_DEBUGGABLE` en Android, `Platform.isDebugBinary` en iOS) registra cada llamada con sus
  parámetros y la respuesta completa (`debugLogging`; Logcat con la etiqueta `HttpClient`, consola
  de Xcode en iOS). Solo se consulta cuando el usuario lo pide, y
  lo elegido se guarda en Room, así que la app sigue funcionando sin conexión. Única excepción: al
  abrir el detalle de un elemento o de una receta se refresca, desde EasyCompra, lo que el usuario
  enlazó a un producto de EasyCompra (`RefreshStoreProductsUseCase`; catálogos en caché en memoria,
  el índice como mucho una vez por hora).
- **IA en el móvil → `data/ai`**: el asistente de recetas lee un texto libre con un modelo de
  lenguaje que se ejecuta **en el teléfono** (Llamatik, llama.cpp en `commonMain`;
  `LlamaRecipeInterpreter`), así que el texto no sale del móvil y no hay claves. Hay varios modelos
  para elegir en la pantalla del asistente (`RecipeModelFile.ALL`): **Qwen3 4B Instruct 2507**
  (Q4_K_M, ~2,5 GB, móviles de 6 GB o más; el de por defecto), **Qwen3.5 2B** (Q4_K_M, ~1,3 GB,
  más ligero, móviles de 4 GB; a prueba) y **Qwen2.5 7B Instruct** (Q4_K_M,
  ~4,7 GB, más preciso y más lento, móviles de 12 GB). Ninguno va en la app: cada uno se descarga
  una vez a petición del usuario, solo si el móvil tiene la RAM que pide
  (`RecipeModelFile.minDeviceMemoryBytes` frente a `DeviceMemory`, de cada `platformModule`; si no,
  estado `NotEnoughMemory` y la pantalla lo explica). La elección no se guarda: al arrancar se
  elige un modelo descargado que quepa, o si no el primero del catálogo que quepa. Al arrancar también se borra de la
  carpeta todo lo que no sea un modelo del catálogo que el móvil pueda usar. La descarga
  (`DownloadedRecipeModelStore`, con su propio `HttpClient` sin logging, en `di/AiModule`) va a la
  carpeta `ModelDirectory` que da cada `platformModule`, fuera de las copias de seguridad.
  El dominio solo ve `RecipeInterpreter` y `RecipeModelStore`. Es la única parte que necesita
  conexión para empezar (la descarga); después funciona sin red.

## Casos de uso "pasarela"

Muchos casos de uso solo delegan en el repositorio (`GetItemsUseCase`, `SetThemeModeUseCase`…).
**Es intencionado**: la regla de que `presentation` solo habla con casos de uso se aplica sin
excepciones, porque así:

- la frontera es uniforme y no hay que decidir caso a caso;
- cuando una operación gana una regla, se añade en el caso de uso sin tocar el ViewModel.

Si un caso de uso nuevo solo delega, escríbelo igualmente.

## Interfaces pequeñas

Cada interfaz de repositorio cubre una sola responsabilidad (por ejemplo, los ajustes se dividen en
`AppearanceSettings`, `ReminderSettings`, `RecipeSettings` e `InitialData`) y cada caso de uso
depende solo de la que usa. Una misma clase puede implementar varias si comparten almacenamiento.

## Tests

- `commonTest`: casos de uso, lógica pura de `domain`, mappers y ViewModels, con fakes en memoria
  (`domain/usecase/fakes`) y casos de uso reales.
- `androidHostTest`: comprobaciones que necesitan la JVM, como `KoinGraphTest`.

```
./gradlew :shared:testAndroidHostTest
```
