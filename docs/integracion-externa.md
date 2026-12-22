# Integración Externa con Google Drive

Grader permite que aplicaciones externas, scripts o automatizaciones se conecten a la cuenta de Google Drive del usuario para agregar, editar o eliminar **semestres**, **materias**, **calificaciones** y **sub-calificaciones**, sin romper la sincronización multidispositivo ni requerir el scope restringido completo de Drive.

---

## Estructura de archivos en Drive

Grader crea y mantiene los siguientes archivos bajo `Grader/data/` usando el scope mínimo `https://www.googleapis.com/auth/drive.file`:

```text
Grader/
├── data/
│   ├── manifest.json           # Metadatos y hashes por archivo (schemaVersion = 1)
│   ├── preferences.json        # Preferencias de la aplicación
│   ├── type_grades.json        # Escalas de calificación
│   ├── theme_palettes.json     # Paletas de colores
│   ├── semesters.json          # Semestres
│   ├── courses.json            # Materias
│   ├── grades.json             # Calificaciones
│   ├── sub_grades.json         # Sub-calificaciones
│   ├── sync_history.json       # Historial de cambios (CREATE/UPDATE/DELETE) y tombstones
│   └── external_changes.json   # Buzón de operaciones para aplicaciones externas
└── backup/
    └── grader_backup_YYYY-Www.json  # Respaldos semanales completos (retención de 12 semanas)
```

!!! info "Compatibilidad con `drive.file`"
    Grader pre-crea automáticamente `Grader/data/external_changes.json` en la primera sincronización. De este modo, Grader conserva permiso de lectura/escritura sobre el archivo incluso después de que una aplicación externa lo modifique.

---

## Uso de `external_changes.json`

Para enviar cambios a Grader, la aplicación externa debe:

1. Leer `Grader/data/external_changes.json`.
2. Agregar una o más operaciones al arreglo `operations` (sin borrar las entradas existentes en `processedOperations`).
3. Guardar el archivo actualizado en Google Drive.
4. En la siguiente sincronización (al abrir la app, tras un cambio local o al sincronizar manualmente), Grader:
   - Valida y aplica cada operación en orden por `timestampEpochMillis`.
   - Registra el evento en `sync_history.json` con `sourceId = "external:<sourceApp>"`.
   - Mueve la operación a `processedOperations` con `status = "APPLIED"` o `status = "REJECTED"` (incluyendo el motivo en `error`).
   - Vacía el arreglo `operations`.

### Esquema base del archivo

```json
{
  "schemaVersion": 1,
  "description": "Append operations to 'operations' to add, update, or delete semesters, courses, grades, or sub-grades. Grader processes them on next sync.",
  "operations": [],
  "processedOperations": []
}
```

---

## Campos de una operación

| Campo | Tipo | Obligatorio | Descripción |
| :--- | :--- | :---: | :--- |
| `opId` | `string` | Sí | Identificador único de la operación (evita duplicados; idempotente). |
| `timestampEpochMillis` | `number` | Recomendado | Marca de tiempo en ms (Unix epoch). Define el orden de aplicación y se usa en resolución de conflictos. Si se omite o es `0`, Grader usa la hora de sincronización. |
| `sourceApp` | `string` | Recomendado | Nombre de la app externa (default: `"external"`). Se guarda como `"external:<sourceApp>"` en `sync_history.json`. |
| `action` | `string` | Sí | Una de las acciones listadas en la siguiente sección. |
| `syncId` | `string` | Opcional | UUID global de la entidad a crear (o a buscar en `UPDATE`/`DELETE`). Si se omite en un `ADD_*`, Grader genera uno. |
| `localId` | `number` | Opcional | ID local entero como alternativa para localizar una entidad en `UPDATE`/`DELETE`. |
| `semesterSyncId` / `semesterTitle` | `string` | Según acción | Identifica el semestre padre (o el objetivo en `UPDATE`/`DELETE_SEMESTER`). |
| `courseSyncId` / `courseTitle` | `string` | Según acción | Identifica la materia padre (o el objetivo en `UPDATE`/`DELETE_COURSE`). |
| `uc` | `number` | Opcional | Unidades de crédito de la materia (debe ser `>= 0`; default `1` en `ADD_COURSE`). |
| `typeGradeId` / `typeGradeSyncId` | `number` / `string` | Opcional | Escala de calificación para `ADD_COURSE`. Si se omite, se usa la escala por defecto del usuario (p. ej. `system:type_grade:3` para Base 20). |
| `gradeSyncId` / `gradeTitle` | `string` | Según acción | Identifica la calificación padre en `ADD_SUB_GRADE` (o el objetivo en `UPDATE`/`DELETE_GRADE`). |
| `title` | `string` | Según acción | Título del semestre, materia, calificación o sub-calificación. |
| `description` | `string` | Opcional | Descripción de la calificación. |
| `gradePercentage` | `number` | Opcional | Nota normalizada en porcentaje (`0.0` a `100.0`). Tiene prioridad sobre `gradeValue`. |
| `gradeValue` | `number` | Opcional | Nota en la escala propia de la materia (`0.0` a `typeGrade.max`). Grader la convierte automáticamente a porcentaje. |
| `weightingPercentage` | `number` | Según acción | Ponderación porcentual de la calificación (`> 0.0`). La suma por materia no puede superar `100.0`. |

