# Logros

Logros (advancements) que añade el mod. Los de vanilla son JSON en
`data/<mod>/advancement/`: los que solo miran el inventario no necesitan código; los que
dependen de cosas del atlas (mapas dibujados, mapas guardados…) necesitan un **trigger propio**
registrado en el código común.

## Decidido

### Primer logro: «Cartógrafo de bolsillo»

- 2026-12-09: la **siguiente versión (`0.2.0`)** añade un logro al **conseguir el primer
  atlas**.
- 2026-12-09: salta al **tener el atlas en el inventario** (`inventory_changed`), como los
  logros de vanilla de «consigue X»: también si te lo dan o lo coges del suelo. Solo JSON.
- ~~2026-12-09: va en la pestaña **Aventura** de vanilla, colgando de su raíz.~~ Cambiado el
  mismo día, ver abajo.
- 2026-12-09: los logros del mod van en su **propia pestaña**, «Vanilla Atlas», visible **desde
  que entras al mundo**: la gente la mira nada más instalar el mod y no quiere los logros
  mezclados con los de vanilla. (En Aventura, además, no se veía entera hasta matar el primer
  mob.) Su raíz se consigue sola en el primer tick (`minecraft:tick`), sin aviso ni anuncio,
  con el icono del atlas y de fondo tablones de bambú. «Cartógrafo de bolsillo» cuelga
  de ella.
- 2026-12-09: se llama «**Cartógrafo de bolsillo**» / «Fabrica un atlas» (en inglés «Pocket
  Cartographer» / «Craft an atlas»), en `en_us` y `es_es`.
- 2026-12-09: tipo `task` (marco normal), con aviso emergente y anuncio en el chat.
- 2026-12-09: **sin recompensa**.

### Logros elegidos

2026-12-09: de la lista de ideas se eligen estos. Todos salen en la **`0.2.0`**, junto con
«Cartógrafo de bolsillo». Todos menos ese necesitan un trigger propio. Los nombres
están en «Nombres y textos».

1. **Primer trazo:** el atlas dibuja su **primer mapa** gastando un mapa vacío.
2. **Listo para explorar**: tener **64 mapas vacíos** en el atlas (el máximo
   que caben).
3. **Sin papel** (oculto): quedarse sin mapas vacíos cuando el atlas iba a dibujar uno.
4. **Guía de viajes:** tener en un mismo atlas, a la vez, **un mapa de cada tipo de
   destino** de vanilla. En la 26.3 son 16, uno por decoración de destino (sacado de los
   cofres, barriles, arqueología y tratos del cartógrafo del juego):
   - aldeas: llanura, desierto, sabana, nieve y taiga;
   - monumento oceánico, mansión del bosque, cámaras de desafío, templo de la jungla,
     cabaña de la bruja, ciudad antigua, pirámide del desierto, mina abandonada, ruinas
     oceánicas cálidas, **campamento abandonado** (la tienda de campaña, nuevo en 26.x) y el
     **tesoro enterrado** (la X roja).
5. **«Me cansé de explorar»** (oculto): **destruir un atlas con mapas dentro** tirándolo al
   suelo y dejando que lo destruya un **cactus**, la **lava** o el **fuego**. La explosión y el
   vacío no cuentan. Se lo lleva el **jugador que lo tiró**. Un atlas sin mapas no cuenta. Al
   romperse, sus mapas salen volando como el contenido de un bundle (ya lo hace:
   `AtlasItem.onDestroyed`).
6. **Cobertura:** tres logros:
   - cubrir un área de **3×3** mapas;
   - cubrir un área de **5×5** mapas;
   - tener **64 o más mapas** explorados en el atlas.

   Un área de N×N son N×N mapas **de la misma escala y la misma dimensión**, uno al lado del
   otro en la cuadrícula de vanilla y formando un cuadrado. En los tres, los **duplicados
   cuentan una vez**. El de 64 cuenta mapas llenos distintos de **una misma dimensión**, de
   cualquier escala.

### Árbol y tipos

- 2026-12-09: todos cuelgan de «Cartógrafo de bolsillo», en la pestaña «Vanilla Atlas».
  - «Sin papel» cuelga de «Primer trazo».
  - Cobertura en cadena: el de 3×3, luego el de 5×5 y luego el de 64 mapas.
- 2026-12-09: «Primer trazo», «Listo para explorar» y el de 3×3 son `task`; el de 5×5 es
  `goal`; «Guía de viajes» y el de 64 mapas son `challenge`. Los ocultos («Sin
  papel» y «Me cansé de explorar») no se ven en el árbol hasta conseguirlos.

