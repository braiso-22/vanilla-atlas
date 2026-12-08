# Gestión de mapas

## Decidido

- 2026-12-08: los mapas **se pueden sacar** del atlas.
- 2026-12-08: **meter mapas arrastrándolos** sobre el atlas en el inventario, como en el
  bundle, **sí** se permite (rectificado el mismo día).
- 2026-12-08: **clic derecho con el atlas abre su interfaz**. No se copia el clic derecho
  del bundle (sacar objetos uno a uno): esa UX no gusta en la comunidad.
- 2026-12-08: en la interfaz se ven los mapas, se sacan y se elige la **escala por defecto**
  (ver [escalas](escalas.md)).
- 2026-12-08: **sin límite** de mapas dibujados por atlas (se guardan referencias, ocupan poco);
  **como máximo 64 vacíos**.
- 2026-12-08: un atlas admite mapas de **todas las dimensiones** (ver [dimensiones](dimensiones.md)).
- 2026-12-08: arrastrando sobre el atlas se meten **mapas vacíos y dibujados**; los vacíos,
  la pila entera de golpe (los dibujados no se apilan en vanilla).
- 2026-12-08: los mapas se sacan **desde la interfaz**, no arrastrando fuera del atlas.
- 2026-12-08: **mayúsculas + clic derecho** con el atlas en la mano **tira al suelo todos
  sus mapas**, dibujados y vacíos, como vaciar un bundle.
- 2026-12-08: salen **como en el bundle**: mientras mantienes pulsado, de uno en uno y rápido;
  se puede soltar a medias.

### Interfaz

- 2026-12-08: un **hueco reservado para los mapas vacíos** (hasta 64).
- 2026-12-08: una zona de **huecos con scroll** para los mapas dibujados, que muestran el
  **dibujo del mapa** (no el icono de objeto), **ordenados según la cuadrícula de vanilla**
  y **agrupados o filtrados por escala**.
- 2026-12-08: plan B si eso no fuera viable: huecos normales con los mapas como objetos,
  ordenados por orden de creación.
- 2026-12-08: dos modos de ver los mapas:
  - **«Ver los mapas»** (para sacarlos): lista con scroll, fila a fila de norte a sur y de
    oeste a este.
  - **«Ver el mapa»**: mosaico que coloca cada mapa en su posición real, como un mapa del
    mundo que se desplaza.
- 2026-12-08: **una pestaña por escala**, que muestra solo esa escala. Se abre en la de la
  escala por defecto, y elegir pestaña cambia la escala por defecto.
- 2026-12-08: si en la escala de la pestaña **falta un mapa** de una zona pero hay mapas
  **más pequeños** que la cubren en parte, se dibujan **en su parte proporcional y medio
  transparentes**, para indicar que esa zona sí la tienes.
- 2026-12-08: solo se ven los mapas de la **dimensión actual**, con un **selector** para ver
  los de otras.
- 2026-12-08: si una pila de vacíos no cabe entera, **entra lo que cabe** (hasta 64) y el resto
  se queda en el cursor, como al juntar pilas en vanilla.

- 2026-12-08: el relleno medio transparente con mapas de otra escala solo se usa en
  **«ver el mapa»** (en la lista, cada hueco es un mapa que se puede sacar), y funciona en los
  **dos sentidos**: mapas más pequeños donde falta el grande, y la parte ampliada de un mapa
  más grande donde falta el pequeño.
- 2026-12-08: clic derecho abre **el último modo que usaste**.
- 2026-12-08: en «ver los mapas», **clic** coge el mapa con el cursor y **mayúsculas + clic**
  lo manda al inventario, como cualquier hueco de vanilla.
- 2026-12-08: en «ver el mapa» se dibuja **lo mismo que en un mapa de vanilla** (tu flecha,
  otros jugadores, estandartes y marcas) y nada más.

- 2026-12-08: también vale al revés, coger el atlas
  y hacer clic sobre un mapa. Y una **copia de un mapa que ya está dentro** se rechaza
  (suena el fallo del bundle): comparten el mismo dibujo, así que guardarla no aporta nada.

### Al implementar «ver los mapas» (paso 5a)

- 2026-12-08: las **pestañas de escala son una fila de botones** dentro de la ventana, con el
  de la escala actual sin poder pulsar (como las filas de opciones de vanilla). Unas pestañas
  sobre la ventana se salían de la pantalla en ventanas pequeñas.
- 2026-12-08: el **selector de dimensión** es un botón arriba a la derecha que pasa a la
  siguiente dimensión con mapas; empieza en la tuya.
- 2026-12-08: el **hueco de los mapas vacíos** está arriba a la derecha; vacío, muestra un
  mapa vacío desvaído. Admite mapas vacíos con clic y con mayúsculas + clic desde el
  inventario. Con mayúsculas + clic, un mapa dibujado del inventario entra en el atlas.
- 2026-12-08: con la interfaz abierta **el atlas no se puede mover** de su hueco.
- 2026-12-08: cada mapa de la lista se dibuja sobre **pergamino**: un mapa sin explorar se ve
  como papel, no como un hueco vacío. Al pasar el ratón muestra nombre y centro.
- 2026-12-08: al abrir la interfaz, el servidor manda el dibujo de **todos** los mapas del
  atlas (el cliente solo conoce los que se sostienen o están en marcos).

### Al implementar «ver el mapa» (paso 5b)

- 2026-12-08: un **botón arriba** cambia entre «Mapas» (la lista) y «Mapa» (el mosaico); el
  atlas recuerda el último.
- 2026-12-08: el mosaico **se mueve arrastrando** con el ratón.
- 2026-12-08: la **rueda del ratón hace zoom** hacia el punto bajo el cursor: cada paso dobla
  o divide a la mitad el tamaño de un mapa de la escala elegida, de 16 a 256 píxeles de
  interfaz; empieza en 64 cada vez que abres el atlas.
- 2026-12-08: el mosaico **empieza centrado en el jugador** (o en los mapas, si ves otra
  dimensión).
- 2026-12-08: los mapas de la escala elegida van **sobre pergamino y tapan** a los de otras
  escalas, que se dibujan debajo desvaídos (primero los más grandes).

## Abierto

- Nada por ahora.
