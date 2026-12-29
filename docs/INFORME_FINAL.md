# StoryVault: informe final de la transformación

25 de diciembre de 2026

## En pocas palabras

StoryVault tiene ahora una identidad propia, una navegación más corta y las mismas herramientas de antes, rehechas, más cinco nuevas. Por el camino se encontró y corrigió una pérdida de datos real: editar un personaje lo borraba de todos sus acontecimientos.

El código compila y pasan las 535 pruebas. **Falta probarlo en un móvil de verdad**: todo se ha ejecutado y dibujado en el PC, simulando Android. La APK de depuración se generó el 29 de diciembre y tampoco se ha instalado aún en ningún dispositivo.

Antes de instalarlo sobre tus historias, lee [Problemas pendientes](#problemas-pendientes).

---

## Estado inicial

La base era buena: una sola base de datos de la que beben todas las pantallas, sin dependencias superfluas y con 480 pruebas de lógica. La interfaz no estaba a la altura.

| Herramienta | Cómo estaba |
|---|---|
| Lienzo, guion, notas, Biblioteca | Completas, con problemas de uso o de aspecto |
| Cronología | Parcial: una sola vista, que repetía cada acontecimiento en cada trama |
| Personajes y lugares | Parciales: formularios largos, sin recorrido ni apariciones |
| Relaciones | Parcial: una etiqueta y una descripción, sin mapa ni evolución |
| Proyectos | Parcial: lista plana; la portada existía en los datos, pero no se podía poner |
| Copias de seguridad | Solo de la Biblioteca; las historias no se podían guardar |
| Laboratorio guiado antiguo | Inaccesible desde la aplicación; el código sigue ahí |

## Problemas encontrados

**Graves, sobre los datos. Todos corregidos.**

1. Editar un personaje o una trama borraba sus vínculos con los acontecimientos.
2. Volver atrás justo después de escribir podía perder las últimas palabras.
3. El editor del Laboratorio descartaba el texto al salir sin guardar.
4. Abrir un borrador del Laboratorio antiguo lo habría sobrescrito. Ahora se conserva aparte.
5. Un texto de más de 2 MB en un acontecimiento impedía volver a abrir la historia.
6. Si un guardado fallaba, por ejemplo por falta de espacio, nadie se enteraba. Ahora se avisa.

**De uso y aspecto. Corregidos.**

- Los acontecimientos nuevos caían siempre en el Acto I, al final de la cronología.
- Abrir una historia la marcaba como modificada.
- Emojis como iconos, fondos lila de Material y el icono de Android por defecto.
- Las cartas del lienzo se solapaban y con muchos elementos se dibujaban todas.
- Las imágenes se cargaban en el hilo principal.
- Los botones flotantes y las portadas no tenían nombre para el lector de pantalla.

## Dirección visual: «Trama»

Una trama es a la vez un argumento y un tejido, y de ahí sale todo lo demás.

- **Color.** Tintes naturales sobre lino: añil para actuar, verdín para lo que avanza, grana para lo que pide atención. Cada historia y cada personaje conserva siempre su tinte.
- **Tipografía.** Lo que escribe el autor va con serifa; lo que dice la aplicación, sin ella.
- **Portadas.** Cada historia tiene un tejido propio, generado a partir de su identificador, si no le pones imagen.
- **Formas.** Bordes finos en lugar de sombras e iconos de línea en lugar de emojis.
- **Vocabulario.** Historia, acontecimiento, trama, lugar y vínculo, igual en todas partes.

## Rediseños, antes y después

### Inicio
| Antes | Después |
|---|---|
| ![](capturas/antes/02_inicio.jpg) | ![](capturas/despues/claro_01_inicio.jpg) |

La historia en curso ocupa el primer lugar, con lo último que tocaste. Historias, Biblioteca y Taller quedan siempre a un toque.

### Lienzo
| Antes | Después |
|---|---|
| ![](capturas/antes/03_lienzo.jpg) | ![](capturas/despues/claro_06_lienzo.jpg) |

Encuadre automático, minimapa, ordenar por actos y cartas que se simplifican al alejarse. Solo se dibuja lo que está cerca de la pantalla.

### Cronología
| Antes | Telar | Escaleta | Presencia |
|---|---|---|---|
| ![](capturas/antes/04_tiempo.jpg) | ![](capturas/despues/claro_07_telar.jpg) | ![](capturas/despues/claro_08_escaleta.jpg) | ![](capturas/despues/claro_09_presencia.jpg) |

### Personaje y vínculos
| Antes | Ficha | Recorrido | Mapa de vínculos |
|---|---|---|---|
| ![](capturas/antes/06_personaje.jpg) | ![](capturas/despues/claro_25_personaje.jpg) | ![](capturas/despues/claro_27_personaje_recorrido.jpg) | ![](capturas/despues/claro_20_vinculos.jpg) |

### Acontecimiento
| Antes | Escena | Contexto |
|---|---|---|
| ![](capturas/antes/10_evento.jpg) | ![](capturas/despues/claro_28_escena.jpg) | ![](capturas/despues/claro_29_contexto.jpg) |

### Lugares y notas
| Lugares, antes | Lugares, después | Notas, antes | Notas, después |
|---|---|---|---|
| ![](capturas/antes/07_escenarios.jpg) | ![](capturas/despues/claro_23_lugares.jpg) | ![](capturas/antes/08_notas.jpg) | ![](capturas/despues/claro_11_notas.jpg) |

### Biblioteca y guion
| Biblioteca, antes | Biblioteca, después | Guion, antes | Guion, después |
|---|---|---|---|
| ![](capturas/antes/11_biblioteca.jpg) | ![](capturas/despues/claro_02_biblioteca.jpg) | ![](capturas/antes/09_guion.jpg) | ![](capturas/despues/claro_12_guion.jpg) |

### Laboratorio
| Antes | Después |
|---|---|
| ![](capturas/antes/13_laboratorio.jpg) | ![](capturas/despues/claro_41_laboratorio.jpg) |

Es la misma plantilla de tres actos. No se ha recuperado nada del sistema guiado.

### Modo oscuro y pantalla ancha
| Panel | Telar | Editor en tableta |
|---|---|---|
| ![](capturas/despues/oscuro_05_panel.jpg) | ![](capturas/despues/oscuro_07_telar.jpg) | ![](capturas/despues/ancho_28_escena.jpg) |

## Mejoras de uso

- Retomar: el Panel de cada historia lleva directamente al último acontecimiento editado.
- Crear un acontecimiento pide solo el título; el resto es opcional y se puede añadir después.
- Todo se guarda solo mientras escribes, también en el Laboratorio.
- Editor de texto a pantalla completa, con recuento de palabras.
- La búsqueda cubre también notas, lugares y todos los campos de un personaje.
- En pantallas anchas, el texto y su contexto se ven a la vez.

## Herramientas existentes mejoradas

| Herramienta | Qué gana |
|---|---|
| Historias | Portada, sinopsis, estado (en curso, en pausa, terminada) y avance |
| Personajes | Historia personal, vínculos y recorrido por la historia |
| Vínculos | Mapa, matiz por color, evolución por etapas ligadas a acontecimientos |
| Lugares | Qué ocurre en cada uno y quién pasa por él |
| Cronología | Tres vistas, y arrastrar para reordenar |
| Biblioteca | Sigue siendo independiente de las historias; filtros y categorías más claros |
| Mezclador, Preguntas y asistente de personaje | Mismo estilo que el resto y menos pasos |

## Herramientas nuevas

1. **Panel de la historia.** Avance por actos, continuidad y dónde lo dejaste.
2. **Revisión de continuidad.** Señala causas que llegan después de su efecto, personajes olvidados y tramas sin cerrar. Solo mira lo que has escrito; no puntúa ni propone argumento.
3. **Misterios y promesas.** Qué pistas hay, dónde están y cuándo se revelan.
4. **Presencia.** Quién aparece y cuándo, de un vistazo.
5. **Copia de seguridad completa.** Historias, imágenes y Biblioteca en un archivo. Recuperarla siempre añade; nunca sustituye.

| Panel | Revisión | Misterios | Copias |
|---|---|---|---|
| ![](capturas/despues/claro_05_panel.jpg) | ![](capturas/despues/claro_13_revision.jpg) | ![](capturas/despues/claro_14_misterios.jpg) | ![](capturas/despues/claro_40_ajustes.jpg) |

**Descartadas por ahora:** facciones, árboles genealógicos, y capítulos y escenas. Las dos primeras las cubren en parte los vínculos y las etiquetas. La tercera duplicaría los actos y los acontecimientos, y merece decidirse junto con la futura metodología de escritura.

## Cambios de arquitectura

- Los guardados pasan por una cola propia que no depende de la pantalla abierta (`SaveQueue`), y los editores comparten un mismo borrador (`Draft`).
- Las escrituras ya no reemplazan filas enteras, que era la causa de la pérdida de vínculos.
- La lógica nueva (orden, revisión, avance, mapa, lienzo) está separada de la interfaz y tiene pruebas.
- Componentes visuales compartidos en `ui/components` y `ui/theme`.
- La base se lee con una ventana mayor que la de Android (`WideCursorFactory`), para los textos muy largos.
- Ninguna dependencia nueva en la aplicación. Solo para pruebas: Robolectric y la librería de pruebas de Compose.

Son 30 archivos nuevos y 46 modificados. No se ha eliminado ninguno.

## Migraciones

La base pasa de la versión 4 a la 5. **Solo añade**: sinopsis y estado de la historia, historia personal del personaje, etapas de los vínculos y misterios.

Se comprobó creando bases de las versiones 1, 2, 3 y 4 con más de 400 acontecimientos y comparando cada celda antes y después. También se abrió la aplicación entera sobre una instalación v4 con portada, retrato, tema oscuro, preferencias y borrador del Laboratorio: se conserva todo, y recorrerla no altera los datos.

| Inicio tras actualizar | Personajes tras actualizar |
|---|---|
| ![](capturas/despues/validacion_actualizada_inicio.jpg) | ![](capturas/despues/validacion_actualizada_elenco.jpg) |

Las copias antiguas de la Biblioteca se siguen pudiendo importar. El identificador, la firma, el manifiesto y los permisos no han cambiado.

## Pruebas ejecutadas

**535 pruebas, 0 fallos.** Eran 480 al empezar.

| Qué se comprobó | Resultado |
|---|---|
| Actualización desde las versiones 1 a 4 | Pasa |
| Recorrido completo en claro, oscuro y pantalla ancha | Pasa, y se revisaron las capturas |
| Escribir y volver atrás al instante; girar la pantalla | No se pierde nada |
| Copia de seguridad: ida y vuelta, archivos dañados y maliciosos | Pasa |
| Lienzo: arrastrar, desplazar y pellizcar. Telar: reordenar | Pasa |
| Historia de 600 acontecimientos y 80 personajes | Pasa; cada pantalla se abre en un tiempo similar al de una de 30 |
| Texto de 3 MB en un acontecimiento | Fallaba; corregido |
| Nombre y tamaño de los controles; contraste de colores | Fallaba en las portadas; corregido |
| Pantalla de 320 dp con letra al 180 % y móvil tumbado | Se rompían varias barras; corregido |
| Mapa de vínculos con 80 personajes | Era ilegible; ahora muestra a los 14 más unidos o el entorno de quien elijas |

Los tiempos se midieron en el PC. Sirven para comparar tamaños, no para saber cómo irá en un móvil.

Una prueba anterior se modificó a propósito: `LibraryPresentationTest.columns_adaptToWidth`, porque la Biblioteca calcula las columnas de otra forma.

## Resultados de compilación

- Variantes de depuración y de publicación: compilan sin errores.
- 6 avisos, todos por nombres de Android que han quedado anticuados. No afectan al funcionamiento.
- Android Lint: **no ejecutado**. Necesita descargar componentes, y eso requiere tu permiso.
- Prueba de migración para dispositivo (`Migration3To4InstrumentedTest`): **no ejecutada**. Necesita un dispositivo y otra descarga.

## Problemas pendientes

**Sin comprobar, porque hace falta un móvil:**

- Actualizar la aplicación sobre una instalación real.
- El teclado al escribir textos largos, y la fluidez del lienzo con los dedos.
- El selector de archivos de las copias y el selector de fotos.
- TalkBack. Se comprobó que los controles tienen nombre, no la experiencia de uso.

**Conocidos:**

- El Laboratorio guiado antiguo sigue en el código sin usarse. No se ha borrado porque es decisión tuya.
- Con la letra del sistema muy grande, el botón flotante tapa parte de la última tarjeta hasta que se desplaza la lista.
- Editar un texto de varios megabytes puede ir lento. Se abre y se conserva, pero no se midió la escritura.

## Recomendaciones

1. **Guarda una copia de los datos del móvil antes de instalar.** La versión instalada no sabe copiar historias, y Android no permite volver a la anterior sin borrar los datos. Si es una versión de depuración, en Android Studio puedes guardar la carpeta `/data/data/com.shadow.storyvault` con Device Explorer, con la aplicación cerrada.
2. Prueba primero en un dispositivo o emulador sin tus historias, y repasa la lista de arriba.
3. Autoriza la descarga de los componentes de Lint y revisa sus avisos.
4. Cuando lo hayas probado en el móvil, une la rama `rediseno-trama` a `main`.
5. Decide si se elimina el Laboratorio guiado antiguo.
6. Para la siguiente etapa: la metodología de escritura basada en libros y, con ella, capítulos y escenas.

El punto de recuperación previo a todo el trabajo está en `../StoryVault-recuperacion-2026-12-25`.
