# Publicación

## Decidido

- 2026-12-09: se publica en **Modrinth**, de momento **solo Fabric** (26.3 y 26.4). NeoForge
  compila pero no se ha probado en el juego; se publicará cuando se pruebe.
- 2026-12-09: el **icono** del mod y de la página de Modrinth es la textura del objeto atlas
  ampliada a 512×512 sin suavizado (`assets/vanilla_atlas/icon.png`).
- 2026-12-09: autor `braiso-22`, con contacto `braisfv22@gmail.com` en los metadatos del mod.
- 2026-12-09: la descripción de Modrinth es el **README** hasta «Development», en inglés, con
  **GIFs** de los vídeos de `scripts/record-videos.sh` (en `docs/media/`). La pipeline la
  actualiza en cada versión.
- 2026-12-09: un **CHANGELOG.md** con una sección `## <versión>` por versión.
- 2026-12-09: se publica **solo con GitHub Actions**: al hacer push a `main`, si `mod.version`
  no tiene tag `v<versión>`, se sube a Modrinth y se crea el tag y la release de GitHub. Las
  versiones con `-alpha`/`-beta` salen como alpha/beta.
- 2026-12-09: los push y PR que **solo cambian Markdown** (`**.md`) o `docs/` **no lanzan** la
  pipeline (ni build ni publicación). Si un push mezcla docs con código, se lanza entera.
  Para publicar hace falta cambiar `mod.version`, que no es Markdown, así que no se pierde
  ninguna versión.
- 2026-12-09: el marco muestra la textura del atlas (comprobado en el juego).

## Abierto

- Probar NeoForge en el juego (¿se ve un mapa en blanco sin nada que mostrar?) antes de
  publicarlo.
- La galería de Modrinth se sube a mano (la pipeline no la toca): capturas en `docs/media/*.png`.
