# Publicación

## Decidido

- ~~2026-12-09: se publica en **Modrinth**, de momento **solo Fabric** (26.3 y 26.4). NeoForge
  compila pero no se ha probado en el juego; se publicará cuando se pruebe.~~
- 2026-12-09: se publica en **Modrinth** para **Fabric** (26.3 y 26.4) y, desde la `0.3.0`,
  también para **NeoForge 26.3**, ya probado en el juego (carga, dibuja mapas y da los
  logros). Necesita Kotlin for Forge. ~~NeoForge 26.4 espera a que salga Kotlin for Forge para
  26.4.~~
- 2026-12-12: **NeoForge 26.4** se publica desde la `0.3.1`, probado en el juego. Necesita
  Kotlin for Forge `6.6.0` o más nuevo.
- 2026-12-09: el **icono** del mod y de la página de Modrinth es la textura del objeto atlas
  ampliada a 512×512 sin suavizado (`assets/vanilla_atlas/icon.png`).
- 2026-12-09: autor `braiso-22`, con contacto `braisfv22@gmail.com` en los metadatos del mod.
- 2026-12-09: la descripción de Modrinth es el **README** hasta «Development», en inglés, con
  **GIFs** de los vídeos de `scripts/record-videos.sh` (en `docs/media/`). La pipeline la
  actualiza en cada versión.
- 2026-12-12: la descripción de Modrinth también se actualiza **sin sacar versión**, cuando
  cambian el README o sus imágenes en `main` (`.github/workflows/modrinth-description.yml`, con
  la API de Modrinth). El texto lo genera `scripts/modrinth-description.sh`, el mismo que usa
  `publishMods` en cada versión.
- 2026-12-09: un **CHANGELOG.md** con una sección `## <versión>` por versión.
- 2026-12-09: se publica **solo con GitHub Actions**: al hacer push a `main`, si `mod.version`
  no tiene tag `v<versión>`, se sube a Modrinth y se crea el tag y la release de GitHub. Las
  versiones con `-alpha`/`-beta` salen como alpha/beta.
- 2026-12-09: los push y PR que **solo cambian Markdown** (`**.md`) o `docs/` **no lanzan** la
  pipeline (ni build ni publicación). Si un push mezcla docs con código, se lanza entera.
  Para publicar hace falta cambiar `mod.version`, que no es Markdown, así que no se pierde
  ninguna versión.
- 2026-12-09: el marco muestra la textura del atlas (comprobado en el juego).

- 2026-12-09: un push a `main` **solo publica si cambia `mod.version`** (si su tag
  `v<versión>` aún no existe). Con cambios de código sin subir la versión, solo se compila y
  se pasan los tests. Se pueden acumular cambios en `main` y publicar cuando se quiera
  subiendo la versión.

### Números de versión

- 2026-12-09: **versionado semántico** `MAJOR.MINOR.PATCH`. La versión de Minecraft no va en
  el número del mod: va aparte en el nombre del jar (`…-0.2.0+26.3.jar`), así que sacar el mod
  para otra versión de Minecraft no cambia la suya.
- 2026-12-09: mientras sea **0.x**: **MINOR** (`0.2.0`) cuando se añade algo, **PATCH**
  (`0.2.1`) solo arreglos. `-alpha`/`-beta` solo para probar algo antes de una versión
  normal.
- 2026-12-09: se pasa a la **1.0.0** cuando se cumple todo esto:
  1. el **formato guardado** del atlas no va a cambiar sin migración (los mundos quedan a
     salvo);
  2. las funciones de [la idea](../idea.md) están hechas y probadas en el juego: mapa
     automático, mapas vacíos como carga, gestión de mapas, dimensiones y mesa de
     cartografía;
  3. **NeoForge** publicado, o descartado a propósito;
  4. ningún fallo conocido que **pierda mapas** o borre contenido del atlas;
  5. la interfaz y las teclas no van a cambiar de forma notable.
- 2026-12-09: después de la 1.0.0: **MAJOR** solo si se rompe algo (formato guardado sin
  migración, quitar una función), **MINOR** funciones nuevas, **PATCH** arreglos.

## Abierto

- ~~La galería de Modrinth se sube a mano (la pipeline no la toca): capturas en `docs/media/*.png`.~~
- 2026-12-12: la **galería de Modrinth** la sube un workflow (`.github/workflows/modrinth-gallery.yml`)
  cuando cambia `docs/media/` en `main`: son los **GIFs del README**, en su orden, listados con
  título y descripción en `docs/media/gallery.tsv`; el primero va destacado. Sustituye todas las
  imágenes que hubiera (lo que no está en la lista desaparece de la galería).