---

## Acciones soportadas

| Entidad | Acciones |
| :--- | :--- |
| **Semestres** | `ADD_SEMESTER`, `UPDATE_SEMESTER`, `DELETE_SEMESTER` |
| **Materias** | `ADD_COURSE`, `UPDATE_COURSE`, `DELETE_COURSE` |
| **Calificaciones** | `ADD_GRADE`, `UPDATE_GRADE`, `DELETE_GRADE` |
| **Sub-calificaciones** | `ADD_SUB_GRADE`, `UPDATE_SUB_GRADE`, `DELETE_SUB_GRADE` |

!!! note "Resolución de referencias"
    Para localizar semestres, materias y calificaciones, Grader busca en este orden:
    1. `syncId` (o `semesterSyncId` / `courseSyncId` / `gradeSyncId`).
    2. `localId` (si fue proporcionado).
    3. Título exacto (insensible a mayúsculas/minúsculas), **solo si coincide de forma única**.

!!! warning "Borrados en cascada"
    - `DELETE_SEMESTER` elimina también sus materias, calificaciones y sub-calificaciones hijas.
    - `DELETE_COURSE` elimina también sus calificaciones y sub-calificaciones hijas.
    - `DELETE_GRADE` elimina también sus sub-calificaciones hijas.
    Todos generan tombstones en `sync_history.json` para que no resuciten en otros dispositivos.

---

## Ejemplos de operaciones

```json
{
  "schemaVersion": 1,
  "operations": [
    {
      "opId": "ext-2026-001",
      "timestampEpochMillis": 1766412000000,
      "sourceApp": "mi-portal-academico",
      "action": "ADD_SEMESTER",
      "syncId": "sem-2026-ii",
      "title": "2026-II"
    },
    {
      "opId": "ext-2026-002",
      "timestampEpochMillis": 1766412001000,
      "sourceApp": "mi-portal-academico",
      "action": "ADD_COURSE",
      "syncId": "course-calculo-ii",
      "semesterSyncId": "sem-2026-ii",
      "title": "Cálculo II",
      "uc": 4
    },
    {
      "opId": "ext-2026-003",
      "timestampEpochMillis": 1766412002000,
      "sourceApp": "mi-portal-academico",
      "action": "ADD_GRADE",
      "syncId": "grade-parcial-1",
      "courseSyncId": "course-calculo-ii",
      "title": "Parcial 1",
      "description": "Importado desde portal",
      "gradeValue": 18.0,
      "weightingPercentage": 30.0
    },
    {
      "opId": "ext-2026-004",
      "timestampEpochMillis": 1766412003000,
      "sourceApp": "mi-portal-academico",
      "action": "ADD_SUB_GRADE",
      "gradeSyncId": "grade-parcial-1",
      "title": "Parte A",
      "gradePercentage": 90.0
    },
    {
      "opId": "ext-2026-005",
      "timestampEpochMillis": 1766412004000,
      "sourceApp": "mi-portal-academico",
      "action": "UPDATE_GRADE",
      "syncId": "grade-parcial-1",
      "gradeValue": 19.0
    },
    {
      "opId": "ext-2026-006",
      "timestampEpochMillis": 1766412005000,
      "sourceApp": "mi-portal-academico",
      "action": "DELETE_GRADE",
      "syncId": "grade-parcial-1"
    }
  ],
  "processedOperations": []
}
```

### Resultado esperado en `processedOperations`

Cada operación procesada se registra con su estado final (se conservan las últimas `200` entradas):

```json
{
  "opId": "ext-2026-003",
  "action": "ADD_GRADE",
  "sourceApp": "mi-portal-academico",
  "status": "APPLIED",
  "entitySyncId": "grade-parcial-1",
  "processedAtEpochMillis": 1766412050000,
  "error": null
}
```

Si una operación falla validación (por ejemplo, materia inexistente, `gradeValue` fuera de rango o suma de ponderaciones superior al `100%`), **no bloquea el resto de las operaciones válidas**: se marca con `"status": "REJECTED"` y el motivo en `"error"`.

---

## Edición directa en los archivos de datos (alternativa)

Grader también tolera ediciones directas sobre los archivos parciales de `Grader/data/` (`semesters.json`, `courses.json`, `grades.json`, `sub_grades.json`, `preferences.json`, `type_grades.json`, `theme_palettes.json`) siempre que se respete `schemaVersion: 1`:

- Si se modifica un registro existente sin actualizar su `updatedAtEpochMillis`, Grader detecta el cambio comparando hashes SHA-256 contra su último estado sincronizado, eleva su marca de tiempo y registra un evento en `sync_history.json` con `sourceId = "external:direct_edit"`.
- Si se agrega un registro nuevo sin `syncId`, Grader sintetiza un identificador determinista con prefijo `ext:`.
- Los respaldos semanales (`Grader/backup/grader_backup_YYYY-Www.json`) siguen siendo un único archivo completo `schemaVersion: 1`.

Se recomienda usar `external_changes.json` como vía principal para integraciones externas porque ofrece validación por operación, confirmación en `processedOperations` e idempotencia mediante `opId`.
