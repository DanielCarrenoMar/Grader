# Fase 6 — Exportación local y sincronización con Google Drive

**Dificultad:** Alta  
**Orden interno recomendado:** `Tarea 11` → `Tarea 2`  
**Dependencias:**
- La **Tarea 11** define el contrato/esquema JSON versionado y los serializadores que reutilizará la **Tarea 2**.
- Conviene tener ya definidas las preferencias de `ConfigScreen` de las Fases 2, 4 y 5 (`TypeGrade` con `minToPass`, sonido, idioma, paleta de colores) para incluirlas desde la v1 del esquema JSON.

---

## Tarea 11 — Exportar e importar datos locales en JSON
- **Dificultad:** Media–Alta
- **Dependencias:** Idealmente después de las Fases 2, 4 y 5 (para que el esquema JSON v1 incluya todos los campos finales).
- **Origen:** *"Exportar datos de la app"*
- **Formato:** **JSON** (compartiendo el mismo serializador `kotlinx.serialization.json` con la sincronización y backups de Google Drive de la **Tarea 2**).
- **Alcance:** Tanto **exportar** como **importar** desde archivo local (usando Storage Access Framework / `ActivityResultContracts.CreateDocument` y `OpenDocument`).
- **Contenido del JSON:**
  - Versión de esquema (para compatibilidad/migraciones futuras).
  - Todos los semestres, asignaturas, calificaciones, subcalificaciones y tipos de nota personalizados.
  - Preferencias de configuración (`AppConfigRepository`).
- **Punto de entrada:** `ConfigScreen`.

## Tarea 2 — Sincronización automática y backups semanales con Google Drive
- **Dificultad:** Alta
- **Dependencias:** Depende directamente de la **Tarea 11** (formato/serializador JSON versionado).
- **Origen:** *"Sincronización de almacenamiento con drive"*
- **Enfoque:** Sincronización automática en segundo plano (p. ej. con `WorkManager`) al detectar cambios y/o periódicamente.
- **Estructura en Google Drive:**
  - Carpeta **`data`**: almacena el estado sincronizado actual.
  - Carpeta **`backup`**: almacena copias de seguridad **semanales** restaurables en caso de pérdida de datos.
- **Resolución de conflictos:**
  - Fusión automática conservando el **registro más actual** (requerirá timestamps de actualización por registro o estrategia de versión/última modificación).
  - Las copias semanales en `backup` permiten restauración manual si ocurre pérdida de datos.
- **Configuración externa (incluida en el plan):**
  - Crear/configurar proyecto en Google Cloud Console.
  - Habilitar Google Drive API.
  - Configurar pantalla de consentimiento OAuth y credenciales (SHA-1 debug y release).
  - Integrar dependencias de autenticación (Credential Manager / Google Identity) + Drive API + `WorkManager` en `app/build.gradle.kts`.
- **Pendiente de definir al implementar:**
  - Esquema de timestamps/tombstones (eliminaciones) para que la fusión no resucite registros borrados.
  - Política de retención de backups semanales en la carpeta `backup` (cuántas semanas conservar).
  - UI de estado de sincronización y selector de backup semanal en `ConfigScreen`.
