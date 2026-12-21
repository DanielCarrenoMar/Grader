# Fase 4 — Feedback, animaciones y detalle de gráficos

**Dificultad:** Baja–Media  
**Orden interno recomendado:** `Tarea 5` + `Tarea 15` (coordinadas) → `Tarea 21` → `Tarea 14`  
**Dependencias:**
- La **Tarea 15** se dispara junto con el sonido de la **Tarea 5** cuando un curso cambia a *aprobada*.
- La **Tarea 21** aprovecha el flujo de promedio de `CourseScreen` estabilizado en la Fase 3.
- La **Tarea 14** es independiente en UI, pero conviene hacerla antes de la Fase 5 (para unificar tipografía/idioma una sola vez).

---

## Tarea 5 — Efecto de sonido al aprobar una materia
- **Dificultad:** Baja–Media
- **Dependencias:** Se coordina con la **Tarea 15**.
- **Origen:** *"Sonido cuando pasas un materia o se completa"*
- **Disparador:** Reproducir sonido **solo** cuando el estado de una materia cambia a **aprobada**.
- **Preferencia de usuario:**
  - Agregar toggle "Efectos de sonido" en `ConfigScreen` (persistido en `AppConfigRepository`).
  - Respetar el modo silencio/vibración del dispositivo.
- **Implementación técnica:**
  - Generar un recurso de audio corto (p. ej. `.wav`/`.ogg` en `app/src/main/res/raw/`).
  - Reproducir usando `SoundPool` (inyectado/encapsulado en un helper o manager de sonido para evitar fugas de memoria y liberar en `onDestroy`/lifecycle).

## Tarea 15 — Animación al cambiar el estado de un curso en `HomeScreen`
- **Dificultad:** Baja–Media
- **Dependencias:** Coordinada con el sonido de la **Tarea 5**.
- **Origen:** *"Animación cuando cambia el estado de un curso (pasado, terminado, raspado)"*
- **Alcance:** **Solo** en `CourseCard` al volver a `HomeScreen`.
- **Estilo:** Sutil y elegante (`animateColorAsState` en línea/borde/indicador + pequeño pulse/scale con `spring`).
- **Coordinación:** Cuando el estado cambie a **aprobada**, disparar junto con el efecto de sonido de la **Tarea 5**.
- **Nota técnica:** Persistir/recordar el último estado conocido de cada curso en el `HomeViewModel` (o estado de sesión) para detectar transiciones reales al regresar a `HomeScreen`.

## Tarea 21 — Animación estilo fuego (Balatro) cuando sube el promedio
- **Dificultad:** Media
- **Dependencias:** Ninguna directa (mejor después de la Fase 3).
- **Origen:** *"animación de fuego de balastro, cuando sube el promedio de nota sube continuamente"*
- **Alcance:** En `CourseScreen` (si por compartir componente de promedio/gráfico se refleja en otro lado, no hay problema).
- **Estilo visual:** Animación sutil en `Canvas` (partículas/flama alrededor del número del promedio) que se activa **solo mientras el promedio sube** y se apaga al detenerse o tras ~1–2 segundos.
- **Accesibilidad:** Respetar la preferencia de animaciones reducidas del sistema (y mantener coherencia con las preferencias de efectos de la app).

## Tarea 14 — Vista detallada de gráficos de evolución (`LineChartAverage`)
- **Dificultad:** Media
- **Dependencias:** Ninguna directa (mejor antes de la Fase 5 para cubrir su tipografía e idioma de una vez).
- **Origen:** *"Pero para que no se vea cargado podrías haber una opción para conseguir más detalles del gráfico, así se ve simple a primera vista y luego puedes conseguir a detalle la info y ver dónde te caiste"*
- **Alcance:** Ambos gráficos: evolución de **asignatura** y evolución del **historial de semestres (`RecordScreen`)**.
- **Interacción:** Al tocar el gráfico (o un botón "Ver detalle"), abrir un **diálogo / `ModalBottomSheet`** con el gráfico ampliado y limpio (manteniendo la vista principal simple).
- **Qué mostrar en el detalle (fácil de visualizar):**
  - Solo el gráfico ampliado (sin saturar con tablas ni listas largas).
  - Mostrar etiquetas de nota **únicamente** en puntos que varíen significativamente respecto al punto anterior.
  - Resaltar visualmente la **mayor caída** y la **mayor subida**:
    - En **Record** (historial): indicar la **materia** (o semestre) correspondiente.
    - En **Semestre/Asignatura**: indicar la **evaluación con su materia** correspondiente.
