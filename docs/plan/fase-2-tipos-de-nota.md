# Fase 2 — Tipos de nota (`TypeGrade`)

**Estado:** ✅ Completada  
**Dificultad:** Media  
**Orden interno recomendado:** `Tarea 7` → `Tarea 9` → `Tarea 10`  
**Dependencias:**
- Reutiliza el estilo de dropdown de ancho completo de la **Tarea 6** (Fase 1).
- La **Tarea 9** mueve `minToPass` a `TypeGrade`, lo cual alimenta a la **Tarea 1** (Fase 3) y al esquema de exportación de la **Tarea 11** (Fase 6).

---

## ✅ Tarea 7 — Habilitar selector de tipo de nota al crear/editar asignatura
- **Dificultad:** Baja–Media
- **Dependencias:** Estilo de dropdown de la **Tarea 6**.
- **Origen:** *"Terminar que se pueda elegir el tipo de nota desde la UI al crear/editar asignatura"*
- **Contexto:** `EditCourseScreen.kt` ya tiene el `ExposedDropdownMenuBox` de `typeGradeList` / `selectedTypeGradeId` comentado.
- **Plan técnico:**
  - Descomentar y estilizar el `ExposedDropdownMenuBox` para que coincida con el diseño de `EditScreenInputComp` (icono izquierdo, ancho completo), compartiendo el mismo estilo de dropdown que la Tarea 6.
  - Al editar una asignatura que ya tiene notas, **no se modifican los valores guardados** (ya se almacenan como porcentaje respecto a la nota máxima); solo cambia la escala/tipo de nota para su visualización y cálculo.

## ✅ Tarea 9 — CRUD de tipos de notas personalizadas (`TypeGrade`)
- **Dificultad:** Media–Alta
- **Dependencias:** Conviene hacerla justo después de habilitar el selector en la **Tarea 7**.
- **Origen:** *"Poder editar crear y eliminar tipos de notas personalizadas"*
- **Contexto:** `TypeGradeModel` / `TypeGradeEntity` ya soportan `title`, `max`, `minToPass`, `isFromSystem`, `isDirectPercentage` y `active`.
- **Ubicación en UI:**
  - Pantalla dedicada accesible desde `ConfigScreen` (p. ej. "Escalas de calificación").
  - Acceso directo desde el selector de tipo de nota en `EditCourseScreen`.
- **Reglas de negocio:**
  - Los tipos del sistema (`isFromSystem == true`) **no** deben mostrar opción de eliminar (ni editar si aplica).
  - Al crear/editar un tipo personalizado:
    - Permitir editar: `title`, `max`, **`minToPass`**.
    - **`isDirectPercentage` NO es editable** por el usuario.
  - **`minToPass` pasa a ser propiedad de cada tipo de nota**, retirándose de la configuración general (`ConfigScreen` / `AppConfigRepository`).
- **Migración/impacto:** Revisar los lugares que actualmente leen `minToPass` desde `AppConfigRepository` para que usen el `minToPass` del `TypeGrade` de la asignatura (o del tipo por defecto para promedios globales).

## ✅ Tarea 10 — Detectar nota fuera de escala y sugerir cambiar `TypeGrade`
- **Dificultad:** Media
- **Dependencias:** Depende de las **Tareas 7 y 9** (lista completa de escalas y asignación por asignatura).
- **Origen:** *"Que cuando pongas una nota de una escala que no es te pregunté para cambiar"*
- **Alcance:** Solo en `EditGradeScreen` (no en edición rápida de `CourseScreen`).
- **Lógica de detección:**
  - Si el valor ingresado supera el `max` del `TypeGrade` actual de la asignatura, buscar entre las escalas existentes la de menor `max` que contenga ese valor (ej. escribe `85` estando en `0–20` → sugerir `0–100`).
  - Si ya está en la escala más alta y supera el máximo, mantener el error de validación normal.
- **Diálogo de confirmación:**
  - Permitir al usuario elegir cambiar la escala de **esa asignatura** y también dar la opción de cambiar la **escala predeterminada** de la app.
