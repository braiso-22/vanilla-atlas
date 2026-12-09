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

### Logros elegidos para más adelante

2026-12-09: de la lista de ideas se eligen estos. Todos necesitan un trigger propio. Los nombres
son provisionales, salvo que se diga otra cosa.

1. **Primer trazo:** el atlas dibuja su **primer mapa** gastando un mapa vacío.
2. **Rellenito:** tener **64 mapas vacíos** en el atlas (el máximo que caben).
3. **Sin papel** (oculto): quedarse sin mapas vacíos cuando el atlas iba a dibujar uno.
4. **Coleccionista de tesoros:** tener en el atlas **un mapa de cada estructura** que tiene
   mapa en vanilla (los de explorador de los cartógrafos, el del tesoro…).
5. **«Me cansé de explorar»** (oculto): **destruir un atlas** tirándolo a un **cactus** o a la
   **lava**.
6. **Cobertura:** tres logros:
   - cubrir un área de **3×3** mapas;
   - cubrir un área de **5×5** mapas;
   - tener **64 o más mapas** explorados en el atlas.

## Abierto

Preguntas sobre los logros elegidos, cada una con la respuesta recomendada:

1. **¿En qué versión?** ¿Todos en la `0.2.0` con «Cartógrafo de bolsillo», o en otra?
   *Recomendado:* la `0.2.0` sale solo con «Cartógrafo de bolsillo», que no necesita código, y
   los elegidos van juntos en la `0.3.0`, que añade los triggers propios.
2. **¿Cómo se ordenan en el árbol?**
   *Recomendado:* todos cuelgan de «Cartógrafo de bolsillo». «Sin papel» cuelga de «Primer
   trazo». El de 5×5 cuelga del de 3×3, y el de 64 mapas cuelga del de 5×5. Tipos: «Primer
   trazo», «Rellenito» y el de 3×3 son `task`. El de 5×5 es `goal`. «Coleccionista de tesoros»
   y el de 64 mapas son `challenge`, con su sonido y su anuncio especiales. Los ocultos no se
   ven en el árbol hasta conseguirlos.
3. **«Coleccionista de tesoros»: ¿qué mapas cuentan?**
   *Recomendado:* uno por cada **tipo de marca de destino** de vanilla: monumento oceánico,
   mansión del bosque, cámaras de desafío, tesoro enterrado, templo de la jungla, cabaña de la
   bruja y los siete tipos de aldea. La lista exacta se saca de las decoraciones de mapa de la
   versión de Minecraft al implementarlo. Cuenta tener todos a la vez en un mismo atlas.
4. **«Me cansé de explorar»: ¿qué cuenta y quién se lo lleva?**
   *Recomendado:* cuenta que el atlas, como objeto en el suelo, se destruya por **cactus, lava
   o fuego**; la explosión y el vacío no. Se lo lleva el **jugador que lo tiró**, y vale
   aunque el atlas esté vacío.
5. **Cobertura: ¿qué es un «área» y qué es un mapa «explorado»?**
   *Recomendado:* un área de N×N son N×N mapas **de la misma escala y la misma dimensión**,
   uno al lado del otro en la cuadrícula de vanilla y formando un cuadrado. Los
   **duplicados** cuentan una vez. Un mapa explorado es cualquier mapa lleno del atlas: el de
   64 cuenta mapas distintos, sin duplicados, de cualquier escala y dimensión.

Pendiente para la siguiente tanda: nombres definitivos y textos (`en_us` y `es_es`) de los
logros elegidos.

## Ideas

Ideas no elegidas (2026-12-09). Se pueden recuperar más adelante.

- **Copia de seguridad:** meter en el atlas un mapa bloqueado en la mesa de cartografía.
- **Vista de pájaro:** abrir la vista del mapa del atlas y alejar el zoom al máximo.
- **Lluvia de papel:** tirar todos los mapas con mayúsculas + clic derecho.
- **Atlas expuesto:** poner un atlas en un marco.
- **Los tres mundos:** un atlas con mapas del Overworld, del Nether y del End.
- **Todas las escalas:** un atlas con mapas de las cinco escalas (0 a 4).
