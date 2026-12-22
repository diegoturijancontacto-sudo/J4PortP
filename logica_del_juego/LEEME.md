# Cómo funciona la oficina

## Reloj
- Cada segundo suma 1 minuto de juego, así que la noche (12 a 6 am) dura unos 6 minutos.
- Al llegar la hora a 6, pasa a la pantalla "6 am".

## Jugador
- Mira en 4 direcciones; A y D giran, con una espera entre giros.
- De frente, W sube el monitor de cámaras y S lo baja.
- Puertas izquierda y derecha: clic en su botón (mirando al frente, sin cámaras y sin estar escondido).
- Cámaras con 4 pestañas: 2.º piso, 1.er piso, ventilación y temperatura.
- Puede esconderse; SHIFT sirve para la respiración mientras está escondido.

## Enemigos
- Cada uno tiene un nivel de IA. Cada pocos segundos (Jolly 5.27, Tal 4.63, Tweetie 5.04, George 5) se tira azar de 0 a 20; si sale menor que su nivel, intenta moverse.
- Se mueven por rutas de puntos (pantalla 04, objetos "path").

## Asfixia
- La barra sube según una tasa que suman la ventilación, los avisos de temperatura y la respiración.
- Tasa >= 2: sube esa cantidad cada 0.2 s. Tasa 1: sube 1 cada 0.3 s. Tasa < 1: baja 1 cada 0.3 s.

## Cómo leer el pseudocódigo
- `nombre#12` es un objeto; el número distingue objetos con el mismo nombre.
- `.A`, `.B`... son sus variables. Un contador solo (`hour#248`) es su valor.
- `SI ...:` condiciones; debajo, acciones. La sangría indica reglas hijas.
- `?acc[..]`, `?cond[..]`, `expr##`, `sys.fn##`: sin traducir.
- Algunos nombres de instrucciones los deduje por sus parámetros y el contexto; verifícalos jugando.
- No incluye los valores iniciales de contadores y variables ni las rutas de movimiento de cada objeto.
