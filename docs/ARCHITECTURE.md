# Arquitectura StoryVault V1

> **Diciembre de 2026.** Este documento describe la primera versión. Desde entonces han cambiado la navegación, la cronología, el lienzo,
> el guardado (`SaveQueue` y `Draft`), la base de datos (versión 5) y las copias de seguridad (`ProjectBackup`).
> El detalle está en [INFORME_FINAL.md](INFORME_FINAL.md).

## Qué había antes

Plantilla vacía de Android Studio: Compose + Material 3, `minSdk 29`, un `Hello Android`. Sin Room, sin navegación, sin dominio.

## Enfoque

MVVM simple, una sola fuente de verdad:

**Room → Repositorio (`VaultRepository`) → ViewModels + `Flow` → Compose**

No hay stores duplicados por pantalla. Lienzo, línea temporal, elenco, notas y guion observan las mismas tablas.

## Navegación

1. Lista de proyectos
2. Espacio de un proyecto, con pestañas: Lienzo · Tiempo · Elenco · Notas · Guion
3. Pantallas encima: selector de tipo de evento, editor de evento, ficha de personaje, editor de nota

Los actos y las líneas argumentales se gestionan desde el menú del proyecto (hojas inferiores).

## Modelo de datos (Room v1)

Entidad central: **Event**.

| Entidad | Relación |
|---|---|
| `Project` | raíz |
| `Act` | N por proyecto; `order` |
| `StoryLine` | N por proyecto; color, visible, tipo |
| `Character` | N por proyecto; imagen como ruta relativa en `filesDir/images` |
| `Event` | `canvasX/Y` independientes de `temporalOrder` |
| `event_story_lines` | N:N Event ↔ StoryLine (un evento no se duplica) |
| `event_characters` | N:N Event ↔ Character |
| `Note` | `canvasX/Y` opcionales (lista y/o lienzo) |
| `Connection` | Event → Event; V1: `generic` / `causal` |
| `character_relationships` | Character ↔ Character; etiqueta libre |

El **guion no tiene tabla**. `ScriptFormatter` deriva texto plano de título + desarrollo, agrupado por acto, ordenado por `temporalOrder`.

## Persistencia

- Base: `storyvault.db` (Room 2.8, schema exportado en `app/schemas`)
- Preferencias DataStore: tema (sistema/claro/oscuro) y último proyecto
- Imágenes: Photo Picker (`PickVisualMedia`) → copia JPEG a almacenamiento interno. Se guarda una ruta relativa (`images/uuid.jpg`), no un URI frágil de la galería
- Al borrar evento: conexiones y cruces. Al borrar personaje: relaciones y cruces. Al borrar StoryLine: **no se borran eventos**; se reasignan a la principal si quedan huérfanos. Al borrar proyecto: CASCADE

Versión 1: proyecto nuevo, sin migraciones complejas. Añadir columnas más adelante = incrementar `version` + `Migration`.

## Lienzo

Implementación propia en Compose, **sin librería de tablero**:

- Coordenadas persistidas en el evento/nota
- Un detector de gestos a nivel de tablero (hit-test): 1 dedo vacío = pan; 1 dedo en carta (tras slop) = arrastre; 2 dedos = pinch zoom alrededor del centroide
- Botones + / − / porcentaje (reset 100%)
- Rejilla sutil; las cartas no encajan en celdas; al soltar hay un snap pequeño (8 dp)
- Tap selecciona (no abre el editor). Arrastrar no abre el editor. Abrir = botón de la barra
- Conexiones: líneas/flechas; causal continua, genérica discontinua

## Línea temporal

Las mismas entidades `Event` que el lienzo y el guion. No hay `TimelineEvent`.

**Cómo obtiene los eventos.** `WorkspaceViewModel` observa `VaultRepository.observeEvents(projectId)`, que junta `events` con `event_story_lines` y `event_characters`. La pestaña Tiempo pinta esa lista.

**Orden (`temporalOrder`).** Entero compacto `0..n-1` en la fila `events`, independiente de `canvasX/Y`. Desempate estable: `createdAt`, luego `id`. Reordenar con chevrones reescribe toda la secuencia; el guion usa el mismo comparador.

**Event ↔ StoryLine.** Relación N:N en `event_story_lines`. Un evento puede pintarse en varias líneas; el `id` es el mismo. Al crear un evento se asigna siempre la StoryLine `main` («Historia principal») en la misma transacción. Al abrir un proyecto, `ensureTimelineIntegrity` reasigna huérfanos a esa línea y garantiza que exista una `main`.

**Sin línea.** Si un evento se queda sin StoryLine (el usuario las desmarca todas), no desaparece: se muestra en la pista «Sin línea». Ocultar una línea solo oculta sus marcas en esa pista; si el evento pertenece a otra línea visible, sigue ahí.

**Actos.** Cabecera `ACTO I / II / III` sobre tramos consecutivos del mismo `actId`. Borrar una StoryLine no borra eventos: se quita la asociación y, si quedan huérfanos, vuelven a la principal.

## Color

`NarrativePalette`: la **categoría** fija el matiz; la **importancia** (5 niveles) cambia intensidad del mismo matiz. Tema claro/oscuro propio (sin Material You dinámico, para no pelearse con los colores narrativos).

## Texto enriquecido

Markup ligero en `developmentText`: `**negrita**`, `*cursiva*`, `# ` encabezado, `- ` lista. Autoguardado con debounce y al salir.

## Decisiones técnicas

- Sin Hilt: `AppContainer` + `Application`
- Sin Coil: `BitmapFactory` / `ImageDecoder` sobre ficheros internos
- Sin librería de canvas: más estable y sin dependencia extra
- Un repositorio (`VaultRepository`) en V1; no hay abstracciones genéricas sin uso
- UI en español
