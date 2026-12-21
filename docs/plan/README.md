# Plan de Implementación por Fases (Dependencias y Dificultad)

Origen: [plan-implementacion.md](../plan-implementacion.md) (19 tareas aprobadas, 2 omitidas).

## Leyenda de dificultad
- **Baja:** cambios acotados a 1–3 archivos, sin cambios de esquema ni integraciones externas.
- **Media:** lógica de estado/UI nueva o coordinación entre varias pantallas/componentes.
- **Alta:** integraciones externas, sincronización, migración masiva de strings/estilos o cambios transversales.

---

## Mapa de fases y dependencias

```mermaid
flowchart TD
    F1["Fase 1: Quick Wins (Baja) — ✅ Completada<br/>Tareas 3, 4, 6, 17"]
    F2["Fase 2: Tipos de nota / TypeGrade (Media) — ✅ Completada<br/>Tareas 7 -> 9 -> 10"]
    F3["Fase 3: CourseScreen y Edición Rápida (Media) — ✅ Completada<br/>Tareas 12 + 13 -> 1"]
    F4["Fase 4: Feedback, Animaciones y Gráficos (Baja-Media)<br/>Tareas 5 + 15, 21, 14"]
    F5["Fase 5: Sistema y Tema Global (Media-Alta)<br/>Tareas 20 -> 18 -> 16"]
    F6["Fase 6: Datos Locales y Google Drive (Alta)<br/>Tarea 11 -> Tarea 2"]

    F1 --> F2
    F1 --> F3
    F2 --> F3
    F3 --> F4
    F2 --> F6
    F4 --> F5
    F5 --> F6
```

---

## Índice de archivos

| Fase | Archivo | Estado | Tareas | Dificultad | Dependencias clave |
|---|---|---|---|---|---|
| **1** | [fase-1-quick-wins.md](fase-1-quick-wins.md) | ✅ Completada | 3, 4, 6, 17 | Baja | Ninguna (pueden hacerse en paralelo) |
| **2** | [fase-2-tipos-de-nota.md](fase-2-tipos-de-nota.md) | ✅ Completada | 7, 9, 10 | Media | **6** (estilo dropdown compartido); **9** mueve `minToPass` antes de **10** y **1** |
| **3** | [fase-3-course-screen-edicion.md](fase-3-course-screen-edicion.md) | ✅ Completada | 12, 13, 1 | Media | **12 + 13** juntas; **1** usa `minToPass` de la **9** |
| **4** | [fase-4-feedback-y-animaciones.md](fase-4-feedback-y-animaciones.md) | Pendiente | 5, 15, 21, 14 | Baja–Media | **5 + 15** coordinadas; **21** usa estado de `CourseScreen` |
| **5** | [fase-5-sistema-y-tema.md](fase-5-sistema-y-tema.md) | Pendiente | 20, 18, 16 | Media–Alta | Conviene ejecutar al final de cambios de UI para evitar retrabajo |
| **6** | [fase-6-datos-y-drive.md](fase-6-datos-y-drive.md) | Pendiente | 11, 2 | Alta | **11** define el JSON/esquema usado por **2**; incluye datos de **9**, **16** y **18** |

---

## Tareas omitidas (no incluidas en ninguna fase)

- **Tarea 8:** Error de compilación en `LaunchInAppReviewIfValidUseCaseTest.kt` (`No value passed for parameter 'inAppReviewPolicy'`) — omitida (el archivo ya no existe en `app/src/test`).
- **Tarea 19:** *"Estadística de mejor y peor asignatura, examen ect"* — omitida.
