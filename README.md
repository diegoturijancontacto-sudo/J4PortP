# Turno de Noche

Prototipo de supervivencia en primera persona para Android, creado con LibGDX. La partida dura seis minutos: observa las camaras, administra la bateria, cierra las puertas cuando haga falta y escondete para sobrevivir hasta las 6 AM.

## Controles

- **A / D:** girar en la oficina o cambiar camara en el monitor.
- **Espacio:** subir o bajar el monitor.
- **W:** acercarte o volver a la posicion normal.
- **S:** esconderse o salir del escondite; tambien baja el monitor.
- **Q:** mantener la linterna encendida.
- **Shift:** mantener la respiracion mientras estas escondido.
- **Puerta izq. / Puerta der.:** bloquear los accesos laterales desde la vista frontal.

Todos los controles tienen botones tactiles en pantalla. El juego se muestra en horizontal.

## Preparar recursos

Con las carpetas originales al lado del proyecto, ejecuta:

```sh
bash scripts/setup-assets.sh
```

El script toma las vistas de `Referencias/`, el sprite de camara y la secuencia de susto de `sprites_final/`, y los sonidos usados de `audios_juego/`. No copia el conjunto completo de miles de sprites.

Para obtener el paquete distribuido en GitHub Releases:

```sh
ASSET_REPO=propietario/repositorio bash scripts/setup-assets.sh
```

El release `latest` debe adjuntar `game-assets.zip`, con `art/` y `audio/` en la raiz del ZIP. Usa `ASSET_TAG=nombre-del-tag` para elegir otro release. Para crear el archivo desde los recursos locales, ejecuta `bash scripts/package-assets.sh` y adjunta el ZIP generado a un release.

## Compilar

Requiere JDK 17 y Gradle 8.11.1:

```sh
gradle :android:assembleDebug
```

El APK se genera en `android/build/outputs/apk/debug/android-debug.apk`. El workflow `.github/workflows/android.yml` prepara los recursos desde Releases y publica el APK como artefacto de GitHub Actions.
