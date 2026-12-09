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
- 2026-12-09: va en la pestaña **Aventura** de vanilla, colgando de su raíz.
- 2026-12-09: se llama «**Cartógrafo de bolsillo**» / «Fabrica un atlas» (en inglés «Pocket
  Cartographer» / «Craft an atlas»), en `en_us` y `es_es`.
- 2026-12-09: tipo `task` (marco normal), con aviso emergente y anuncio en el chat.
- 2026-12-09: **sin recompensa**.

### Logros elegidos

2026-12-09: de la lista de ideas se eligen estos. Todos salen en la **`0.2.0`**, junto con
«Cartógrafo de bolsillo». Todos menos ese necesitan un trigger propio. Los nombres son
provisionales salvo que se diga otra cosa.

1. **Primer trazo:** el atlas dibuja su **primer mapa** gastando un mapa vacío.
2. **Listo para explorar** (nombre decidido): tener **64 mapas vacíos** en el atlas (el máximo
   que caben).
3. **Sin papel** (oculto): quedarse sin mapas vacíos cuando el atlas iba a dibujar uno.
4. **Coleccionista de tesoros:** tener en un mismo atlas, a la vez, **un mapa de cada tipo de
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

- 2026-12-09: todos cuelgan de «Cartógrafo de bolsillo», en la pestaña Aventura.
  - «Sin papel» cuelga de «Primer trazo».
  - Cobertura en cadena: el de 3×3, luego el de 5×5 y luego el de 64 mapas.
- 2026-12-09: «Primer trazo», «Listo para explorar» y el de 3×3 son `task`; el de 5×5 es
  `goal`; «Coleccionista de tesoros» y el de 64 mapas son `challenge`. Los ocultos («Sin
  papel» y «Me cansé de explorar») no se ven en el árbol hasta conseguirlos.

## Abierto

Preguntas, cada una con la respuesta recomendada:

1. **Nombres y textos** (`es_es` / `en_us`):
   *Recomendado:*

   | Logro | es_es | en_us |
   |---|---|---|
   | Primer trazo | «Primer trazo» / «Deja que un atlas dibuje un mapa nuevo» | «First Stroke» / «Let an atlas draw a new map» |
   | 64 vacíos | «Listo para explorar» / «Carga un atlas con 64 mapas vacíos» | «Ready to Explore» / «Load an atlas with 64 empty maps» |
   | Sin papel | «Sin papel» / «Quédate sin mapas vacíos en mitad de un viaje» | «Out of Paper» / «Run out of empty maps mid-journey» |
   | Coleccionista | «Guía de viajes» / «Reúne en un atlas un mapa de cada destino» | «Travel Guide» / «Collect a map of every destination in an atlas» |
   | Atlas destruido | «Me cansé de explorar» / «Tira un atlas lleno de mapas a un cactus o a la lava» | «Done Exploring» / «Throw an atlas full of maps into a cactus or lava» |
   | 3×3 | «El barrio» / «Cubre un área de 3×3 mapas» | «The Neighbourhood» / «Cover a 3×3 area of maps» |
   | 5×5 | «La comarca» / «Cubre un área de 5×5 mapas» | «The Region» / «Cover a 5×5 area of maps» |
   | 64 mapas | «Atlas del mundo» / «Ten 64 mapas distintos de una dimensión en un atlas» | «World Atlas» / «Have 64 different maps of one dimension in an atlas» |

2. **Coleccionista: campamentos.** Los mapas de campamento apuntan a 8 biomas distintos, pero
   todos tienen la misma decoración. ¿Cuentan como un solo tipo?
   *Recomendado:* sí, se cuenta por **decoración** (16 tipos), no por bioma.
3. **Coleccionista: versiones futuras.** ¿La lista de tipos va fija o se saca del juego?
   *Recomendado:* una lista **fija** de decoraciones en el código, con un test que compruebe
   que coincide con las decoraciones de todos los mapas de destino del juego. Así, si una
   versión nueva añade un tipo, el test falla y se decide si entra.
4. **Me cansé de explorar: ¿se queman también los mapas?** En la lava los mapas que salen
   volando caen en la lava y se queman, igual que el contenido de un bundle.
   *Recomendado:* sí, como en vanilla; no se protegen.
5. **Listo para explorar: ¿cuándo salta?**
   *Recomendado:* al meter el mapa vacío que llega a 64 y también al tener en el inventario
   un atlas con 64 (por ejemplo, uno que te pasa otro jugador).

## Ideas

Ideas no elegidas (2026-12-09). Se pueden recuperar más adelante.

- **Copia de seguridad:** meter en el atlas un mapa bloqueado en la mesa de cartografía.
- **Vista de pájaro:** abrir la vista del mapa del atlas y alejar el zoom al máximo.
- **Lluvia de papel:** tirar todos los mapas con mayúsculas + clic derecho.
- **Atlas expuesto:** poner un atlas en un marco.
- **Los tres mundos:** un atlas con mapas del Overworld, del Nether y del End.
- **Todas las escalas:** un atlas con mapas de las cinco escalas (0 a 4).