### Nombres y textos

2026-12-09: «Cartógrafo de bolsillo» como arriba, y el resto:

| Logro | es_es (nombre / descripción) | en_us (nombre / descripción) |
|---|---|---|
| Primer trazo | «Primer trazo» / «Deja que un atlas dibuje un mapa nuevo» | «First Stroke» / «Let an atlas draw a new map» |
| 64 vacíos | «Listo para explorar» / «Carga un atlas con 64 mapas vacíos» | «Ready to Explore» / «Load an atlas with 64 empty maps» |
| Sin papel | «Sin papel» / «Quédate sin mapas vacíos en mitad de un viaje» | «Out of Paper» / «Run out of empty maps mid-journey» |
| Un mapa de cada destino | «Guía de viajes» / «Reúne en un atlas un mapa de cada destino» | «Travel Guide» / «Collect a map of every destination in an atlas» |
| Atlas destruido | «Me cansé de explorar» / «Tira un atlas lleno de mapas a un cactus o a la lava» | «Done Exploring» / «Throw an atlas full of maps into a cactus or lava» |
| 3×3 | «El barrio» / «Cubre un área de 3×3 mapas» | «The Neighbourhood» / «Cover a 3×3 area of maps» |
| 5×5 | «La comarca» / «Cubre un área de 5×5 mapas» | «The Region» / «Cover a 5×5 area of maps» |
| 64 mapas | «Atlas del mundo» / «Ten 64 mapas distintos de una dimensión en un atlas» | «World Atlas» / «Have 64 different maps of one dimension in an atlas» |

### Detalles

- 2026-12-09: «Guía de viajes» cuenta por **decoración** (16 tipos): los mapas de campamento
  de los 8 biomas cuentan como **un solo tipo**.
- 2026-12-09: la lista de los 16 tipos va **fija** en el código, con un **test** que comprueba
  que coincide con las decoraciones de todos los mapas de destino del juego. Si una versión
  nueva añade un tipo, el test falla y se decide si entra.
- 2026-12-09: en «Me cansé de explorar», los mapas que salen volando **se queman** si caen en
  la lava, igual que el contenido de un bundle. No se protegen.
- 2026-12-09 (al implementarlo): en «Me cansé de explorar» vale cualquier mapa dentro, también
  los vacíos: lo que cuenta es que salga algo volando. El fuego incluye el de una fogata.
  Implementado: un mixin en `ItemEntity.hurtServer` guarda el daño para saber qué lo destruyó.
- 2026-12-09: «Listo para explorar» salta al **meter el mapa vacío que llega a 64** y también
  al **tener en el inventario un atlas con 64** (por ejemplo, uno que te pasa otro jugador).

### «Atajo cartográfico»

- 2026-12-12: con el [teletransporte](teletransporte.md) llega un logro más: «**Atajo
  cartográfico**» / «Viaja con el atlas a un lugar de uno de sus mapas» («Cartographic
  Shortcut» / «Travel with an atlas to a place on one of its maps»). Cuelga de «Cartógrafo de
  bolsillo», tipo `task`, sin recompensa, con el icono de la perla de ender. Trigger propio
  `vanilla_atlas:travelled`.

### Versiones anteriores a 26.3

- 2026-12-14: en **26.1 y 26.2** no hay mapas de destino de ciudad antigua, pirámide del
  desierto, mina abandonada, ruinas oceánicas cálidas ni campamento abandonado (llegaron en
  26.3). Ahí «Guía de viajes» pide los **11 tipos** que existen; el test que compara la lista
  con los mapas del juego lo comprueba en cada versión.
- 2026-12-14: la receta del atlas y su logro de desbloqueo se generan por versión (datagen de
  Fabric en `src/generated/<versión>/`): el formato del logro cambia en 26.3.

## Abierto

- Nada por ahora.

## Ideas

Ideas no elegidas (2026-12-09). Se pueden recuperar más adelante.

- **Copia de seguridad:** meter en el atlas un mapa bloqueado en la mesa de cartografía.
- **Vista de pájaro:** abrir la vista del mapa del atlas y alejar el zoom al máximo.
- **Lluvia de papel:** tirar todos los mapas con mayúsculas + clic derecho.
- **Atlas expuesto:** poner un atlas en un marco.
- **Los tres mundos:** un atlas con mapas del Overworld, del Nether y del End.
- **Todas las escalas:** un atlas con mapas de las cinco escalas (0 a 4).
