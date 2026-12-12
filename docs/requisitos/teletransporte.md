# Teletransporte con perlas de ender

Idea: con perlas de ender guardadas en el atlas, te puedes teletransportar a una zona que ya
has visitado en uno de sus mapas.

## Decidido

- 2026-12-12: el destino se elige en el modo **«Mapa»** (el mosaico, ver
  [gestión de mapas](gestion-de-mapas.md)) con **clic derecho** sobre un punto. El clic
  izquierdo sigue sirviendo para arrastrar el mosaico.
- 2026-12-12: antes de gastar la perla hay una **confirmación**: una marca en el punto, sus
  **coordenadas** (X y Z; la Y no se sabe hasta buscar dónde aterrizar) y un botón para
  teletransportarse. Un clic por error no cuesta una perla.
- 2026-12-12: solo valen los **píxeles ya descubiertos** de un mapa guardado en el atlas: ni
  el pergamino sin explorar ni los mapas de otras dimensiones.
- 2026-12-12: cuesta **1 perla por viaje**, sea cual sea la distancia, con los mismos efectos
  que lanzar una perla en vanilla: el **daño** al llegar, la pequeña probabilidad de que
  salga un **endermite** y el **tiempo de espera** de la perla. En **creativo no se gasta**
  (pero hace falta tener alguna dentro), como los mapas vacíos.
- 2026-12-12: se aterriza en la **superficie segura** del punto: el bloque sólido más alto, sin
  lava y con dos bloques de aire encima, buscando en un radio corto si el punto exacto no es
  seguro. Si no hay sitio seguro, el viaje **se rechaza sin gastar la perla**, con el sonido
  de fallo. En el **Nether** se busca por debajo del techo de bedrock.
- 2026-12-12: las perlas van en **su propio hueco**, al lado del de los mapas vacíos (arriba a
  la derecha). Vacío, muestra una **perla de ender desvaída**, igual que el mapa vacío
  desvaído de su hueco. Solo admite perlas de ender, **como máximo 16** (una pila), con clic y
  con mayúsculas + clic desde el inventario.

- 2026-12-12: las perlas se meten también **arrastrándolas sobre el atlas** en el inventario,
  como los mapas vacíos: entra lo que cabe (hasta 16) y el resto se queda en el cursor.
- 2026-12-12: **mayúsculas + clic derecho** con el atlas en la mano tira también las perlas:
  vacía el atlas entero.
- 2026-12-12: al teletransportarte **se cierra la interfaz**. Al volver a abrirla sale en
  «Mapa», el último modo usado.
- 2026-12-12: una **regla de juego**, activada por defecto. Desactivada, no sale la
  confirmación, pero las perlas se siguen pudiendo guardar. Desde 26.x las reglas de juego son
  un registro con ids en minúsculas, así que se llama `vanilla_atlas:teleport` (no
  `vanillaAtlasTeleport`): `/gamerule vanilla_atlas:teleport false`.
- 2026-12-12: los **sonidos y partículas** de una perla de vanilla: sonido de teletransporte y
  partículas de portal al salir y al llegar.
- 2026-12-12: un **logro** nuevo, «**Atajo cartográfico**» / «Viaja con el atlas a un lugar de
  uno de sus mapas» (en inglés «Cartographic Shortcut» / «Travel with an atlas to a place on
  one of its maps»), en la pestaña del atlas, colgando de «Cartógrafo de bolsillo». Tipo
  `task`, sin recompensa (ver [logros](logros.md)).

## Abierto

- Nada por ahora.
