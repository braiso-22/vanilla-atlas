# Mod de Minecraft: carpeta de mapas

> Estado: idea. Sin diseño ni código todavía.
>
> Nombre elegido: **Vanilla Atlas**. Copia de la idea original, apuntada en
> [cajondesastre](https://github.com/braiso-22/Cajondesastre/blob/main/ideas/minecraft-carpeta-de-mapas.md).

## Problema

Los mapas de vanilla son incómodos: cada mapa es un objeto suelto, tienes que buscar
a mano el que corresponde a donde estás y cambiarlo cada vez que cruzas un borde.
Para explorar acabas con el inventario lleno de mapas y sin saber cuál es cuál.

## Idea

Una **carpeta de mapas** (un objeto nuevo) que guarda dentro muchos mapas y se lleva
en la **mano izquierda** (offhand).

- **Mapa automático:** muestra siempre el mapa guardado más cercano a tu posición,
  sin tener que elegirlo. Al cruzar de un mapa a otro cambia solo.
- **Mapas vacíos como "carga":** si metes mapas vacíos en la carpeta, se van gastando
  solos para cubrir las zonas por donde pasas y que aún no tienen mapa.
- **Espíritu vanilla:** una alternativa a JourneyMap que se sienta parte del juego.
  Nada de minimapa flotante ni waypoints mágicos: sigue haciendo falta fabricar
  mapas y explorar para tener el mundo cartografiado.

## Preguntas abiertas

- ¿Qué escala usan los mapas que crea la carpeta? ¿Fija, o la del primer mapa que metas?
- ¿Cómo se ve en la mano izquierda? ¿Como un mapa normal en offhand, o algo propio?
- ¿Cómo se sacan o reordenan mapas de la carpeta? ¿Una GUI tipo bundle o shulker?
- ¿Qué pasa en otras dimensiones (Nether, End)?
- Receta: ¿cuero + mapa? ¿libro + mapa?
- ¿Se puede combinar con la mesa de cartografía (clonar la carpeta, bloquearla…)?

## Loaders: Fabric y NeoForge a la vez

Investigado el 2026-12-08. Opciones para publicar el mismo mod en varios loaders:

- **[Architectury](https://docs.architectury.dev/api/):** plugin de Gradle (módulo
  `common` + módulos `fabric` y `neoforge`) y una API común de eventos, registros y red.
  Activo, con versiones para 26.2. Pega: el jugador tiene que instalar Architectury API.
- **[MultiLoader-Template](https://github.com/jaredlll08/MultiLoader-Template):** la misma
  estructura `common` + un módulo por loader, pero sin API intermedia; en cada loader se usa
  su API propia. No añade dependencias para el jugador, a cambio de algo más de código.
- **[Stonecutter](https://codeberg.org/stonecutter/template-multiloader):** mantiene varias
  versiones de Minecraft desde el mismo código. Se combina con lo anterior
  (p. ej. [Stonecraft](https://github.com/meza/Stonecraft) = Stonecutter + Architectury).
- **[Sinytra Connector](https://modrinth.com/mod/connector):** lo instala el jugador para
  cargar mods de Fabric en NeoForge. Sirve de parche, no como soporte oficial.

**Inclinación:** MultiLoader-Template + Stonecutter. El mod es pequeño (un objeto, su render
en la mano izquierda y lógica de mapas), así que la parte específica de cada loader será
mínima y no compensa añadir la dependencia de Architectury API. Si las diferencias entre
loaders molestan, Architectury es la alternativa. (Al final se usó la plantilla multiloader
de Stonecutter: ver «Estructura del proyecto».)

## Lenguaje: Kotlin

Decidido el 2026-12-08: el mod se escribe en **Kotlin** (y los scripts de Gradle en Kotlin DSL).

- **Runtime de Kotlin:** el mod depende de
  [Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin) en Fabric y de
  [Kotlin for Forge](https://modrinth.com/mod/kotlin-for-forge) en NeoForge. Es una dependencia
  más para el jugador (lo que se quería evitar al descartar Architectury API), pero son mods
  muy extendidos y la alternativa (meter la stdlib de Kotlin dentro del jar) da conflictos
  entre mods.
- **Mixins en Java:** Mixin no soporta bien clases escritas en Kotlin, así que las clases
  `@Mixin` serán Java mínimo que solo llama a código Kotlin. Todo lo demás, Kotlin.
- **Versión de Kotlin:** el compilador no puede ser más nuevo que el Kotlin que trae
  Kotlin for Forge (2.4.21 con la 6.5.0); Fabric Language Kotlin trae uno más nuevo y no molesta.

## Versión de Minecraft

Decidido el 2026-12-08: **26.3** en los dos loaders y **26.4** en cuanto se pueda.

Estado el 2026-12-08, comprobado en los Maven oficiales y arrancando un servidor de cada uno:

| Versión | Fabric | NeoForge |
|---|---|---|
| 26.3 | Sí | Sí (`26.3.0.119`) |
| 26.4 | Sí (Fabric API `0.169.2+26.4`) | **No:** NeoForge solo tiene `26.4.0.0-beta` y Kotlin for Forge `6.5.0` se niega a cargar en 26.4 |

El nodo `26.4-neoforge` está desactivado en `settings.gradle.kts` (sus propiedades ya están
puestas): se activa cuando salga un Kotlin for Forge para 26.4.

## Estructura del proyecto

Se usa la [plantilla multiloader de Stonecutter](https://codeberg.org/stonecutter/template-multiloader)
en lugar de la estructura `common`/`fabric`/`neoforge` de MultiLoader-Template: un solo `src/`
para todo, un script de Gradle por loader (`build.fabric.gradle.kts`, `build.neoforge.gradle.kts`)
y el código propio de cada loader entre comentarios de Stonecutter (`//? if fabric {`).
Para un mod tan pequeño es más simple, y es la plantilla que mantienen los autores de Stonecutter.

## Presentación en la web

Decidido el 2026-12-08: mostrar el mod en la página de Ktor con **vídeos**, no con el juego
ejecutándose en el navegador.

Descartado:
- **Transmitir el cliente real al navegador** (HeadlessMC + pantalla virtual + WebRTC/noVNC):
  dejaría jugar a gente que quizá no ha comprado Minecraft (probable choque con el EULA,
  sin verificar) y cada visitante necesita su propia instancia con GPU.
- **Clientes en el navegador tipo Eaglercraft:** código de Mojang descompilado, legalmente
  dudoso, y no cargan mods modernos de Fabric ni NeoForge.

Vídeos:
- **Clips cortos en bucle, uno por mecánica** (5–15 s), cada uno junto a un texto:
  1. Caminas y la carpeta en la mano izquierda cambia sola al mapa más cercano.
  2. Metes mapas vacíos y se gastan para cubrir lo que exploras.
  3. Ves la carpeta por dentro y gestionas los mapas.
- **Grabación:** OBS sobre `runClient` (cuenta offline de desarrollo, sin login), HUD limpio
  y semilla de mundo fija para que los clips sean coherentes.
- **Formato:** MP4 (H.264), 720p–1080p, sin audio, comprimido con `ffmpeg`.

En Ktor:
- `<video autoplay muted loop playsinline poster="...">`: sin `muted` y `playsinline` no se
  reproduce solo, sobre todo en móvil.
- Servir los vídeos como recursos estáticos (como el CSS y el JS de `/m90`) e instalar el
  plugin **`PartialContent`**: Safari pide los vídeos por trozos (peticiones Range) y sin él
  no los reproduce o no se pueden adelantar.
- Si un vídeo es largo o pesado, subirlo a YouTube e incrustarlo para no inflar el jar.

Para más adelante:
- **Demo 2D interactiva** en React servida por Ktor (como Cenital en `/game`): simular el
  mecanismo en un canvas, con mapas de 128×128 colores generados desde un mundo real.
- **Servidor público** al que se entra con Minecraft sin modificar (lógica en el servidor,
  con Polymer o un resource pack) y la página mostrando la dirección y un mapa en vivo.
