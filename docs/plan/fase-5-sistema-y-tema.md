# Fase 5 — Sistema visual, tema e idiomas

**Dificultad:** Media–Alta  
**Orden interno recomendado:** `Tarea 20` → `Tarea 18` → `Tarea 16`  
**Dependencias:** Conviene ejecutarla **después de las Fases 1–4** para no tener que re-traducir ni re-estilizar pantallas nuevas dos veces. Sus preferencias (idioma y paleta) se incluyen en la **Fase 6** (JSON / Drive).

---

## Tarea 20 — Unificar tamaños de letra usando `MaterialTheme.typography`
- **Dificultad:** Media
- **Dependencias:** Ninguna (conviene antes de cerrar el resto de cambios visuales).
- **Origen:** *"Unificar más los tamaños de letra con headLabel"*
- **Alcance:** Todos los componentes `Text` **y también los textos dibujados en `Canvas`** (gráficos de promedio/curso).
- **Plan técnico:**
  - Auditar pantallas, componentes y `Canvas` en busca de `fontSize = ...sp` hardcoded y reemplazarlos por roles de `MaterialTheme.typography` definidos en `ui/theme/Type.kt`.
  - Agregar roles `headline*` en `Type.kt` (p. ej. para encabezados grandes / valores destacados) si hace falta cubrir casos sin rol equivalente actual.

## Tarea 18 — Personalización de paleta de colores (plantillas y paleta propia)
- **Dificultad:** Media–Alta
- **Dependencias:** Idealmente después de estabilizar los componentes visuales.
- **Origen:** *"Personalizar colores en las materias"*
- **Enfoque definido:** En lugar de un único color por materia, el usuario puede elegir entre **plantillas predefinidas** o **crear/editar su propia paleta**.
- **Alcance de la paleta:** Incluye **todos los tokens de `app/src/main/java/com/app/grader/ui/theme/Color.kt`**:
  - Neutrales (`Neutral50`, `Neutral100`, `Neutral200`, `Neutral600`, `Neutral900`)
  - Primarios (`PrimaryLight`, `PrimaryDark`) y secundarios (`Secondary200`, `Secondary400`)
  - Estados (`SuccessLight`, `SuccessDark`, `Warning`, `Error500`)
  - Sombras y superficies (`Shadow50`, `Shadow100`, `SurfaceDark`)
  - Fondos claros y oscuros (`BackgroundLight`, `BackgroundLightVar`, `BackgroundLightInvert`, `BackgroundDark`, `BackgroundDarkVar`, `BackgroundDarkInvert`)
- **Persistencia:** Guardar la plantilla/paleta seleccionada en `AppConfigRepository` (y contemplarla en el JSON de exportación/sincronización de la Fase 6).

## Tarea 16 — Soporte multi-idioma (Español / Inglés)
- **Dificultad:** Alta (por volumen transversal en toda la app)
- **Dependencias:** Conviene ejecutarla **cuando todos los textos nuevos de Fases 1–4 y Tarea 18 ya existan**, para extraer todo de una sola pasada.
- **Origen:** *"Idiomas inglés, español"*
- **Idioma por defecto (fallback):** **Español** (`res/values/strings.xml`) + **Inglés** (`res/values-en/strings.xml`).
- **Selector de idioma:** Automático según el sistema **más selector manual** en `ConfigScreen` (Sistema / Español / Inglés, vía `AppCompatDelegate.setApplicationLocales` / `LocaleManager`).
- **Alcance:** **Todo lo que vea el usuario** — textos de pantallas, componentes, diálogos, snackbars y mensajes de error/validación de ViewModels y UseCases (usando IDs de recurso o códigos tipados mapeados a `stringResource`).
