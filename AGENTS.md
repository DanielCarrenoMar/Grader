# Project Guidelines

## Testing

- **No ejecutar automáticamente tests que requieran dispositivo físico o emulador** (tests instrumentados en `app/src/androidTest/`, tareas de Gradle como `connectedAndroidTest`, `connectedDebugAndroidTest`, `connectedCheck`, o comandos `adb` para correr tests).
- Estos tests **solo pueden ejecutarse con permiso explícito del usuario** en cada ocasión.
- Los tests unitarios locales de JVM (`./gradlew :app:testDebugUnitTest`) sí pueden ejecutarse normalmente para verificar cambios.
