# Fase 3 — `CourseScreen` y edición rápida

**Estado:** ✅ Completada  
**Dificultad:** Media  
**Orden interno recomendado:** `Tarea 12` + `Tarea 13` (juntas) → `Tarea 1`  
**Dependencias:**
- Las **Tareas 12 y 13** comparten exactamente la misma barra compacta sticky durante `isEditingGrade == true`.
- La **Tarea 1** depende de `minToPass` por `TypeGrade` (**Tarea 9**, Fase 2) y del flujo de edición/recálculo en `CourseScreen`.

---

## ✅ Tarea 12 — Barra compacta de definitiva visible durante la edición rápida
- **Dificultad:** Media
- **Dependencias:** Ninguna (implementar junto con la **Tarea 13**).
- **Origen:** *"Si hay muchas calificaciones en la edición rápida no se puede ver la definitiva"*
- **Alcance:** Visible **solo** cuando `isEditingGrade == true` en `CourseScreen`.
- **Plan técnico:**
  - Mostrar una barra compacta sticky (encima de la lista de calificaciones o anclada encima del teclado con `imePadding()`) con el promedio/definitiva en tiempo real (más acumulado/pendiente).
  - Permitir que el usuario vea cómo cambia su definitiva al editar incluso con muchas calificaciones o el teclado abierto.

## ✅ Tarea 13 — Botones Aceptar y Cancelar en la edición rápida de notas
- **Dificultad:** Media
- **Dependencias:** Integrada en la barra compacta de la **Tarea 12**.
- **Origen:** *"Botón cancelar y aceptar los cambios de la edición rápida de notas"*
- **Plan técnico:**
  - Durante `isEditingGrade == true`, los cambios se guardan en un **borrador en memoria** en `CourseViewModel` (recalculando el promedio/definitiva en tiempo real como vista previa).
  - Solo se persiste en Room al pulsar **Aceptar**; al pulsar **Cancelar** se descarta el borrador y se restauran los valores originales.
  - **Ubicación:** Integrados en la misma barra compacta sticky de la **Tarea 12** (definitiva + botones Cancelar / Aceptar).
  - Si el usuario pulsa "Atrás" o toca fuera de la lista con cambios sin guardar, se **cancela y descarta** automáticamente.

## ✅ Tarea 1 — Calculadora interactiva "Cuánto me falta para aprobar" en la asignatura
- **Dificultad:** Media–Alta
- **Dependencias:** `minToPass` por `TypeGrade` (**Tarea 9**).
- **Origen:** *"Si tienes registradas el 100% de las calificaciones y alguna estaba vacía y no has pasado la materia que te salga un botón para calcular que necesitas para pasar la materia. Mostrar varias combinaciones"*
- **Condición de aparición:**
  - Los porcentajes registrados de la asignatura suman exactamente `100%`.
  - Existe al menos una calificación vacía (`null`).
  - La asignatura aún **no** está aprobada y **no** está reprobada matemáticamente (si es imposible aprobar, la materia ya figura como reprobada y el botón no se muestra).
- **Lógica de cálculo (escenario greedy de abajo hacia arriba):**
  - Ordenar las evaluaciones vacías en orden de abajo hacia arriba (la primera evaluación pendiente primero).
  - Intentar cubrir la nota necesaria para aprobar en la primera evaluación vacía (lo antes posible); si con la nota máxima de la escala no alcanza, asignarle el máximo y continuar subiendo a la siguiente evaluación vacía hasta completar el puntaje requerido.
  - Recalcular dinámicamente en tiempo real cuando el usuario edita notas.
- **Interacción y UI (`CourseScreen` / `CourseViewModel`):**
  - Botón con icono de signo de interrogación en color `primary`, ubicado **a la izquierda** del botón de ayuda existente que explica la edición por pulsación larga.
  - Al pulsar el botón, mostrar un **diálogo / tooltip ligero anclado al botón** (no una modal que tape toda la pantalla) con el mensaje de *"cuánto me falta para aprobar"*.
  - Activar el "modo cálculo": las notas vacías muestran el valor sugerido en **número semitransparente manteniendo su color neutral**.
  - Mientras este modo esté activo, el usuario puede **mantener pulsado para editar notas** y el cálculo se actualiza automáticamente.
  - **Reglas de permanencia y salida del modo:**
    - Se **mantiene activo** incluso si el usuario rellena todas las notas vacías.
    - Se **desactiva** al volver a pulsar el botón de signo de interrogación.
    - Se **desactiva** si el porcentaje total baja de `100%`.
    - Se **desactiva** al salir de la pantalla (ya sea para editar una nota o al salir del curso).
- **Archivos principales a revisar/tocar:**
  - `app/src/main/java/com/app/grader/ui/pages/course/CourseScreen.kt`
  - `app/src/main/java/com/app/grader/ui/pages/course/CourseViewModel.kt`
  - `app/src/main/java/com/app/grader/domain/usecase/course/GetCourseStatisticsUseCase.kt`
  - Nuevo caso de uso sugerido: `app/src/main/java/com/app/grader/domain/usecase/course/...` (cálculo de notas mínimas necesarias)
  - Componentes de tarjeta de calificación (`GradeCardComp.kt` / `CicleGradeComp.kt`) para el render semitransparente neutral.
