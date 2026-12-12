---
name: registros-y-reposicion
description: Trabajo en las pantallas Registros de compra y Por reponer (ambas desde el menú lateral) - historial de compras por elemento, borrar compras, previsión de próxima compra, elementos a punto de acabarse, orden de cada pantalla y su relación con los recordatorios. Úsala al crear, cambiar, depurar o testear cualquier cosa de estas dos pantallas o del cálculo de "cuándo toca comprar".
---

# Registros de compra y Por reponer

Dos pantallas del **menú lateral** (`AppDrawerContent`: `onRestockClick`, `onPurchaseRecordsClick`)
que salen del mismo dato: la tabla `purchases` (ver skill `elementos` para cómo se registra una
compra y `ajustes` para los recordatorios).

Ruta base: `S = shared/src/commonMain/kotlin/com/example/listadelacompra`

| Pantalla | Ruta (`Screen`) | Qué enseña |
|----------|-----------------|------------|
| Registros de compra | `PurchaseRecords` | Cada elemento comprado alguna vez, con nº de compras y última fecha |
| Compras de un elemento | `ItemPurchases(itemId)` | Todas las compras de ese elemento, recientes primero; borrar una o todas |
| Por reponer | `Restock` | Hasta 10 elementos que tocan pronto, con días restantes y listas donde ya están pendientes |

## Mapa de ficheros

| Qué | Fichero |
|-----|---------|
| Registros | `S/presentation/purchases/PurchaseRecordsScreen.kt`, `PurchaseRecordsViewModel.kt` (`ItemPurchasesSummary`, `PurchaseRecordsSort`: nombre A–Z/Z–A, más/menos compras, desempate por nombre) |
| Compras de un elemento | `S/presentation/purchases/ItemPurchasesScreen.kt`, `ItemPurchasesViewModel.kt` (recibe `itemId` como parámetro **nombrado** en `ViewModelModule`) |
| Por reponer | `S/presentation/restock/RestockScreen.kt`, `RestockViewModel.kt` (`RestockRow`, `RestockSort`: más pronto/nombre A–Z/Z–A) |
| Previsión | `S/presentation/itemdetail/ItemForecast.kt` (`itemForecast`, `weeklyPurchaseCounts`, `PURCHASE_WEEKS`) |
| Modelos | `S/domain/model/RestockItem.kt`, `PurchaseReminder.kt` (también `NotificationSettings`) |
| Cálculo | `S/domain/reminder/PurchaseReminders.kt` (`purchaseReminders`, `intervalDays`, `notificationKey`, `reminderTime`) |
| Casos de uso | `S/domain/usecase/reminder/GetRestockItemsUseCase.kt`, `ObserveUpcomingRemindersUseCase.kt`; `S/domain/usecase/item/GetAllPurchasesUseCase.kt`, `GetItemPurchasesUseCase.kt`, `DeletePurchaseUseCase.kt`, `DeleteItemPurchasesUseCase.kt` |
| Navegación | `S/presentation/navigation/Screen.kt`, `AppNavHost.kt` |
| Tests | `shared/src/commonTest/.../presentation/purchases/`, `.../presentation/restock/`, `.../presentation/itemdetail/ItemForecastTest.kt`, `.../domain/reminder/PurchaseRemindersTest.kt` |

## Reglas de negocio (no romper)

- **Previsión**: con las últimas N compras del elemento (`NotificationSettings.purchaseCount`, def. 5,
  rango 2–50), intervalo = (última − más antigua) / (n − 1); `dueAt` = última + intervalo. Con menos
  de 2 compras, o todas en el mismo instante (intervalo ≤ 0), **no hay previsión** y el elemento no
  sale en Por reponer.
- Por reponer **no depende de que las notificaciones estén activadas** (`ObserveUpcomingRemindersUseCase`
  no lo comprueba), pero sí del ajuste del nº de compras.
- `GetRestockItemsUseCase`: orden por `dueAt` (vencidos primero), corta a `RESTOCK_LIMIT` = 10 **después**
  de mandar al final los ya comprados. `pendingListIds` = listas donde está **sin marcar**; el estado
  comprado es compartido entre listas (`boughtItemIds`).
- `isBought` ⇒ nunca se muestra como vencido (`RestockRow.isOverdue`) y queda **último en todos los
  órdenes**. Cambiar el orden solo reordena, no cambia qué elementos salen.
- `itemForecast`: días restantes redondean hacia arriba mientras no venza, negativo si vencido;
  `elapsed` entre 0 y 1.
- Borrar compras (`DeletePurchaseUseCase`, `DeleteItemPurchasesUseCase`) **no** toca `isChecked` ni
  la pertenencia a listas; sí cambia la previsión. Desmarcar un elemento no borra su historial.
- Registros solo lista elementos con **al menos una compra**; si el elemento se borra
  (`DeleteItemUseCase`), `ItemPurchasesUiState.item` queda null y la pantalla se cierra.
- Los recordatorios (`TakeDueRemindersUseCase`) comparten el cálculo pero añaden filtros propios
  (activados, silenciados, ya notificados con `notificationKey`); no meterlos en Por reponer.
- El orden elegido en ambas pantallas solo vive mientras están abiertas (no se guarda en DataStore).

## Cambios habituales

- Cambiar la fórmula de previsión ⇒ `purchaseReminders` + `PurchaseRemindersTest` + `ItemForecastTest`;
  afecta a detalle de elemento, Por reponer y notificaciones.
- Nuevo orden ⇒ valor en `RestockSort`/`PurchaseRecordsSort`, rama en `sorted()`/`comparator()`,
  `labelRes()` y texto en `values/strings.xml` y `values-en/strings.xml`.
- Método nuevo en `ItemRepository` ⇒ también en `InMemoryItems` y `FakeItemRepository` de
  `TakeDueRemindersUseCaseTest.kt`.
- Si cambia el esquema de `purchases`, leer antes la skill `base-de-datos` (afecta a las copias).

## Verificar

```bash
./gradlew :shared:testAndroidHostTest --tests "*Purchase*" --tests "*Restock*" --tests "*ItemForecast*" --tests "*Reminder*"
./gradlew :app:assembleDebug
```
