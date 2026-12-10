# 4. Dominio y reglas de negocio

Aquí está **lo que la app hace y por qué**, función por función, con el archivo donde vive cada
regla. Si vas a cambiar un comportamiento, casi seguro está en uno de estos casos de uso o funciones
puras (`domain/`), y tiene un test al lado en `commonTest`.

Ruta base de los casos de uso: `shared/src/commonMain/kotlin/com/example/listadelacompra/domain/usecase/`

## Vocabulario mínimo

- **Elemento (`Item`)**: producto del catálogo ("Leche"). Tiene nombre, unidad, categoría opcional,
  supermercados donde se compra y las listas en las que está.
- **Elemento de lista (`ShoppingItem`)**: ese elemento dentro de una lista concreta, con cantidad y
  estado de comprado. Ver [modelo de datos](03-modelo-de-datos.md).
- **Unidades (`ItemUnit`)**: `UNITS`, `GRAMS`, `KILOGRAMS`, `PACKS`. La **cantidad es un entero**.
- **Comida (`MealType`)**: `BREAKFAST`, `LUNCH`, `SNACK`, `DINNER`.

## Listas y elementos

### Añadir un elemento a una lista — `AddShoppingItemUseCase`
- Si el usuario **eligió una sugerencia** (`itemId`), se reutiliza ese elemento.
- Si **escribió el nombre a mano** y existe un elemento con ese nombre (sin distinguir mayúsculas)
  que **aún no está en la lista**, se reutiliza (evita duplicados).
- Si no, se crea uno nuevo (sin listas ni supermercados todavía).
- En cualquier caso el elemento toma el nombre, unidad y categoría indicados; si ya estaba en la
  lista conserva su cantidad. Todo en una transacción.

### Comprado es compartido entre listas — `ToggleShoppingItemCheckedUseCase`, `SetAllShoppingItemsCheckedUseCase`
Como un elemento es el mismo en todas sus listas, **estar comprado es una propiedad del elemento**:
- **Marcar** como comprado: se registra una `Purchase` **solo** si el elemento no estaba ya comprado en
  alguna lista (marcarlo dos veces no duplica). Después se marca en esa lista.
- **Desmarcar**: se desmarca **en todas las listas** (`setUnboughtInAllLists`). El historial de
  compras **no se borra**.
- "Marcar/desmarcar todo" aplica lo mismo a cada elemento de la lista.
- La UI refleja esto en listados con `withSharedBoughtState` (`domain/item/SharedBoughtState.kt`):
  un elemento cuenta como comprado si lo está en cualquier lista.

### Otras operaciones
| Caso de uso | Regla |
|-------------|-------|
| `CreateItemUseCase` | Recorta el nombre; crea con cantidad 1 en cada lista dada. |
| `SetItemListsUseCase` | Deja el elemento en **exactamente** esas listas (entra en las nuevas con 1 unidad, pendiente; sale de las demás). |
| `AddItemsToListUseCase` | Añade varios (id → cantidad); ignora cantidades ≤ 0; los que ya están no se tocan. |
| `RemoveShoppingItemUseCase` | Saca de la lista sin borrar el elemento. |
| `DeleteItemUseCase` | Borra el elemento de todas partes. |
| `UpdateShoppingItemUseCase` | Cambia nombre/unidad/categoría (globales) y cantidad (de esa lista). |
| `DeletePurchaseUseCase` | Borra un registro del historial. |
| Listas, categorías, supermercados | CRUD con `trim()` del nombre. Las categorías tienen nombre único (índice). |

### Precio total de lo pendiente — `domain/price/ListPrice.kt`
La barra inferior del detalle de lista muestra lo que se estima que cuesta lo **pendiente**
(`pendingTotal`: todos los no comprados, **sin** búsqueda ni filtros). Se recalcula solo al
añadir, quitar o marcar elementos y al cambiar un precio.
- Precio de un elemento (`estimatedPrice`), con sus precios en sus supermercados
  (`Item.supermarketPrices`): si algún tamaño se repite, la media de los precios de ese tamaño; si
  no se repite ninguno, la media de todos. Tamaños a ±2 % cuentan como el mismo (EasyCompra redondea
  los gramos); los precios sin tamaño son un tamaño más. Si se repiten varios, gana el que más se
  repite y, si empatan, el más pequeño (un tamaño conocido gana a "sin tamaño").
- Coste en la lista (`costOf`): unidades o paquetes → precio × cantidad; gramos o kg → precio por
  kilo de los precios usados × cantidad, o un paquete si no tienen tamaño.
