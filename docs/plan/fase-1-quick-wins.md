# Fase 1 — Quick Wins independientes

**Estado:** ✅ Completada  
**Dificultad:** Baja  
**Dependencias:** Ninguna (todas las tareas de esta fase son independientes y pueden ejecutarse en cualquier orden).

---

## ✅ Tarea 3 — Corregir margen superior excesivo de la barra superior (`TopAppBar`)
- **Dificultad:** Baja
- **Dependencias:** Ninguna
- **Origen:** *"La barra de arriba queda muy abajo en algunos dispositivos"*
- **Alcance:** Ocurre en **todas** las pantallas con header; espacio superior mayor al de la barra de notificaciones entre el header y el tope de la pantalla.
- **Plan técnico:**
  - Auditar `MainActivity.kt`, `NavigationWrapper.kt`, `HeaderScaffold.kt` y los `Scaffold`/contenedores padre en busca de `windowInsets`, `statusBarsPadding()`, `safeDrawingPadding()` o `Scaffold` anidados que dupliquen el inset superior.
  - Configurar explícitamente `windowInsets` adecuados (p. ej. `WindowInsets.statusBars`) en `TopAppBar` / `Scaffold` raíz para evitar doble padding en dispositivos con notch/punch-hole.
  - Verificar en emuladores/dispositivos con y sin cutout (varias APIs de Android).

## ✅ Tarea 4 — Ajustar cooldown de In-App Review a 3 días y revisar tests
- **Dificultad:** Baja
- **Dependencias:** Ninguna
- **Origen:** *"Revisar si la calificación se está disparando diariamente sin tener el cuenta el máximo de 3 dias"*
- **Hallazgo actual:** En `InAppReviewPolicy.kt`, `MAX_ASK_COUNT = 3` (límite de intentos) y el cooldown es `MILLIS_IN_1_DAY = TimeUnit.DAYS.toMillis(1)` (1 día entre intentos).
- **Plan técnico:**
  - Cambiar el cooldown entre intentos en `InAppReviewPolicy.kt` de **1 día a 3 días** (`TimeUnit.DAYS.toMillis(3)`).
  - Verificar la persistencia de `askedCount` y `lastAskedTime` en `AppConfigRepository`.
  - Actualizar/agregar tests unitarios en `InAppReviewPolicy` y `LaunchInAppReviewIfValidUseCaseTest.kt`.

## ✅ Tarea 6 — Mejorar estilo y ancho del dropdown de asignatura al crear/editar nota
- **Dificultad:** Baja
- **Dependencias:** Ninguna (su estilo se reutilizará en la **Tarea 7** de la Fase 2).
- **Origen:** *"Mover dropdown de al crear nota a la derecha"*
- **Alcance:** Tanto al **crear** como al **editar** una calificación (`EditGradeScreen.kt`).
- **Plan técnico:**
  - Mejorar el estilo visual del selector de asignatura (fila con icono de asignatura + texto + indicador visual desplegable).
  - Hacer que el menú desplegable (`DropdownMenu`) ocupe todo el ancho disponible en el eje X del componente contenedor (en lugar de abrirse angosto y pegado a la izquierda).

## ✅ Tarea 17 — Auto-scroll del campo Descripción con el teclado en `EditGradeScreen`
- **Dificultad:** Baja
- **Dependencias:** Ninguna
- **Origen:** *"Que se ajuste el teclado al escribir en descripción solo"*
- **Alcance:** **Solo** el campo de descripción en `EditGradeScreen.kt`.
- **Plan técnico:**
  - Validar `android:windowSoftInputMode="adjustResize"` en `AndroidManifest.xml`.
  - Agregar `BringIntoViewRequester` / `animateScrollToItem` al recibir foco y al crecer el número de líneas para que el teclado nunca tape el cursor ni el texto que se está escribiendo.
