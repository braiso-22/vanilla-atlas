# Mapas vacíos (creación automática)

## Decidido

- 2026-12-08: los mapas vacíos guardados en el atlas se gastan solos para crear mapas
  de las zonas sin mapa por las que pasas (idea original).
- 2026-12-08: solo se gastan con el atlas **en una mano** (cualquiera de las dos),
  no llevándolo en el inventario.
- 2026-12-08: los mapas creados son **de escala 0** (ver [escalas](escalas.md)) y de la
  **dimensión actual** (ver [dimensiones](dimensiones.md)).
- 2026-12-08: los mapas nuevos siguen la **cuadrícula de vanilla**, exactamente como al usar
  un mapa vacío a mano: encajan entre sí y con los hechos a mano.
- 2026-12-08: un atlas guarda **como máximo 64 mapas vacíos** (una pila), en un hueco
  reservado de la interfaz (ver [gestión de mapas](gestion-de-mapas.md)).

- 2026-12-08: mientras exploras solo se actualiza **el mapa que muestra el atlas**, igual que
  un mapa en la mano en vanilla. Los demás mapas guardados no se dibujan aunque cubran la zona.

- 2026-12-08: solo se gasta un vacío si **ningún mapa guardado cubre la posición, de ninguna
  escala**: un mapa grande ya cuenta como «zona con mapa».
- 2026-12-08: en **creativo no se gastan**, como en vanilla (pero hace falta tener alguno dentro).

## Abierto

- Nada por ahora.