- Los elementos sin ningún precio no suman; se cuentan aparte y la barra dice cuántos son.
- Precios en cada fila (detalle de lista y pantalla Elementos, `orderedPrices`): se ve el
  primero y un botón despliega el resto con tamaño y €/kg. Orden: los del súper filtrado primero,
  luego el paquete más barato, y por nombre del súper si empatan. Es el precio del paquete, sin
  multiplicar por la cantidad, así que no tiene por qué coincidir con lo que el elemento suma al total.

## Lista destacada / fijada
`SetPinnedListIdUseCase` / `GetPinnedListIdUseCase`: el usuario puede **fijar** una lista. En la
pantalla de listas (`ShoppingListsUiState.featured`) se muestra grande la fijada (aunque no tenga
nada pendiente) o, si no hay, la primera con elementos pendientes. El id fijado puede apuntar a una
lista ya borrada; entonces simplemente no coincide con ninguna.

## Recetas

### Guardar una receta — `SaveRecipeUseCase`
- Recorta textos; descarta ingredientes sin nombre o con cantidad ≤ 0; `prepMinutes` ≤ 0 → `null`;
  `servings` se ajusta entre 1 y `MAX_SERVINGS` (99).
- Cada ingrediente (`RecipeIngredientInput`) se resuelve a un elemento:
  - con `itemId` → ese; sin él → el elemento con ese nombre si existe; si no, **se crea** con la
    unidad, categoría y supermercados indicados.
  - Un elemento existente conserva su categoría y supermercados; **solo toma la unidad** del
    ingrediente (la cantidad va en esa unidad).
- Dos ingredientes que acaban siendo el mismo elemento: gana el último.
- **Receta nueva** (`id == 0`) ⇒ además se crea **su lista de la compra** (`CreateRecipeListUseCase`).

### Lista de la receta — `CreateRecipeListUseCase`
Crea una lista con el nombre de la receta, añade sus ingredientes y la enlaza (`recipe_lists`). Los
ingredientes que **ya estén comprados en otra lista entran marcados** como comprados, **sin registrar
nueva compra** (ya se registró cuando se compraron).

### Qué falta para una receta/dieta — `domain/recipe/RecipeNeeds.kt`
Se compara con una **lista de referencia** (`ingredientStatus`):

| Estado (`IngredientStatus`) | Significado |
|-----------------------------|-------------|
| `MISSING`  | No está en la lista de referencia: hay que añadirlo. |
| `IN_LIST`  | Está en la lista pero sin comprar. |
| `BOUGHT`   | Está en la lista y comprado. |

- **Lista de referencia** (`referenceList`): la elegida por el usuario si aún existe; si no, la más
  reciente (primera de la lista); `null` si no hay listas. Se guarda con `SetReferenceListIdUseCase`.
- `ingredientNeeds(entries, recipes, listItems)`: para las recetas planificadas suma las cantidades
  por elemento (una receta planificada dos veces cuenta dos veces), indica de qué recetas y fechas
  viene cada necesidad, y las ordena por nombre.

### Personas de una receta — `domain/recipe/RecipeServings.kt`
Cada receta guarda para cuántas personas son sus cantidades (`Recipe.servings`, 2 por defecto). En
el detalle, un selector − / + (o escribiendo el número) recalcula para otras personas, sin guardarlo:

- Cantidades: `scaledQuantity(cantidad, de, a)`, mostradas con hasta un decimal (`formatQuantity`).
- «Añadir a la lista», marcar un ingrediente que falta y «Crear lista» usan la cantidad recalculada
  **redondeada hacia arriba** y nunca menor que 1 (`quantityToBuy`): las listas guardan enteros.
- Valor nutricional: `RecipeNutrition.forServings` multiplica **todo** (total y desglose, unidades y
  paquetes incluidos) por personas elegidas / personas de la receta. La regla de los 100 g por
  unidad se aplica a la receta tal como está escrita.
- Compartir (texto o enlace) usa las cantidades guardadas e indica para cuántas personas son.

### Valor nutricional de una receta — `domain/recipe/RecipeNutrition.kt`
`recipeNutrition(ingredients, items)` suma los valores de los ingredientes (por 100 g, de Open Food
Facts) para la receta entera:

- Cada ingrediente usa el **producto general** de su elemento; si no tiene, el de uno de sus
  supermercados (el de id más bajo, para que no cambie). Sin producto, **no suma** y se cuenta en
  `withoutValues`.
- Gramos y kilogramos escalan por su peso. **Unidades y paquetes cuentan como 100 g** por
  ingrediente, sea cual sea la cantidad (3 huevos = 100 g); se cuentan en `estimated`.
- Cada valor del total es `null` si ningún ingrediente lo da. Los valores por 100 ml de las bebidas
  se suman como si fueran 100 g.
- El detalle de receta lo muestra en barras (todos los valores en g, la energía aparte) o en tarta
  (solo grasas, hidratos, proteínas y fibra, que no se solapan) y avisa de los estimados y los que no
  suman.
