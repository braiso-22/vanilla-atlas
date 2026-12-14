# Plantilla común

Normas que comparten todos los mods hechos con `braiso-22/minecraft-mod-template`. Este archivo
viene de la plantilla (`scripts/sync-template.sh`): se cambia allí.

## Decidido

- 2026-12-13: las normas comunes viven en un **repo plantilla** de GitHub
  (`braiso-22/minecraft-mod-template`, público y marcado como *template*), sacado de
  Vanilla Atlas. No en `~/.claude/CLAUDE.md` (afectaría a proyectos que no son mods y no queda
  versionado) ni, de momento, en un plugin de Claude Code (tendría sentido a partir del tercer mod).
- 2026-12-13: la plantilla trae un **mod de ejemplo mínimo** (`example_mod`, un palo de cuentas)
  que compila en Fabric y NeoForge con un dominio de ejemplo, el test de la norma del dominio y un
  game test.
- 2026-12-13: el `CLAUDE.md` de cada mod tiene un **bloque común** entre
  `<!-- plantilla:inicio -->` y `<!-- plantilla:fin -->`, igual en todos, y debajo la parte del mod.
- 2026-12-13: los cambios de la plantilla llegan a cada mod con **`scripts/sync-template.sh`**:
  copia los ficheros compartidos y el bloque común y lo deja en una rama `plantilla/<fecha>` para
  revisarlo. Lo propio de cada mod está en `stonecutter.properties.toml` (id, nombre, paquete,
  versiones, ID de Modrinth), `src/` y `docs/`, así que los scripts de build son iguales en todos.
- 2026-12-13: **versiones**: todas las 26.x (el código ya no está ofuscado), en Fabric y NeoForge.
  ~~Bajar hasta 1.21~~: se descartó por el coste (ofuscación, Java 21, registro de items, modelos,
  formatos de datagen y pantallas cambian entre 1.21.x).
- 2026-12-13: **una build por drop** (26.1, 26.2…), con un rango de compatibilidad que cubre todos
  sus parches; `mod.mc_build` elige el parche contra el que se compila.
- 2026-12-13: **datagen** (cuando un mod lo use) solo con Fabric, una vez por versión de Minecraft,
  guardando lo generado en git; NeoForge usa lo de su misma versión.
- 2026-12-14: lo generado va en **`src/generated/<drop>/`** (p. ej. `src/generated/26.3/`), que los dos
  loaders de ese drop usan como recursos. El build activa el datagen de Fabric si `fabric.mod.json`
  tiene un entrypoint `fabric-datagen`: `./gradlew :<versión>-fabric:runDatagen`. La caché
  (`.cache/`) no se guarda.
- 2026-12-13: **dominio separado**, en los mods con reglas propias: paquete `<paquete>.domain` sin
  imports de Minecraft, Mojang ni loaders y sin comentarios de Stonecutter, con tests JUnit
  normales. Lo comprueba `DomainRuleTest`, que lee el código compartido (`src/main`). En Vanilla
  Atlas se extrae poco a poco, al tocar cada parte.
- 2026-12-13: **CI**: build, tests unitarios y game tests en cada versión de Fabric. Los client game
  tests solo en local (abren ventana).
- 2026-12-13: **publicación** en Modrinth desde GitHub Actions al subir `mod.version` en `main`,
  solo si `publish.modrinth_id` tiene valor.

- 2026-12-14: probado en local con Fabric API `0.169.4` (26.3 y 26.4) y NeoForge `26.4.0.25-beta`:
  build y game tests en las cuatro 26.x, y el mod carga en servidores NeoForge 26.1, 26.2, 26.3 y
  26.4.
- 2026-12-14: **shift-clic en client tests**: la entrada simulada de Fabric API hace los clics sin
  modificadores y las pantallas leen Shift de ahí, así que mantener Shift no sirve. Va un
  `ClientCompat.kt` compartido (copiado a `<paquete>.gametest`) con `shiftClick()` y
  `currentScreen` (la pantalla abierta, que cambia de sitio en 26.2). Visto en Mixed Meals.

## Abierto

- Nada de momento.
