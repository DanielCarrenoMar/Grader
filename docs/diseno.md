# Guía de Diseño

Esta guía recoge las convenciones visuales del proyecto **Grader** para mantener coherencia entre todas las pantallas.

## Origen de los iconos

- **Preferencia:** todos los iconos deben salir de la **librería de iconos del proyecto**: **Material Symbols Rounded** (`com.composables:icons-material-symbols-rounded-cmp` y `icons-material-symbols-rounded-filled-cmp`) a través de `AppIcons`.
- Solo se crean drawables XML propios en `res/drawable/*.xml` cuando el icono no existe en la librería, o para recursos gráficos/ilustraciones propias de la app.

## Iconografía y colores (`primary` vs `secondary`)

| Tipo de elemento | Estilo de icono | Color | Ejemplo |
| --- | --- | --- | --- |
| **Cliqueables / interactivos** | **Outline** (`MaterialSymbols.Rounded.*` en `AppIcons`) | `MaterialTheme.colorScheme.primary` | Botones de acción en `HeaderBack`, `FloatingMenuComp`, `IconCardButton`, enlaces y acciones de edición/borrado |
| **No cliqueables / informativos** | **Solid / Filled** (`MaterialSymbols.RoundedFilled.*` en `AppIcons.*Filled`) | `MaterialTheme.colorScheme.secondary` | Encabezados `TitleIcon` dentro de `CardContainer`, etiquetas o indicadores decorativos |

### Reglas prácticas

1. **Prioridad de librería:** antes de crear un XML nuevo en `res/drawable/`, usar la variante correspondiente (`Rounded` o `RoundedFilled`) de `Material Symbols Rounded` en `AppIcons`.
2. **Acciones destructivas:** los botones cliqueables de eliminación (como el icono de basura en `ThemePaletteScreen` o `TypeGradesScreen`) mantienen el estilo outline de `AppIcons.Delete` usando `MaterialTheme.colorScheme.error`.
3. **Contenedores de tarjetas:** las pantallas con tarjetas de sección usan fondo `MaterialTheme.colorScheme.background` y `CardContainer` (`surface`) con `TitleIcon` para mantener el mismo contraste y jerarquía visual que `CourseScreen`.
