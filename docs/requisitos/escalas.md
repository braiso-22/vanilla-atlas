# Escalas de los mapas

## Decidido

- 2026-12-08: un atlas puede guardar **mapas de varias escalas mezcladas**.
- 2026-12-08: el atlas tiene una **escala por defecto** que funciona como **preferencia**:
  - si un mapa de esa escala cubre la posición, se muestra ese;
  - si no, el de la escala más cercana que la cubra;
  - si empatan (una por encima y otra por debajo), **el más detallado** (la escala menor).
- 2026-12-08: la escala por defecto **se elige en la interfaz del atlas**
  (ver [gestión de mapas](gestion-de-mapas.md)).
- 2026-12-08: los mapas que crea el atlas al gastar mapas vacíos son **siempre de escala 0**,
  como en vanilla; para ampliarlos se sacan y se usan en la mesa de cartografía.
  La escala por defecto solo afecta a qué mapa se muestra.
- 2026-12-08: si varios mapas de la misma escala cubren la posición, se muestra el que tiene
  el **centro más cerca** del jugador. Con la cuadrícula de vanilla dos mapas de la misma
  escala no se solapan a medias: solo coinciden si son **duplicados** de la misma zona.
- 2026-12-08: entre **duplicados** (mismo sitio y escala) se muestra el **actualizado más
  recientemente**.

## Abierto

- Nada por ahora.