- `byIngredient` guarda lo que aporta cada ingrediente con valores (`IngredientNutrition`, en el
  orden de la receta). El botón «Desglosar por ingrediente» reparte un valor cada vez (energía
  incluida) entre los ingredientes: en barras, de mayor a menor; en tarta, un color por ingrediente
  (`presentation/recipedetail/NutrientBreakdown.kt`). Con más de 8 ingredientes, los 7 que más
  aportan van aparte y el resto se junta en «Otros». Los estimados se marcan con «≈».

## Dieta semanal

La semana va de **lunes a domingo** (`Week.kt`: `startOfWeek`, `weekDays`, `endOfWeek`).

| Caso de uso | Regla |
|-------------|-------|
| `GetMealPlanUseCase(weekStart)` | Entradas de esa semana (puntuales + repeticiones expandidas por `mealPlanBetween`). |
| `AddToMealPlanUseCase` | Planifica varias recetas en un día/comida; con `repeatWeekly` crea una repetición semanal desde ese día. Lo ya planificado no se duplica. |
| `RemoveFromMealPlanUseCase` | Quita **una** entrada. Si era una repetición, se **omite ese día** (fila en `skips`); la repetición sigue. |
| `StopRecurringMealUseCase(recurringId, from)` | Deja de repetir desde `from`: si empezó antes, se pone `endDate = from − 1 día`; si aún no había empezado (`from <= start`), se borra entera. |
| `GetUpcomingPlanUseCase(recipeId, from)` | Cuántos días puntuales y si hay repetición activa desde `from` (`UpcomingPlan`). |
| `RemoveRecipeFromMealPlanUseCase(recipeId, from)` | Quita la receta de la dieta **desde `from` inclusive** (borra días puntuales y detiene repeticiones); lo anterior se conserva. Se usa al editar una receta y el usuario acepta quitarla. |

## Recordatorios de compra

Objetivo: avisar de que "toca volver a comprar X" a partir del historial.

### Cálculo — `purchaseReminders` (`domain/reminder/PurchaseReminders.kt`)
Para cada elemento, con sus últimas `purchaseCount` compras (entre **2 y 50**, por defecto **5**):

```
intervalo = (última_compra − compra_más_antigua_considerada) / (n − 1)
vence_el  = última_compra + intervalo
```

Sin recordatorio si hay menos de 2 compras o si el intervalo es ≤ 0 (todas en el mismo instante).

### Aviso — `TakeDueRemindersUseCase`
Devuelve los recordatorios **vencidos y aún no notificados**, y los marca como notificados. La clave
de "ya notificado" es `"itemId:lastPurchaseAt"`: **se notifica una vez por compra**; una compra nueva
genera clave nueva. Solo se conservan las claves de las compras vigentes (limpieza). Si los
recordatorios están desactivados, devuelve vacío.

### Elementos sin notificar — `ObserveMutedReminderItemsUseCase`, `SetItemNotifiedUseCase`, `NotifyAllItemsUseCase`
Cada elemento se notifica salvo que el usuario lo desactive («Notificar» en el menú ⋮ de la fila del
detalle de lista, solo visible con los recordatorios activados). La marca es del **elemento**, no de
la lista: vale en todas. Se guarda en DataStore (`muted_reminder_items`, ids), así que **no entra en
las copias de seguridad** y, por decisión del usuario, importar una copia no la toca: tras importar,
el usuario activa o desactiva los elementos a mano (o usa «Notificar todos los elementos»);
`DeleteItemUseCase` quita el id al borrar el elemento y
`ObserveMutedReminderItemsUseCase` ignora ids de elementos que ya no existen. El filtro se aplica
**solo al notificar** (`TakeDueRemindersUseCase` y `ClaimRemindersToNotifyUseCase`), no en
`ObserveUpcomingRemindersUseCase`: «Por reponer» y la previsión del detalle siguen mostrándolos. Un
recordatorio ya mostrado conserva su marca, así que reactivar el elemento no lo repite. En Ajustes,
«Notificar todos los elementos» (solo con recordatorios activados y algún elemento desactivado)
los reactiva todos; no hay acción inversa: no notificar ninguno es desactivar los recordatorios.

### Programación — `SyncReminderScheduleUseCase`
Al arrancar, alinea el planificador con el ajuste guardado (programa o cancela). Así sigue funcionando
tras restaurar datos del dispositivo.

### iOS — `ObserveUpcomingRemindersUseCase`, `ClaimRemindersToNotifyUseCase`, `ReleasePendingRemindersUseCase`
iOS no comprueba a diario: las notificaciones se entregan al sistema de antemano, para la primera
`REMINDER_HOUR` (10:00) desde que vencen (`reminderTime`). La regla "una vez por compra" se mantiene
marcando la clave como notificada **al programarla**. Las que siguen pendientes se vuelven a programar
en cada recálculo (por si cambian los datos) y, si dejan de estarlo sin mostrarse (compra nueva,
límite de 64, recordatorios desactivados), pierden la marca.

