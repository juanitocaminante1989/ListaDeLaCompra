# 9. Glosario y problemas conocidos

## Glosario

El código está en inglés y la UI/commits en español. Equivalencias:

| Término (UI) | En el código | Significado |
|--------------|--------------|-------------|
| Lista | `ShoppingList`, `shopping_lists` | Una lista de la compra. |
| Elemento / producto | `Item`, tabla `products` | Producto del catálogo; puede estar en varias listas. |
| Elemento de lista | `ShoppingItem`, `list_items` | Un elemento dentro de una lista (cantidad + comprado). |
| Comprado / marcado | `isChecked` | Estado "comprado". Es **compartido** entre todas las listas del elemento. |
| Pendiente | `!isChecked` | Aún por comprar. |
| Compra (histórico) | `Purchase`, `purchases` | Registro de cuándo un elemento pasó a comprado. |
| Categoría | `Category` | Agrupa elementos (Frutas, Lácteos…). Nombre único. |
| Supermercado | `Supermarket` | Dónde se compra un elemento (relación N:M). |
| Receta | `Recipe` | Ingredientes + preparación + tiempo. |
| Ingrediente | `RecipeIngredient` | Un elemento con la cantidad que la receta necesita. |
| Lista de la receta | `recipe_lists` | Lista de la compra generada al crear una receta. |
| Dieta / plan | `MealPlanEntry`, `meal_plan` | Recetas planificadas por día y comida. |
| Repetición semanal | `RecurringMeal` | Una receta que se repite cada semana el mismo día/comida. |
| Omisión | `meal_plan_recurring_skips` | Un día concreto en el que una repetición no ocurre. |
| Lista de referencia | `referenceList`, `reference_list_id` | Lista con la que se comparan los ingredientes para saber qué falta. |
| Fijar lista | `pinnedListId` | Lista siempre destacada en la pantalla de listas. |
| Faltan / en lista / comprado | `IngredientStatus` | `MISSING` / `IN_LIST` / `BOUGHT`. |
| Recordatorio | `PurchaseReminder` | "Toca volver a comprar X", calculado del histórico. |
| Por reponer | `RestockItem`, `RestockScreen` | Los 10 elementos que antes toca volver a comprar (no confundir con *pendiente*). |
| Datos iniciales | `initial_data.json` | Datos de ejemplo de una instalación nueva. |
| Caso de uso | `*UseCase` | Operación de negocio; la única puerta de la UI hacia los datos. |
| Pasarela | — | Caso de uso que solo delega en el repositorio (intencionado). |
| Dock / barra flotante | `FloatingDock` | Barra inferior de pestañas con botón central de crear. |
| Hoja / sheet | `AppSheet`, `*Sheet` | Panel inferior modal (crear/editar). |

## Convenciones de nombres

- `GetXUseCase` devuelve `Flow`; `Set/Create/Update/Delete/Add/Remove…UseCase` son `suspend`.
- `XRepositoryImpl` implementa `XRepository`; `XDao`; `XEntity`; `XMapper.kt` (funciones de extensión
  `toDomain()`/`toEntity()`/`toBackup()`).
- Estados de pantalla: `XUiState`; ViewModel: `XViewModel`; composable raíz: `XScreen`.
- Paquetes por funcionalidad dentro de cada capa (`.../usecase/recipe`, `.../presentation/recipedetail`).

---

## Problemas conocidos y deudas

Cosas detectadas leyendo el código y el repositorio. Conviene tenerlas presentes; las marcadas con ⚠️
son errores probables o riesgos reales.

### ⚠️ La importación de archivo SQLite no incluye `recipe_lists`
`DatabaseFileRepositoryImpl.TABLES` (usada por `importDatabase`) no contiene `recipe_lists`, a
diferencia de `BackupDao`/`BackupData`, que sí la cubren. Por lectura del código, al importar un
archivo SQLite se borran `recipes` y `shopping_lists` (con `ON DELETE CASCADE` hacia `recipe_lists`) y
el vínculo receta↔lista **no se vuelve a copiar**, por lo que las recetas perderían su "lista de la
receta". Solución probable: añadir `"recipe_lists"` a `TABLES` después de `recipes` y `shopping_lists`,
y comprobarlo con una importación real. *(No verificado en ejecución.)*

### ⚠️ `.kotlin/` está versionado
`.gitignore` incluye `.kotlin`, pero ~189 archivos de `.kotlin/metadata/...` ya estaban commiteados, así
que Git los sigue rastreando y cambian al actualizar dependencias. Conviene
`git rm -r --cached .kotlin` en un commit aparte.

### `.claude/worktrees/redisenio-detalle` es un submódulo/gitlink huérfano
Aparece en el índice como gitlink (modo `160000`) sin `.gitmodules`. Es un residuo de una *worktree* de
Claude Code (existe la rama remota `worktree-redisenio-detalle`). No forma parte del producto.

### `.idea/` parcialmente versionado
Algunos archivos de `.idea/` están en git y cambian por configuración local del IDE (p. ej.
`.idea/artifacts/shared.xml`). Evita commitearlos si el cambio no es intencionado.

### Identidad y publicación sin preparar
- `applicationId`/bundle id en `com.example.listadelacompra…` (placeholder), `versionCode 1`.
- No hay `signingConfig` de release; en release la optimización está desactivada
  (`optimization { enable = false }`).
- `TEAM_ID` de Apple en `Config.xcconfig` es el de quien creó el proyecto: cada desarrollador debe
  poner el suyo.

### Funcionalidad pendiente
- **Sin tests de UI** ni de DAOs contra SQLite real; `ExampleInstrumentedTest` es la plantilla de
  Android Studio.
- **Cantidades enteras** (`Int`): no se pueden expresar 0,5 kg; se resuelve cambiando de unidad
  (`GRAMS`).
- **Datos iniciales en español** aunque la app esté en inglés.
- Idiomas soportados: solo español e inglés; el resto cae a español.
- Los **ajustes** (tema, paleta, recordatorios…) no forman parte de las copias de seguridad.

### Cosas que parecen errores y no lo son
- Casos de uso que solo delegan: intencionado (ver `ARCHITECTURE.md`).
- `ThemeMode` solo tiene `LIGHT`/`DARK` y arranca **oscuro**: no sigue al sistema a propósito; la
  ventana de arranque de Android sí sigue al sistema hasta que la app refleja el modo elegido.
- El mismo elemento aparece "comprado" en todas sus listas al marcarlo en una: es la regla de dominio.
- Desmarcar no borra el historial de compras.
- El nombre de tipografía en el historial de git ("Roboto") ya no aplica: hoy es **Manrope**.
- Los números de versión de Compose/Room en `.kotlin/metadata` pueden no coincidir con
  `libs.versions.toml`; manda `libs.versions.toml`.

## Dónde preguntar / seguir leyendo

- Reglas de arquitectura: [`ARCHITECTURE.md`](../ARCHITECTURE.md).
- Historial de decisiones: `git log --first-parent dev` (cada rama `feature/*` documenta una
  funcionalidad completa; los mensajes de commit explican el porqué).
- Esquemas históricos de la BD: `shared/schemas/…/N.json`.
- Tests: son la mejor documentación ejecutable de las reglas (ver
  [reglas de negocio](04-dominio-y-reglas.md)).
