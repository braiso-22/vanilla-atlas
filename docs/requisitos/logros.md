# Logros

Logros (advancements) que añade el mod. Los de vanilla son JSON en
`data/<mod>/advancement/`: los que solo miran el inventario no necesitan código; los que
dependen de cosas del atlas (mapas dibujados, mapas guardados…) necesitan un **trigger propio**
registrado en el código común.

## Decidido

- 2026-12-09: la **siguiente versión** añade un logro al **conseguir el primer atlas**.

## Abierto

Preguntas sobre el primer logro, cada una con la respuesta recomendada:

1. **¿Cuándo salta?** ¿Al fabricarlo (`recipe_crafted`) o al tenerlo en el inventario
   (`inventory_changed`)?
   *Recomendado:* al tenerlo en el inventario, como los logros de vanilla de «consigue X»
   (salta también si te lo dan o lo coges del suelo, y no necesita código).
2. **¿En qué pestaña?** ¿En una pestaña propia de Vanilla Atlas o dentro de una de vanilla?
   *Recomendado:* dentro de la pestaña **Aventura** de vanilla, colgando de la raíz: encaja con
   el espíritu vanilla y no añade una pestaña para uno o pocos logros. Si llegan a ser
   muchos, se pasan a una pestaña propia.
3. **¿Nombre y descripción?**
   *Recomendado:* «Cartógrafo de bolsillo» / «Fabrica un atlas» (en inglés «Pocket
   Cartographer» / «Craft an atlas»), en `en_us` y `es_es` como el resto del mod.
4. **¿Tipo y aviso?** ¿`task`, `goal` o `challenge`; se anuncia en el chat?
   *Recomendado:* `task` (marco normal), con aviso emergente y anuncio en el chat, como la
   mayoría de logros de vanilla.
5. **¿Recompensa?**
   *Recomendado:* ninguna. Vanilla casi nunca da recompensas por logros. (Aparte: que la
   receta del atlas se desbloquee en el libro de recetas al conseguir cuero o un mapa vacío es
   otro tema, para [receta](receta.md).)

Y para cuando se cierren: ¿qué versión es? *Recomendado:* `0.2.0`.

## Ideas

Posibles logros para versiones futuras. No están decididos; cada uno, al elegirlo, pasa a
«Abierto» con sus preguntas. Entre paréntesis, si basta con JSON o necesita un trigger propio.

- **Primer trazo:** el atlas dibuja su primer mapa gastando un mapa vacío. (Trigger propio.)
- **Biblioteca de mapas:** tener un atlas con 16 mapas llenos; un segundo nivel con 64
  (`challenge`). (Trigger propio o predicado de componentes del atlas.)
- **Los tres mundos:** un atlas con mapas del Overworld, del Nether y del End. Encaja con
  [dimensiones](dimensiones.md). (Trigger propio.)
- **Todas las escalas:** un atlas con mapas de las cinco escalas (0 a 4). Encaja con
  [escalas](escalas.md). (Trigger propio.)
- **Sin papel:** quedarse sin mapas vacíos mientras el atlas intentaba dibujar una zona nueva.
  Logro de humor, oculto hasta conseguirlo. (Trigger propio.)
- **Tesoro archivado:** meter un mapa de explorador (de un cartógrafo aldeano) o un mapa del
  tesoro en el atlas. (Trigger propio.)
- **Copia de seguridad:** meter en el atlas un mapa bloqueado en la mesa de cartografía.
  Encaja con [mesa de cartografía](mesa-de-cartografia.md). (Trigger propio.)
- **Vista de pájaro:** abrir la vista del mapa del atlas y alejar el zoom al máximo. (Trigger
  propio, lo dispara el servidor al recibir la vista abierta, o se descarta si es solo cliente.)
- **Lluvia de papel:** tirar todos los mapas con mayúsculas + clic derecho. Oculto. (Trigger
  propio.)
- **Atlas expuesto:** poner un atlas en un marco. (Trigger de vanilla
  `item_used_on_block` no sirve para marcos, que son entidades: probablemente
  `player_interacted_with_entity`, solo JSON.)
- **Explorador incansable:** que los mapas de un atlas cubran una zona grande, p. ej. 25 mapas
  de escala 0 (5×5). `challenge`. (Trigger propio.)
