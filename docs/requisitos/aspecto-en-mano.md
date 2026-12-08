# Aspecto en la mano

## Decidido

- 2026-12-08: en la mano izquierda el atlas **se ve como un mapa normal** de vanilla,
  mostrando el mapa elegido (ver [escalas](escalas.md)).
- 2026-12-08: si **ningún mapa guardado cubre la posición** (y no quedan mapas vacíos que
  gastar), se muestra **el mapa guardado más cercano**, aunque no incluya al jugador.
  Se mide por la **distancia al borde** del mapa, entre todas las escalas; si empatan,
  decide la escala por defecto (ver [escalas](escalas.md)).
- 2026-12-08: si no hay nada que mostrar (ningún mapa de la dimensión actual ni mapas
  vacíos), en la mano se ve **el propio objeto atlas**, no un mapa.
- 2026-12-08: como objeto (inventario, suelo, marco) tiene **textura propia**: una carpeta de
  cuero con un mapa asomando.

- 2026-12-08: en la **mano derecha** y con **las dos manos** funciona **igual que un mapa en
  vanilla** (en la derecha se ve en grande; con la otra mano vacía, se sujeta con las dos).

## Abierto

Comprobado en el juego (2026-12-08, Fabric 26.3): se ve el mapa en la mano izquierda, la derecha
y a dos manos, cambia solo al caminar y suena el paso de página.

- 2026-12-08: al cambiar de mapa, la mano hace la animación de «volver a sacar el objeto». **Se
  deja**: acompaña al paso de página.
- En NeoForge, sin nada que mostrar puede verse un mapa en blanco en vez del objeto atlas
  (sin comprobar).
- En un marco, el atlas se ve como el mapa que mostraba (vanilla decide por `map_id`), no con
  su textura propia. 2026-12-08: **se mantiene el requisito** (textura propia); falta arreglarlo.