### Pantalla de detalle — `GetItemReminderUseCase` + `ItemForecast`
Calcula el recordatorio de un elemento **aunque las notificaciones estén desactivadas**, y la UI lo
muestra como previsión (`itemForecast`: días restantes —redondeo hacia arriba mientras es futuro—,
intervalo en días y fracción transcurrida 0..1).

### Por reponer — `GetRestockItemsUseCase`
Los `RESTOCK_LIMIT` (10) primeros de `ObserveUpcomingRemindersUseCase` (los vencidos primero, sin
mirar si las notificaciones están activadas), cada uno con las listas donde sigue **pendiente**
(`RestockItem.pendingListIds`). No los quita aunque ya estén en una lista: la pantalla lo señala.
Los **marcados como comprados en alguna lista** (estado compartido, `boughtItemIds`) van detrás de
los demás mientras sigan marcados (`RestockItem.isBought`), antes de tomar los 10, así que solo
salen si quedan huecos; la pantalla los muestra como "Comprado" y **nunca como "Atrasado"**. Los
recordatorios no los distinguen: pueden avisar de un elemento que "Por reponer" da por comprado.

## Compartir en formato de la app — `domain/usecase/share/`
Además del texto, una lista (solo lo **pendiente**, como el texto) o una receta se comparten como un
enlace `listadelacompra://compartir?d=<base64url>` que abre la app. El contenido va **dentro del
enlace** (no hay servidor): JSON `SharedContentData`, con `app` y `version`; **sin ids**: nombres,
cantidad, unidad y nombre de categoría. `ShareListUseCase` / `ShareRecipeUseCase` lo generan y se
envía como texto (nombre + enlace). Muchas apps de mensajería (WhatsApp, Telegram) no hacen pulsable
un esquema propio.

Al abrirlo con la app, `ReceiveSharedLinkUseCase` lo deja pendiente (en memoria) y la app muestra
`Screen.ReceivedShare`. Al añadirlo **no se borra nada** (no es la importación de copias):
- `AddSharedListUseCase`: a una lista nueva con su nombre o a una existente. Cada elemento reutiliza
  el del mismo nombre (sin mayúsculas), que **conserva su categoría** y solo toma la unidad; si no
  existe se crea en la categoría con ese nombre (se crea si falta). Lo que ya está en la lista se
  queda como estaba.
- `SaveSharedRecipeUseCase`: receta **nueva** con `SaveRecipeUseCase` (crea su lista), mismas reglas
  para los elementos. No se toca la dieta.

## Datos iniciales — `LoadInitialDataUseCase`
Una sola vez por instalación y solo si no hay datos: importa `initial_data.json`. Si el archivo está
corrupto no impide arrancar (se reintenta el siguiente arranque). Detalle en
[datos y ajustes](07-datos-y-ajustes.md#datos-iniciales).

## Casos de uso "pasarela"
Muchos solo delegan (`GetItemsUseCase`, `SetThemeModeUseCase`…). Es **intencionado** — ver
[ARCHITECTURE.md](../ARCHITECTURE.md#casos-de-uso-pasarela). Si necesitas uno nuevo que solo delega,
créalo igualmente.

## Lógica de presentación con reglas propias (no es dominio)
Viven en `presentation/` porque dependen de cómo se muestra:

| Archivo | Qué hace |
|---------|----------|
| `common/ItemFilterOptions.kt` | Filtros por categoría/supermercado compartidos por el detalle de lista y la pantalla de elementos. Una categoría borrada cuenta como "sin categoría"; un supermercado borrado se ignora; un elemento en varios supermercados pasa si **alguno** está seleccionado; opciones sin elementos se olvidan. |
| `recipedetail/NutrientBreakdown.kt` | Reparte un valor nutricional entre los ingredientes: barras de mayor a menor; tarta de hasta 8 porciones en el orden de la receta, con color fijo por ingrediente si caben y, si no, los 7 mayores más «Otros». |
| `recipedetail/CookingSteps.kt` | Divide el texto libre de preparación en pasos (quita números/viñetas, admite "1. … 2. …" en una sola línea) y detecta qué ingredientes menciona cada paso (ignora acentos, mayúsculas y plural simple). |
| `itemdetail/ItemForecast.kt` | Ver arriba. |
| `lists/ShoppingListsUiState.kt` | Resumen por lista, pendientes (máx. 5 en la vista previa; hoja inferior si hay más), lista destacada. |
| `recipes/RecipesViewModel.kt` (`featuredMeal`) | Qué comida del día se destaca en la pantalla de recetas según la hora y lo planificado hoy. |
