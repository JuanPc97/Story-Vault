# StoryVault V1

App Android local-first para construir una historia de forma visual (lienzo, línea temporal, personajes, notas) y ver los **mismos datos** como guion de trabajo.

No hay backend, cuentas, IA, anuncios ni analítica. Todo vive en el dispositivo.

## Requisitos

- Android Studio reciente (AGP 9 / JDK 21 del daemon)
- Un emulador o dispositivo con **Android 10 (API 29)** o superior

## Cómo ejecutar

1. Abre la carpeta `StoryVault` en Android Studio.
2. Espera a que Gradle sincronice.
3. Pulsa **Run** en `app`.

Desde terminal (PowerShell), en la raíz del proyecto:

```powershell
.\gradlew.bat :app:assembleDebug
```

El APK queda en `app\build\outputs\apk\debug\app-debug.apk`.

## Cómo probar el concepto (rápido)

1. En la lista de proyectos, pulsa **Crear proyecto de ejemplo**.
2. Ábrelo: verás el lienzo con eventos, notas y flechas.
3. Pellizca para zoom; arrastra el fondo para pan; arrastra una carta para moverla (no abre el editor).
4. Toca una carta → barra inferior → **lápiz** para editar.
5. Pasa a **Tiempo**: los mismos eventos del lienzo, en orden narrativo, sobre cada línea argumental. Un evento en varias líneas no se duplica en la base de datos.
6. Reordena con las flechas junto a cada evento: el lienzo no cambia de sitio.
7. Abre **Guion**: texto generado solo con título + desarrollo, por actos y orden temporal.
8. Cierra la app y vuelve a abrirla: los datos siguen ahí.

Proyecto de ejemplo: *La estación de las tres campanas* (ficción original, no una historia real de usuario).

## Documentación

- [Arquitectura y modelo de datos](docs/ARCHITECTURE.md)
- [Sugerencias futuras](docs/FUTURE.md) — no implementadas
