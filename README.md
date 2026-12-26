# Turno de Noche

Juego de terror para Android hecho con LibGDX y basado en la plantilla y los pseudocodigos suministrados. Incluye ocho noches con progreso guardado, recorrido, ascensor con ocho pisos, oficina, monitor con 25 ubicaciones, noche personalizada, guia, prueba de audio, secuencia de susto, derrota y supervivencia hasta las 6 AM.

La simulacion de oficina integra once perfiles de IA, bloqueo de puertas, bateria, linterna, escondite y respiracion, temperatura de cuatro pisos, ventilacion y override. Incluye la prueba de audio estereo del menu y la interrupcion de camara de Antonette. Las texturas se cargan de forma selectiva durante el juego; no se suben simultaneamente las 3044 imagenes a la GPU.

Este port sigue en desarrollo: varias rutas y condiciones de enemigos son aproximaciones y aun no representa todos los eventos del pseudocodigo original.

## Controles

- **A / D:** girar en la oficina, cambiar de camara o recorrer el pasillo.
- **Espacio:** subir o bajar el monitor; avanzar desde el recorrido o ascensor.
- **W:** acercarte en la oficina o entrar desde el pasillo/ascensor.
- **S:** esconderte o salir del escondite.
- **Q:** mantener la linterna; consume bateria y puede detener una amenaza cercana.
- **Shift:** aguantar la respiracion mientras estas escondido.
- **Puerta izq. / Puerta der.:** bloquear las entradas laterales desde la vista frontal.
- **Controles tactiles:** todas las acciones principales tienen botones en pantalla.

La partida dura seis minutos. La configuracion de noche personalizada permite ajustar de 0 a 20 la IA de los once perfiles.

## Preparar y distribuir todos los recursos

Con `sprites/`, `audios_juego/` y `hotspots.json` junto al proyecto:

```sh
bash scripts/setup-assets.sh
```

El script valida y copia los 3044 PNG, los 80 audios originales y las 3044 coordenadas de hotspots a `android/assets/`. El APK incorpora el paquete completo de recursos, aunque la partida solo carga las texturas que necesita para la escena actual.

Para generar el paquete que se adjunta a un GitHub Release:

```sh
bash scripts/package-assets.sh
```

Adjunta `game-assets.zip` al Release que usara Actions. El archivo contiene todos los sprites, audios y hotspots; por el tamano de la biblioteca, el ZIP y el APK resultante son grandes. Para descargar el paquete desde Releases:

```sh
ASSET_REPO=propietario/repositorio bash scripts/setup-assets.sh
```

Se usa el Release mas reciente; `ASSET_TAG=nombre-del-tag` permite elegir uno concreto. Actions necesita que `game-assets.zip` este publicado en Releases antes de iniciar la compilacion.

## Compilar

Requiere JDK 17 y Gradle 8.11.1:

```sh
gradle --no-daemon :core:test :android:assembleDebug
```

El workflow de GitHub Actions prepara los recursos, ejecuta las pruebas de simulacion y compila el APK debug. LibGDX incluye los nativos Android por ABI durante el ensamblado.
