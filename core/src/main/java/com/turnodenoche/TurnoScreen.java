package com.turnodenoche;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class TurnoScreen extends ScreenAdapter {
    private static final float WIDTH = 1280f;
    private static final float HEIGHT = 720f;
    private static final int[] OFFICE_VIEWS = {36, 48, 41, 49};
    private static final int[] ROAM_VIEWS = {357, 562, 41, 36};
    private static final int[] CAMERA_VIEWS = {41, 36, 438, 562};
    private static final String[] CAMERA_NAMES = {"2DO PISO", "1ER PISO", "VENTILACION", "TEMPERATURA"};
    private static final String[] CONTROL_LABELS = {
        "A  IZQ", "D  DER", "PUERTA I", "PUERTA D", "ESPACIO  CCTV",
        "S  ESCONDER", "Q  LUZ", "W  ACERCAR", "SHIFT  AIRE"
    };
    private static final int JUMPSCARE_FIRST = 728;
    private static final int JUMPSCARE_LAST = 750;

    private final OrthographicCamera camera = new OrthographicCamera();
    private final Viewport viewport = new FitViewport(WIDTH, HEIGHT, camera);
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final BitmapFont font = new BitmapFont();
    private final GlyphLayout layout = new GlyphLayout();
    private final Map<Integer, Texture> sprites = new HashMap<>();
    private final Map<Integer, Hotspot> hotspots = new HashMap<>();
    private final Map<String, Sound> sounds = new HashMap<>();
    private final List<Texture> jumpscareFrames = new ArrayList<>();
    private final NightSimulation simulation = new NightSimulation();
    private final Preferences saveData;

    private final Music menuMusic;
    private final Music ambience;
    private final Music breathLoop;
    private final Music elevatorLoop;
    private final Texture[] officeViews = new Texture[OFFICE_VIEWS.length];
    private final Texture[] roamViews = new Texture[ROAM_VIEWS.length];
    private final Texture[] cameraViews = new Texture[CAMERA_VIEWS.length];
    private final Texture staticTexture;
    private final Texture titleTexture;

    private ScreenState screen = ScreenState.MENU;
    private int direction;
    private int roamDirection;
    private int cameraTab;
    private int selectedCamera;
    private float nightTime;
    private float battery = 100f;
    private float air = 100f;
    private float temperature = 35f;
    private float flicker;
    private float jumpscareTime;
    private float endScreenTime;
    private float stereoTimer;
    private float dumpTimer;
    private float elevatorTravelTimer;
    private float elevatorStepTimer;
    private long stereoSoundId = -1L;
    private int elevatorFloor = 1;
    private int elevatorTargetFloor = 1;
    private int selectedNight = 1;
    private int unlockedNight = 1;
    private boolean stereoLeft;
    private boolean customNight;
    private boolean elevatorCanEnter = true;
    private boolean monitorRaised;
    private boolean hidden;
    private boolean leftDoorClosed;
    private boolean rightDoorClosed;
    private boolean flashlightHeld;
    private boolean breathHeld;
    private boolean approached;
    private boolean gameOverMenuVisible;
    private int flashlightPointer = -1;
    private int breathPointer = -1;

    TurnoScreen() {
        font.getData().setScale(1.2f);
        saveData = Gdx.app.getPreferences("turno-de-noche");
        unlockedNight = MathUtils.clamp(saveData.getInteger("unlockedNight", 1), 1, 8);
        loadHotspots();

        for (int i = 0; i < OFFICE_VIEWS.length; i++) {
            officeViews[i] = loadSprite(OFFICE_VIEWS[i]);
            roamViews[i] = loadSprite(ROAM_VIEWS[i]);
            cameraViews[i] = loadSprite(CAMERA_VIEWS[i]);
        }
        staticTexture = loadSprite(198);
        loadSprite(216);
        titleTexture = loadSprite(36);

        menuMusic = loadMusic("audio/menuloop_0002.ogg");
        ambience = loadMusic("audio/ambience_mixdown_0001.ogg");
        breathLoop = loadMusic("audio/breath loop_0061.ogg");
        elevatorLoop = loadMusic("audio/elevator loop_0071.ogg");
        loadSound("start_night", "audio/Start 48000 1_01_0013.ogg");
        loadSound("monitor_up", "audio/tv on_mixdown_0004.ogg");
        loadSound("monitor_down", "audio/tv off_0005.ogg");
        loadSound("flashlight_on", "audio/flashlight on_0011.ogg");
        loadSound("flashlight_off", "audio/flashlight off_0012.ogg");
        loadSound("hide", "audio/hide_0014.ogg");
        loadSound("unhide", "audio/unhide_0015.ogg");
        loadSound("gameover", "audio/gameover_0042.ogg");
        loadSound("gasp", "audio/gasp for air_0064.ogg");
        loadSound("six_am", "audio/6am_0010.ogg");
        loadSound("malfunction", "audio/malfunction1_0053.ogg");
        loadSound("elevator_stop", "audio/elevator stop_0070.ogg");
        loadSound("elevator_ding", "audio/elevatording_near _2__0044.ogg");
        loadSound("elevator_door", "audio/elevator door_0073.ogg");
        loadSound("elevator_button", "audio/elevatorbutton_0040.ogg");
        loadSound("elevator_load", "audio/elevator load floors_0075.wav");
        loadSound("override", "audio/override fx_0077.wav");
        loadSound("tal_shatter", "audio/tal shatter_0030.ogg");
        loadSound("antonette", "audio/anton attack cam_0079.ogg");
        loadSound("stereo", "audio/stereotest_0038.ogg");

        Gdx.input.setInputProcessor(new Controls());
        Gdx.input.setCatchKey(Input.Keys.BACK, true);
        playMenuMusic();
    }

    @Override
    public void render(float delta) {
        float dt = Math.min(delta, 0.05f);
        flicker += dt;
        update(dt);

        Gdx.gl.glClearColor(0.008f, 0.012f, 0.016f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply();
        camera.update();

        switch (screen) {
            case MENU:
                drawMenu();
                break;
            case START:
                drawStartNight();
                break;
            case ROAM:
                drawRoam();
                break;
            case ELEVATOR:
                drawElevator();
                break;
            case OFFICE:
                drawOffice();
                break;
            case CAMERAS:
                drawCameras();
                break;
            case STEREO:
                drawStereoTest();
                break;
            case DUMP:
                drawAntonetteDump();
                break;
            case CUSTOM:
                drawCustomNight();
                break;
            case GUIDE:
                drawGuide();
                break;
            case JUMPSCARE:
                drawJumpscare();
                break;
            case GAME_OVER:
                drawGameOver();
                break;
            case SIX_AM:
                drawSixAm();
                break;
            default:
                throw new IllegalStateException("Estado no soportado: " + screen);
        }
    }

    private void update(float dt) {
        if (screen == ScreenState.MENU) {
            endScreenTime += dt;
            return;
        }
        if (screen == ScreenState.START) {
            endScreenTime += dt;
            if (endScreenTime >= 7f) {
                if (menuMusic != null) menuMusic.stop();
                screen = ScreenState.ROAM;
            }
            return;
        }
        if (screen == ScreenState.ELEVATOR) {
            updateElevator(dt);
            return;
        }
        if (screen == ScreenState.STEREO) {
            stereoTimer += dt;
            if (stereoTimer >= 1.5f) {
                stereoTimer %= 1.5f;
                stereoLeft = !stereoLeft;
                if (stereoSoundId >= 0) {
                    sounds.get("stereo").setPan(stereoSoundId, stereoLeft ? -1f : 1f, 1f);
                }
            }
            return;
        }
        if (screen == ScreenState.DUMP) {
            dumpTimer += dt;
            if (dumpTimer >= 1.5f) screen = ScreenState.CAMERAS;
            return;
        }
        if (screen == ScreenState.JUMPSCARE) {
            jumpscareTime += dt;
            if (jumpscareTime >= 1.5f) {
                disposeJumpscareFrames();
                screen = ScreenState.GAME_OVER;
                gameOverMenuVisible = false;
                endScreenTime = 0f;
            }
            return;
        }
        if (screen == ScreenState.GAME_OVER) {
            endScreenTime += dt;
            if (endScreenTime >= 2f) gameOverMenuVisible = true;
            return;
        }
        if (screen == ScreenState.SIX_AM) {
            endScreenTime += dt;
            if (endScreenTime >= 3f) returnToMenu();
            return;
        }
        if (screen != ScreenState.OFFICE && screen != ScreenState.CAMERAS) return;

        float previousCameraError = simulation.getCameraErrorTimer();
        NightSimulation.Outcome outcome = simulation.update(
            dt, monitorRaised, selectedCamera, monitorRaised ? cameraTab : -1, direction,
            leftDoorClosed, rightDoorClosed, hidden, breathHeld, flashlightHeld
        );
        if (simulation.getCameraErrorTimer() > previousCameraError) {
            playSound("antonette");
            dumpTimer = 0f;
            screen = ScreenState.DUMP;
        }
        nightTime = simulation.getElapsed();
        battery = simulation.getPower();
        air = simulation.getOxygen();
        temperature = simulation.maxTemperature();
        if (battery <= 0f) {
            setFlashlight(false);
            leftDoorClosed = false;
            rightDoorClosed = false;
        }
        if (simulation.consumeForcePlayerOut() && hidden) {
            hidden = false;
            breathHeld = false;
            if (breathLoop != null) breathLoop.stop();
        }
        NightSimulation.Side brokenDoor = simulation.consumeBrokenDoor();
        if (brokenDoor == NightSimulation.Side.LEFT) leftDoorClosed = false;
        else if (brokenDoor == NightSimulation.Side.RIGHT) rightDoorClosed = false;
        if (brokenDoor != null) playSound("tal_shatter");
        if (outcome == NightSimulation.Outcome.LOST) {
            playSound(air <= 0f ? "gasp" : "gameover");
            endNight(false);
        } else if (outcome == NightSimulation.Outcome.WON) {
            endNight(true);
        }
    }

    private void drawMenu() {
        batch.begin();
        drawCover(batch, titleTexture);
        batch.end();
        drawDarkOverlay(0.7f);
        drawCenteredText("TURNO DE NOCHE", 0, 520, 58f, Color.WHITE);
        drawCenteredText("SUPERVIVENCIA EN EL EDIFICIO", 0, 474, 22f, new Color(0.7f, 0.82f, 0.8f, 1f));
        for (int night = 1; night <= 8; night++) {
            float x = 280 + (night - 1) * 90f;
            boolean unlocked = night <= unlockedNight;
            drawUiButton(x, 405, 80, 42, unlocked ? "NOCHE " + night : "BLOQ.",
                night == selectedNight && unlocked);
        }
        drawUiButton(430, 330, 420, 58, "INICIAR TURNO", true);
        drawUiButton(430, 250, 420, 58, "NOCHE PERSONALIZADA", false);
        drawUiButton(430, 170, 420, 58, "GUIA Y CONTROLES", false);
        drawUiButton(430, 90, 420, 58, "PRUEBA DE ESTEREO", false);
        drawCenteredText("A / D: GIRAR     ESPACIO: CAMARAS     S: ESCONDERSE", 0, 36, 16f, Color.LIGHT_GRAY);
    }

    private void drawStereoTest() {
        Gdx.gl.glClearColor(0.008f, 0.012f, 0.016f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        drawDarkOverlay(0.18f);
        beginShapes();
        shapes.setColor(0.12f, 0.9f, 0.84f, 0.88f);
        shapes.circle(stereoLeft ? 140f : WIDTH - 140f, HEIGHT * 0.56f, 28f);
        shapes.setColor(0.12f, 0.9f, 0.84f, 0.2f);
        shapes.circle(stereoLeft ? 140f : WIDTH - 140f, HEIGHT * 0.56f, 52f);
        shapes.end();
        drawCenteredText("PRUEBA DE AUDIO ESTEREO", 0, 548, 34f, Color.WHITE);
        drawCenteredText(stereoLeft ? "CANAL IZQUIERDO" : "CANAL DERECHO",
            0, 474, 22f, Color.LIGHT_GRAY);
        drawUiButton(28, 28, 170, 56, "VOLVER", false);
    }

    private void drawAntonetteDump() {
        Texture attack = loadSprite(333);
        batch.begin();
        drawCover(batch, attack);
        batch.setColor(1f, 1f, 1f, 0.16f);
        batch.draw(staticTexture, 0, 0, WIDTH, HEIGHT);
        batch.setColor(Color.WHITE);
        batch.end();
        drawCenteredText("PERDIDA DE SENAL", 0, 54, 24f, Color.WHITE);
    }

    private void drawStartNight() {
        batch.begin();
        drawCover(batch, titleTexture);
        batch.end();
        drawDarkOverlay(0.88f);
        drawCenteredText("PREPARANDO TURNO", 0, 394, 38f, Color.WHITE);
        drawCenteredText("LA NOCHE EMPIEZA EN " + Math.max(0, 7 - (int) endScreenTime), 0, 334, 22f, Color.LIGHT_GRAY);
    }

    private void drawRoam() {
        batch.begin();
        drawCover(batch, roamViews[roamDirection]);
        drawAnchoredSprite(418, 34, HEIGHT - 100, 36f);
        batch.end();
        drawDarkOverlay(0.28f);
        drawTopBar("RECORRIDO  //  PRIMER PISO");
        drawCenteredText("RECORRE EL PASILLO Y LOCALIZA EL ASCENSOR", 0, 540, 22f, Color.WHITE);
        drawUiButton(440, 108, 400, 64, "ENTRAR AL ASCENSOR", true);
        drawUiButton(28, 108, 170, 64, "A  GIRAR", false);
        drawUiButton(WIDTH - 198, 108, 170, 64, "D  GIRAR", false);
        drawUiButton(28, 28, 170, 56, "VOLVER", false);
    }

    private void drawElevator() {
        batch.begin();
        drawCover(batch, roamViews[2]);
        batch.end();
        drawDarkOverlay(0.66f);
        drawTopBar("ASCENSOR  //  SELECCIONA UN PISO");
        for (int floor = 0; floor < 8; floor++) {
            float x = 410 + (floor % 4) * 116f;
            float y = 438 - (floor / 4) * 82f;
            drawUiButton(x, y, 96, 58, "PISO " + floor,
                floor == elevatorTargetFloor || (elevatorCanEnter && floor == elevatorFloor));
        }
        drawCenteredText(elevatorTravelTimer > 0f
            ? "EN MOVIMIENTO  //  PISO " + elevatorFloor
            : "PISO ACTUAL: " + elevatorFloor, 0, 222, 25f, Color.WHITE);
        if (elevatorCanEnter) {
            drawUiButton(440, 112, 400, 64,
                elevatorFloor == 1 ? "ENTRAR A LA OFICINA" : "ENTRAR EN ESTE PISO", true);
        } else {
            drawUiButton(440, 112, 400, 64, "ASCENSOR EN MOVIMIENTO", false);
        }
        drawUiButton(28, 28, 170, 56, "VOLVER", false);
    }

    private void drawOffice() {
        batch.begin();
        drawCover(batch, officeViews[direction], approached ? 1.16f : 1f);
        batch.end();

        float darkness = flashlightHeld ? 0.06f : 0.26f + MathUtils.sin(flicker * 2.1f) * 0.035f;
        drawDarkOverlay(darkness);
        if (direction == 0) drawDoors();
        if (hidden) drawHiddenOverlay();
        if (flashlightHeld) drawFlashlight();
        drawTopBar("OFICINA  //  " + directionName(direction));
        drawHud();
        drawOfficeControls();
    }

    private void drawCameras() {
        NightSimulation.Threat visibleThreat = cameraTab == 3 ? null : threatInCamera(selectedCamera);
        Texture threatTexture = visibleThreat == null ? null : loadSprite(visibleThreat.spriteId);
        batch.begin();
        drawCover(batch, cameraViews[cameraTab]);
        if (threatTexture != null) drawCover(batch, threatTexture, 0.72f);
        if (((int) (flicker * 5f) & 1) == 0) {
            batch.setColor(1f, 1f, 1f, 0.08f);
            batch.draw(staticTexture, 0, 0, WIDTH, HEIGHT);
            batch.setColor(Color.WHITE);
        }
        batch.end();
        drawDarkOverlay(0.43f);
        drawCameraFrame();
        drawCameraNoise();
        drawCameraStatus();
        drawHud();
        drawCameraControls();
    }

    private void drawCameraFrame() {
        beginShapes();
        shapes.setColor(0.02f, 0.07f, 0.075f, 0.88f);
        shapes.rect(0, HEIGHT - 78, WIDTH, 78);
        shapes.setColor(0.18f, 0.78f, 0.72f, 0.72f);
        shapes.rect(18, 96, WIDTH - 36, 3);
        shapes.rect(18, HEIGHT - 92, WIDTH - 36, 3);
        shapes.rect(18, 96, 3, HEIGHT - 188);
        shapes.rect(WIDTH - 21, 96, 3, HEIGHT - 188);
        shapes.end();

        beginText();
        font.setColor(Color.WHITE);
        for (int i = 0; i < CAMERA_NAMES.length; i++) {
            font.draw(batch, CAMERA_NAMES[i], 48 + i * 220f, HEIGHT - 46);
        }
        batch.end();
    }

    private void drawCameraNoise() {
        beginShapes();
        float error = simulation.getCameraErrorTimer();
        shapes.setColor(0.75f, 0.95f, 0.9f, error > 0f ? 0.2f : 0.08f);
        for (int y = 110; y < HEIGHT - 100; y += 7) {
            if ((y + (int) flicker) % 3 == 0) shapes.rect(24, y, WIDTH - 48, 1);
        }
        shapes.setColor(0.02f, 0.05f, 0.06f, error > 0f ? 0.62f : 0.32f);
        shapes.rect(30, 112, 222, 128);
        shapes.end();
        if (error > 0f) {
            beginText();
            font.setColor(Color.RED);
            font.draw(batch, "INTERFERENCIA", 48, 150);
            batch.end();
        }
    }

    private void drawCameraStatus() {
        beginText();
        font.setColor(new Color(0.74f, 0.9f, 0.85f, 1f));
        font.draw(batch, cameraTab == 3 ? "CONTROL DE TEMPERATURA"
            : "CAM " + String.format("%02d", selectedCamera + 1), 48, 280);
        font.draw(batch, cameraTab == 3 ? "REFRIGERACION ACTIVA"
            : "SENAL INESTABLE  //  " + cameraFloorName(selectedCamera), 48, 250);
        if (cameraTab == 3) {
            for (int floor = 0; floor < 4; floor++) {
                font.draw(batch, "PISO " + (floor + 1) + "  " + (int) simulation.getFloorTemperature(floor) + " C", 48, 216 - floor * 28f);
            }
        } else {
            for (NightSimulation.Threat threat : simulation.threats) {
                if (threat.stage > 0 && threat.room == selectedCamera) {
                    font.draw(batch, threat.name + "  //  MOVIMIENTO", 48, 216);
                }
            }
        }
        font.setColor(Color.WHITE);
        batch.end();
    }

    private void drawCustomNight() {
        batch.begin();
        drawCover(batch, titleTexture);
        batch.end();
        drawDarkOverlay(0.82f);
        drawTopBar("CONFIGURACION  //  NOCHE PERSONALIZADA");
        drawCenteredText("AJUSTA LA INTELIGENCIA (0-20)", 0, 606, 23f, Color.WHITE);
        for (int i = 0; i < simulation.threats.length; i++) {
            float y = 548 - i * 38f;
            drawUiButton(260, y - 16, 500, 34, simulation.threats[i].name, false);
            drawUiButton(790, y - 16, 58, 34, "-", false);
            drawUiButton(924, y - 16, 58, 34, "+", false);
            drawCenteredText(Integer.toString(simulation.threats[i].aggression), 226, y + 8, 18f, Color.WHITE);
        }
        drawUiButton(28, 26, 180, 58, "VOLVER", false);
        drawUiButton(820, 26, 200, 58, "RESTABLECER", false);
        drawUiButton(1044, 26, 208, 58, "INICIAR", true);
    }

    private void drawGuide() {
        batch.begin();
        drawCover(batch, titleTexture);
        batch.end();
        drawDarkOverlay(0.86f);
        drawTopBar("GUIA DE SUPERVIVENCIA");
        String[] lines = {
            "A / D  - Girar en la oficina o cambiar la camara.",
            "ESPACIO  - Subir o bajar el monitor.",
            "W  - Acercarte; en el recorrido, entrar a la oficina.",
            "S  - Esconderte o bajar el monitor.",
            "Q  - Mantener la linterna; consume bateria.",
            "SHIFT  - Aguantar la respiracion mientras estas oculto.",
            "PUERTAS  - Bloquean accesos laterales y consumen energia.",
            "CAMARAS  - Vigila los pisos, ventilacion y temperatura.",
            "Sobrevive hasta las 6 AM. La noche dura seis minutos."
        };
        beginText();
        font.setColor(Color.WHITE);
        for (int i = 0; i < lines.length; i++) font.draw(batch, lines[i], 210, 560 - i * 48f);
        batch.end();
        drawUiButton(28, 26, 200, 58, "VOLVER", false);
    }

    private void drawJumpscare() {
        Texture frame = jumpscareFrames.isEmpty()
            ? sprites.get(216)
            : jumpscareFrames.get(Math.min(jumpscareFrames.size() - 1, (int) (jumpscareTime * 16f)));
        batch.begin();
        drawCover(batch, frame);
        batch.end();
        if (((int) (jumpscareTime * 18f) & 1) == 0) drawDarkOverlay(0.12f);
    }

    private void drawGameOver() {
        batch.begin();
        drawCover(batch, sprites.get(216));
        batch.end();
        drawDarkOverlay(0.8f);
        drawCenteredText("FIN DE LA NOCHE", 0, 430, 54f, Color.WHITE);
        drawCenteredText("EL EDIFICIO NO ESTABA VACIO", 0, 384, 20f, Color.LIGHT_GRAY);
        if (gameOverMenuVisible) {
            drawUiButton(430, 258, 420, 58, "CONTINUAR", true);
            drawUiButton(430, 180, 420, 58, "MENU PRINCIPAL", false);
            drawUiButton(430, 102, 420, 58, "GUIA", false);
        }
    }

    private void drawSixAm() {
        batch.begin();
        drawCover(batch, titleTexture);
        batch.end();
        drawDarkOverlay(0.65f);
        drawCenteredText("6:00 AM", 0, 448, 72f, new Color(0.95f, 0.85f, 0.58f, 1f));
        drawCenteredText("SOBREVIVISTE AL TURNO", 0, 390, 24f, Color.WHITE);
        drawCenteredText("TOCA PARA VOLVER AL MENU", 0, 180, 20f, Color.LIGHT_GRAY);
    }

    private void drawOfficeControls() {
        String[] labels = CONTROL_LABELS;
        for (int i = 0; i < labels.length; i++) {
            boolean active = (i == 2 && leftDoorClosed) || (i == 3 && rightDoorClosed)
                || (i == 4 && monitorRaised) || (i == 5 && hidden)
                || (i == 6 && flashlightHeld) || (i == 7 && approached)
                || (i == 8 && breathHeld);
            drawControlButton(i, labels[i], active);
        }
    }

    private void drawCameraControls() {
        for (int i = 0; i < CAMERA_NAMES.length; i++) {
            drawUiButton(26 + i * 222f, 25, 204, 52, CAMERA_NAMES[i], i == cameraTab);
        }
        drawUiButton(WIDTH - 206, 92, 180, 54, "S  BAJAR", false);
        if (cameraTab == 2) {
            String label = simulation.getOverrideCooldown() > 0f
                ? "VENTILACION  " + (int) simulation.getVentPressure() + "%"
                : "REINICIAR VENTILACION";
            drawUiButton(300, 92, 330, 54, label, simulation.getOverrideCooldown() <= 0f);
        }
        if (cameraTab != 3) drawCameraMap();
        else {
            for (int floor = 0; floor < 4; floor++) {
                float y = 330 - floor * 56f;
                drawUiButton(38, y, 270, 42,
                    "ENFRIAR PISO " + (floor + 1) + "  " + (int) simulation.getFloorTemperature(floor) + " C",
                    simulation.getFloorTemperature(floor) >= 85f);
            }
        }
    }

    private void drawCameraMap() {
        for (int cameraId = 0; cameraId < NightSimulation.CAMERA_COUNT; cameraId++) {
            int column = cameraId % 5;
            int row = cameraId / 5;
            float x = 28 + column * 48f;
            float y = 214 - row * 34f;
            boolean occupied = false;
            for (NightSimulation.Threat threat : simulation.threats) {
                occupied |= threat.stage > 0 && threat.room == cameraId;
            }
            drawUiButton(x, y, 42, 28, String.format("%02d", cameraId + 1),
                selectedCamera == cameraId || occupied);
        }
    }

    private void drawControlButton(int index, String label, boolean active) {
        float width = 136f;
        float gap = 4f;
        float x = 12 + index * (width + gap);
        beginShapes();
        shapes.setColor(active ? 0.27f : 0.018f, active ? 0.24f : 0.045f, active ? 0.13f : 0.055f, 0.92f);
        shapes.rect(x, 18, width, 58);
        shapes.setColor(active ? 0.9f : 0.42f, active ? 0.72f : 0.52f, active ? 0.32f : 0.5f, 0.9f);
        shapes.rect(x, 18, width, 2);
        shapes.end();
        beginText();
        font.setColor(Color.WHITE);
        layout.setText(font, label);
        font.draw(batch, label, x + (width - layout.width) / 2f, 53);
        batch.end();
    }

    private void drawDoors() {
        beginShapes();
        if (leftDoorClosed) drawDoorOverlay(0f);
        if (rightDoorClosed) drawDoorOverlay(WIDTH - 156f);
        shapes.end();
    }

    private void drawDoorOverlay(float x) {
        shapes.setColor(0.025f, 0.035f, 0.04f, 0.92f);
        shapes.rect(x, 96, 156, 530);
        shapes.setColor(0.45f, 0.35f, 0.2f, 0.8f);
        shapes.rect(x + 150, 96, 6, 530);
        shapes.setColor(0.85f, 0.75f, 0.45f, 0.72f);
        shapes.circle(x + 126, 360, 7);
    }

    private void drawFlashlight() {
        beginShapes();
        shapes.setColor(0.92f, 0.84f, 0.56f, 0.12f);
        shapes.triangle(640, 132, 360, 620, 920, 620);
        shapes.setColor(0.95f, 0.89f, 0.66f, 0.08f);
        shapes.ellipse(445, 174, 390, 320);
        shapes.end();
    }

    private void drawHiddenOverlay() {
        drawDarkOverlay(0.75f);
        drawCenteredText("ESCONDIDO", 0, 420, 42f, Color.WHITE);
        drawCenteredText(breathHeld ? "NO RESPIRES" : "ESCUCHA ANTES DE SALIR", 0, 372, 20f, Color.LIGHT_GRAY);
    }

    private void drawHud() {
        beginShapes();
        shapes.setColor(0f, 0f, 0f, 0.62f);
        shapes.rect(0, HEIGHT - 64, WIDTH, 64);
        shapes.rect(0, 84, WIDTH, 6);
        shapes.end();

        int elapsed = (int) nightTime;
        int hour = 12 + elapsed / 60;
        if (hour > 12) hour -= 12;
        String clock = String.format("%d:%02d AM", hour, elapsed % 60);
        beginText();
        font.setColor(Color.WHITE);
        font.draw(batch, "NOCHE 1", 24, HEIGHT - 24);
        font.draw(batch, clock, WIDTH - 152, HEIGHT - 24);
        batch.end();

        beginShapes();
        drawMeter(24, 102, 180, 12, battery, new Color(0.86f, 0.67f, 0.22f, 1f));
        drawMeter(236, 102, 180, 12, air, new Color(0.2f, 0.73f, 0.7f, 1f));
        drawMeter(448, 102, 180, 12, 100f - temperature, new Color(0.37f, 0.65f, 0.86f, 1f));
        shapes.end();
        beginText();
        font.draw(batch, "BATERIA", 24, 132);
        font.draw(batch, "AIRE", 236, 132);
        font.draw(batch, "TEMPERATURA", 448, 132);
        batch.end();
    }

    private void drawMeter(float x, float y, float width, float height, float value, Color color) {
        shapes.setColor(0.02f, 0.025f, 0.03f, 0.92f);
        shapes.rect(x, y, width, height);
        shapes.setColor(color);
        shapes.rect(x, y, width * MathUtils.clamp(value, 0f, 100f) / 100f, height);
    }

    private void drawTopBar(String title) {
        beginShapes();
        shapes.setColor(0f, 0f, 0f, 0.6f);
        shapes.rect(0, HEIGHT - 60, WIDTH, 60);
        shapes.end();
        beginText();
        font.setColor(Color.WHITE);
        font.draw(batch, title, 28, HEIGHT - 24);
        batch.end();
    }

    private void drawCover(SpriteBatch spriteBatch, Texture texture) {
        drawCover(spriteBatch, texture, 1f);
    }

    private void drawCover(SpriteBatch spriteBatch, Texture texture, float zoom) {
        if (texture == null) return;
        spriteBatch.setColor(Color.WHITE);
        float scale = Math.max(WIDTH / texture.getWidth(), HEIGHT / texture.getHeight()) * zoom;
        float width = texture.getWidth() * scale;
        float height = texture.getHeight() * scale;
        spriteBatch.draw(texture, (WIDTH - width) / 2f, (HEIGHT - height) / 2f, width, height);
    }

    private void drawAnchoredSprite(int spriteId, float anchorX, float anchorY, float targetHeight) {
        Texture texture = sprites.get(spriteId);
        if (texture == null) return;
        Hotspot hotspot = hotspots.getOrDefault(spriteId, Hotspot.ZERO);
        float scale = targetHeight / texture.getHeight();
        float x = anchorX - hotspot.x * scale;
        float y = anchorY + hotspot.y * scale;
        batch.setColor(Color.WHITE);
        batch.draw(texture, x, y, texture.getWidth() * scale, targetHeight);
    }

    private void drawUiButton(float x, float y, float width, float height, String label, boolean active) {
        beginShapes();
        shapes.setColor(active ? 0.2f : 0.015f, active ? 0.23f : 0.035f, active ? 0.18f : 0.045f, 0.92f);
        shapes.rect(x, y, width, height);
        shapes.setColor(active ? 0.65f : 0.32f, active ? 0.78f : 0.42f, active ? 0.63f : 0.42f, 0.85f);
        shapes.rect(x, y, width, 2f);
        shapes.end();
        beginText();
        font.setColor(Color.WHITE);
        layout.setText(font, label);
        font.draw(batch, label, x + (width - layout.width) / 2f, y + (height + layout.height) / 2f);
        batch.end();
    }

    private void drawCenteredText(String text, float xOffset, float y, float size, Color color) {
        beginText();
        float previousScale = font.getData().scaleX;
        font.getData().setScale(size / 16f);
        font.setColor(color);
        layout.setText(font, text);
        font.draw(batch, text, (WIDTH - layout.width) / 2f + xOffset, y);
        font.getData().setScale(previousScale);
        font.setColor(Color.WHITE);
        batch.end();
    }

    private void beginText() {
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
    }

    private void beginShapes() {
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
    }

    private void drawDarkOverlay(float alpha) {
        beginShapes();
        shapes.setColor(0f, 0f, 0f, MathUtils.clamp(alpha, 0f, 0.95f));
        shapes.rect(0, 0, WIDTH, HEIGHT);
        shapes.end();
    }

    private void playMenuMusic() {
        if (menuMusic != null && !menuMusic.isPlaying()) {
            menuMusic.setLooping(true);
            menuMusic.setVolume(0.35f);
            menuMusic.play();
        }
    }

    private void startNight() {
        if (!customNight) {
            int increase = selectedNight - 1;
            for (NightSimulation.Threat threat : simulation.threats) {
                threat.aggression = Math.min(20, threat.baseAggression + increase);
            }
        }
        simulation.reset();
        nightTime = 0f;
        battery = 100f;
        air = 100f;
        temperature = 35f;
        direction = 0;
        selectCameraTab(0);
        monitorRaised = false;
        hidden = false;
        leftDoorClosed = false;
        rightDoorClosed = false;
        flashlightHeld = false;
        breathHeld = false;
        approached = false;
        flashlightPointer = -1;
        breathPointer = -1;
        if (menuMusic != null) menuMusic.stop();
        if (elevatorLoop != null) elevatorLoop.stop();
        if (ambience != null) {
            ambience.setLooping(true);
            ambience.setVolume(0.32f);
            ambience.play();
        }
        screen = ScreenState.OFFICE;
    }

    private void toggleMonitor() {
        if (screen == ScreenState.CAMERAS) {
            lowerMonitor();
            return;
        }
        if (screen != ScreenState.OFFICE || hidden || direction != 0) return;
        setFlashlight(false);
        monitorRaised = true;
        approached = false;
        selectCameraTab(0);
        screen = ScreenState.CAMERAS;
        playSound("monitor_up");
    }

    private void lowerMonitor() {
        if (screen != ScreenState.CAMERAS) return;
        monitorRaised = false;
        screen = ScreenState.OFFICE;
        playSound("monitor_down");
    }

    private void turn(int amount) {
        if (screen == ScreenState.CAMERAS) {
            selectCameraTab((cameraTab + amount + CAMERA_NAMES.length) % CAMERA_NAMES.length);
        } else if (screen == ScreenState.OFFICE && !hidden && !monitorRaised) {
            direction = (direction + amount + officeViews.length) % officeViews.length;
            approached = false;
        } else if (screen == ScreenState.ROAM) {
            roamDirection = (roamDirection + amount + roamViews.length) % roamViews.length;
        }
    }

    private void toggleHide() {
        if (screen == ScreenState.CAMERAS) {
            lowerMonitor();
            return;
        }
        if (screen != ScreenState.OFFICE || monitorRaised) return;
        setFlashlight(false);
        hidden = !hidden;
        approached = false;
        breathHeld = false;
        playSound(hidden ? "hide" : "unhide");
        if (hidden && breathLoop != null) {
            breathLoop.setLooping(true);
            breathLoop.setVolume(0.28f);
            breathLoop.play();
        } else if (breathLoop != null) {
            breathLoop.stop();
        }
    }

    private void toggleDoor(boolean left) {
        if (screen != ScreenState.OFFICE || direction != 0 || hidden || monitorRaised) return;
        if (left) leftDoorClosed = !leftDoorClosed;
        else rightDoorClosed = !rightDoorClosed;
    }

    private void setFlashlight(boolean active) {
        boolean next = active && battery > 0f && screen == ScreenState.OFFICE && !monitorRaised && !hidden;
        if (next && !flashlightHeld) playSound("flashlight_on");
        if (!next && flashlightHeld) playSound("flashlight_off");
        flashlightHeld = next;
    }

    private void setBreath(boolean active) {
        breathHeld = active && hidden;
    }

    private void endNight(boolean won) {
        monitorRaised = false;
        flashlightHeld = false;
        breathHeld = false;
        if (ambience != null) ambience.stop();
        if (breathLoop != null) breathLoop.stop();
        if (elevatorLoop != null) elevatorLoop.stop();
        if (won) {
            if (!customNight && selectedNight >= unlockedNight && unlockedNight < 8) {
                unlockedNight++;
                saveData.putInteger("unlockedNight", unlockedNight);
                saveData.flush();
                selectedNight = unlockedNight;
            }
            screen = ScreenState.SIX_AM;
            endScreenTime = 0f;
            playSound("six_am");
        } else {
            screen = ScreenState.JUMPSCARE;
            jumpscareTime = 0f;
            loadJumpscareFrames();
            playSound("gameover");
        }
    }

    private void beginStartSequence() {
        endScreenTime = 0f;
        screen = ScreenState.START;
        customNight = false;
        for (NightSimulation.Threat threat : simulation.threats) {
            threat.aggression = Math.min(20, threat.baseAggression + selectedNight - 1);
        }
        if (menuMusic != null) menuMusic.stop();
        playSound("start_night");
    }

    private void enterElevatorFromRoam() {
        screen = ScreenState.ELEVATOR;
        elevatorFloor = 1;
        elevatorTargetFloor = 1;
        elevatorTravelTimer = 0f;
        elevatorStepTimer = 0f;
        elevatorCanEnter = true;
        if (elevatorLoop != null) {
            elevatorLoop.setLooping(true);
            elevatorLoop.setVolume(0.22f);
            elevatorLoop.play();
        }
    }

    private void selectElevatorFloor(int floor) {
        if (screen != ScreenState.ELEVATOR || !elevatorCanEnter || floor == elevatorFloor) return;
        elevatorTargetFloor = floor;
        elevatorTravelTimer = Math.abs(elevatorTargetFloor - elevatorFloor) * 2.5f;
        elevatorStepTimer = 0f;
        elevatorCanEnter = false;
        playSound("elevator_button");
    }

    private void updateElevator(float delta) {
        if (elevatorTravelTimer <= 0f) return;
        elevatorTravelTimer = Math.max(0f, elevatorTravelTimer - delta);
        elevatorStepTimer += delta;
        if (elevatorStepTimer >= 2.5f) {
            elevatorStepTimer -= 2.5f;
            elevatorFloor += Integer.compare(elevatorTargetFloor, elevatorFloor);
            playSound("elevator_load");
        }
        if (elevatorTravelTimer == 0f) {
            elevatorFloor = elevatorTargetFloor;
            elevatorCanEnter = true;
            if (elevatorLoop != null) elevatorLoop.stop();
            playSound("elevator_stop");
            playSound("elevator_ding");
        }
    }

    private void enterOfficeFromElevator() {
        if (!elevatorCanEnter) return;
        playSound("elevator_door");
        startNight();
    }

    private void loadJumpscareFrames() {
        disposeJumpscareFrames();
        for (int id = JUMPSCARE_FIRST; id <= JUMPSCARE_LAST; id++) {
            jumpscareFrames.add(createSprite(id));
        }
    }

    private void disposeJumpscareFrames() {
        for (Texture texture : jumpscareFrames) texture.dispose();
        jumpscareFrames.clear();
    }

    private void loadHotspots() {
        FileHandle file = Gdx.files.internal("data/hotspots.json");
        if (!file.exists()) {
            throw new IllegalStateException("Falta data/hotspots.json. Ejecuta scripts/setup-assets.sh");
        }
        JsonValue root = new JsonReader().parse(file);
        for (JsonValue entry = root.child; entry != null; entry = entry.next) {
            int id = Integer.parseInt(entry.name);
            if (entry.isArray() && entry.size >= 2) {
                hotspots.put(id, new Hotspot(entry.get(0).asInt(), entry.get(1).asInt()));
            }
        }
    }

    private Texture loadSprite(int id) {
        Texture existing = sprites.get(id);
        if (existing != null) return existing;
        Texture texture = createSprite(id);
        sprites.put(id, texture);
        return texture;
    }

    private Texture createSprite(int id) {
        String path = String.format("art/sprites/sprite_%05d.png", id);
        FileHandle file = Gdx.files.internal(path);
        if (!file.exists()) {
            throw new IllegalStateException("Falta el recurso requerido: " + path + ". Ejecuta scripts/setup-assets.sh");
        }
        Texture texture = new Texture(file);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return texture;
    }

    private Music loadMusic(String path) {
        FileHandle file = Gdx.files.internal(path);
        if (!file.exists()) {
            throw new IllegalStateException("Falta el recurso requerido: " + path + ". Ejecuta scripts/setup-assets.sh");
        }
        return Gdx.audio.newMusic(file);
    }

    private void loadSound(String name, String path) {
        FileHandle file = Gdx.files.internal(path);
        if (!file.exists()) {
            throw new IllegalStateException("Falta el recurso requerido: " + path + ". Ejecuta scripts/setup-assets.sh");
        }
        sounds.put(name, Gdx.audio.newSound(file));
    }

    private void playSound(String name) {
        Sound sound = sounds.get(name);
        if (sound == null) {
            throw new IllegalStateException("Sonido no cargado: " + name);
        }
        sound.play(0.75f);
    }

    private void adjustThreat(int index, int amount) {
        NightSimulation.Threat threat = simulation.threats[index];
        threat.aggression = MathUtils.clamp(threat.aggression + amount, 0, 20);
    }

    private NightSimulation.Threat threatInCamera(int cameraId) {
        for (NightSimulation.Threat threat : simulation.threats) {
            if (threat.stage > 0 && threat.room == cameraId) return threat;
        }
        return null;
    }

    private void selectCameraTab(int tab) {
        cameraTab = MathUtils.clamp(tab, 0, CAMERA_NAMES.length - 1);
        if (cameraTab == 0) selectedCamera = 0;
        else if (cameraTab == 1) selectedCamera = 9;
        else if (cameraTab == 2) selectedCamera = 19;
    }

    private static int cameraTabFor(int cameraId) {
        if (cameraId < 9) return 0;
        if (cameraId < 19) return 1;
        return 2;
    }

    private static String cameraFloorName(int cameraId) {
        if (cameraId < 9) return "SEGUNDO PISO";
        if (cameraId < 19) return "PRIMER PISO";
        return "VENTILACION";
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void dispose() {
        stopStereoTest();
        batch.dispose();
        shapes.dispose();
        font.dispose();
        for (Texture texture : sprites.values()) texture.dispose();
        disposeJumpscareFrames();
        if (menuMusic != null) menuMusic.dispose();
        if (ambience != null) ambience.dispose();
        if (breathLoop != null) breathLoop.dispose();
        if (elevatorLoop != null) elevatorLoop.dispose();
        for (Sound sound : sounds.values()) sound.dispose();
    }

    private final class Controls extends InputAdapter {
        @Override
        public boolean keyDown(int keycode) {
            if (keycode == Input.Keys.A || keycode == Input.Keys.LEFT) {
                if (screen == ScreenState.MENU) return true;
                turn(-1);
                return true;
            }
            if (keycode == Input.Keys.D || keycode == Input.Keys.RIGHT) {
                turn(1);
                return true;
            }
            if (keycode == Input.Keys.SPACE) {
                if (screen == ScreenState.MENU) beginStartSequence();
                else if (screen == ScreenState.ROAM) enterElevatorFromRoam();
                else if (screen == ScreenState.ELEVATOR && elevatorCanEnter) enterOfficeFromElevator();
                else if (screen == ScreenState.GAME_OVER) gameOverMenuVisible = true;
                else toggleMonitor();
                return true;
            }
            if (keycode == Input.Keys.W) {
                if (screen == ScreenState.ROAM) enterElevatorFromRoam();
                else if (screen == ScreenState.ELEVATOR && elevatorCanEnter) enterOfficeFromElevator();
                else if (screen == ScreenState.OFFICE && direction == 0 && !hidden) approached = !approached;
                return true;
            }
            if (keycode == Input.Keys.S) {
                toggleHide();
                return true;
            }
            if (keycode == Input.Keys.Q) {
                setFlashlight(true);
                return true;
            }
            if (keycode == Input.Keys.SHIFT_LEFT || keycode == Input.Keys.SHIFT_RIGHT) {
                setBreath(true);
                return true;
            }
            if (keycode == Input.Keys.ENTER) {
                if (screen == ScreenState.MENU) beginStartSequence();
                else if (screen == ScreenState.ROAM) enterElevatorFromRoam();
                else if (screen == ScreenState.ELEVATOR && elevatorCanEnter) enterOfficeFromElevator();
                else if (screen == ScreenState.GAME_OVER) startNight();
                else if (screen == ScreenState.SIX_AM) returnToMenu();
                return true;
            }
            if (keycode == Input.Keys.ESCAPE || keycode == Input.Keys.BACK) {
                if (screen == ScreenState.CAMERAS) lowerMonitor();
                else if (screen == ScreenState.DUMP) screen = ScreenState.CAMERAS;
                else if (screen == ScreenState.STEREO) returnToMenu();
                else if (screen == ScreenState.ELEVATOR) {
                    if (elevatorLoop != null) elevatorLoop.stop();
                    screen = ScreenState.ROAM;
                }
                else returnToMenu();
                return true;
            }
            return false;
        }

        @Override
        public boolean keyUp(int keycode) {
            if (keycode == Input.Keys.Q) {
                setFlashlight(false);
                return true;
            }
            if (keycode == Input.Keys.SHIFT_LEFT || keycode == Input.Keys.SHIFT_RIGHT) {
                setBreath(false);
                return true;
            }
            return false;
        }

        @Override
        public boolean touchDown(int screenX, int screenY, int pointer, int button) {
            Vector2 world = viewport.unproject(new Vector2(screenX, screenY));
            float x = world.x;
            float y = world.y;

            if (screen == ScreenState.MENU) {
                if (y >= 405 && y <= 447) {
                    for (int night = 1; night <= unlockedNight; night++) {
                        float buttonX = 280 + (night - 1) * 90f;
                        if (inside(x, y, buttonX, 405, 80, 42)) {
                            selectedNight = night;
                            break;
                        }
                    }
                } else if (inside(x, y, 430, 330, 420, 58)) beginStartSequence();
                else if (inside(x, y, 430, 250, 420, 58)) {
                    customNight = true;
                    for (NightSimulation.Threat threat : simulation.threats) {
                        threat.aggression = threat.baseAggression;
                    }
                    screen = ScreenState.CUSTOM;
                }
                else if (inside(x, y, 430, 170, 420, 58)) screen = ScreenState.GUIDE;
                else if (inside(x, y, 430, 90, 420, 58)) beginStereoTest();
                else if (x < 160 && y < 100) beginStartSequence();
                return true;
            }
            if (screen == ScreenState.STEREO) {
                if (inside(x, y, 28, 28, 170, 56)) returnToMenu();
                return true;
            }
            if (screen == ScreenState.DUMP) return true;
            if (screen == ScreenState.ROAM) {
                if (inside(x, y, 440, 108, 400, 64)) enterElevatorFromRoam();
                else if (inside(x, y, 28, 108, 170, 64)) turn(-1);
                else if (inside(x, y, WIDTH - 198, 108, 170, 64)) turn(1);
                else if (inside(x, y, 28, 28, 170, 56)) screen = ScreenState.MENU;
                return true;
            }
            if (screen == ScreenState.ELEVATOR) {
                if (inside(x, y, 28, 28, 170, 56)) {
                    if (elevatorLoop != null) elevatorLoop.stop();
                    screen = ScreenState.ROAM;
                } else if (elevatorCanEnter && inside(x, y, 440, 112, 400, 64)) {
                    enterOfficeFromElevator();
                } else if (elevatorCanEnter) {
                    for (int floor = 0; floor < 8; floor++) {
                        float buttonX = 410 + (floor % 4) * 116f;
                        float buttonY = 438 - (floor / 4) * 82f;
                        if (inside(x, y, buttonX, buttonY, 96, 58)) {
                            selectElevatorFloor(floor);
                            break;
                        }
                    }
                }
                return true;
            }
            if (screen == ScreenState.CUSTOM) {
                if (inside(x, y, 28, 26, 180, 58)) screen = ScreenState.MENU;
                else if (inside(x, y, 820, 26, 200, 58)) {
                    for (NightSimulation.Threat threat : simulation.threats) {
                        threat.aggression = threat.baseAggression;
                    }
                } else if (inside(x, y, 1044, 26, 208, 58)) startNight();
                else if (y >= 126 && y <= 564) {
                    int index = MathUtils.clamp(Math.round((548 - y) / 38f), 0, simulation.threats.length - 1);
                    if (inside(x, y, 790, 126, 58, 438)) adjustThreat(index, -1);
                    else if (inside(x, y, 924, 126, 58, 438)) adjustThreat(index, 1);
                }
                return true;
            }
            if (screen == ScreenState.GUIDE) {
                if (inside(x, y, 28, 26, 200, 58) || y < 90) screen = ScreenState.MENU;
                return true;
            }
            if (screen == ScreenState.GAME_OVER && !gameOverMenuVisible) {
                gameOverMenuVisible = true;
                endScreenTime = 2f;
                return true;
            }
            if (screen == ScreenState.GAME_OVER) {
                if (inside(x, y, 430, 258, 420, 58)) startNight();
                else if (inside(x, y, 430, 180, 420, 58)) returnToMenu();
                else if (inside(x, y, 430, 102, 420, 58)) screen = ScreenState.GUIDE;
                return true;
            }
            if (screen == ScreenState.SIX_AM) {
                returnToMenu();
                return true;
            }
            if (screen == ScreenState.JUMPSCARE) return true;

            if (screen == ScreenState.CAMERAS && y >= 25 && y <= 77) {
                if (x >= WIDTH - 206 && x <= WIDTH - 26) lowerMonitor();
                else if (x < 914) selectCameraTab(MathUtils.clamp((int) ((x - 26) / 222f), 0, CAMERA_NAMES.length - 1));
                return true;
            }
            if (screen == ScreenState.CAMERAS && inside(x, y, WIDTH - 206, 92, 180, 54)) {
                lowerMonitor();
                return true;
            }
            if (screen == ScreenState.CAMERAS && cameraTab == 2
                && inside(x, y, 300, 92, 330, 54)) {
                if (simulation.activateVentOverride()) playSound("override");
                return true;
            }
            if (screen == ScreenState.CAMERAS && cameraTab == 3) {
                for (int floor = 0; floor < 4; floor++) {
                    float floorY = 330 - floor * 56f;
                    if (inside(x, y, 38, floorY, 270, 42)) {
                        simulation.coolFloor(floor);
                        playSound("malfunction");
                        return true;
                    }
                }
            }
            if (screen == ScreenState.CAMERAS && cameraTab != 3) {
                for (int cameraId = 0; cameraId < NightSimulation.CAMERA_COUNT; cameraId++) {
                    int column = cameraId % 5;
                    int row = cameraId / 5;
                    float cameraX = 28 + column * 48f;
                    float cameraY = 214 - row * 34f;
                    if (inside(x, y, cameraX, cameraY, 42, 28)) {
                        selectedCamera = cameraId;
                        selectCameraTab(cameraTabFor(cameraId));
                        selectedCamera = cameraId;
                        return true;
                    }
                }
            }

            if (screen == ScreenState.OFFICE || screen == ScreenState.CAMERAS) {
                int index = controlAt(x, y);
                switch (index) {
                    case 0: turn(-1); break;
                    case 1: turn(1); break;
                    case 2: toggleDoor(true); break;
                    case 3: toggleDoor(false); break;
                    case 4: toggleMonitor(); break;
                    case 5: toggleHide(); break;
                    case 6:
                        setFlashlight(true);
                        flashlightPointer = pointer;
                        break;
                    case 7:
                        if (screen == ScreenState.OFFICE && direction == 0 && !hidden) approached = !approached;
                        break;
                    case 8:
                        setBreath(true);
                        breathPointer = pointer;
                        break;
                    default: break;
                }
            }
            return true;
        }

        @Override
        public boolean touchUp(int screenX, int screenY, int pointer, int button) {
            if (pointer == flashlightPointer) {
                setFlashlight(false);
                flashlightPointer = -1;
            }
            if (pointer == breathPointer) {
                setBreath(false);
                breathPointer = -1;
            }
            return true;
        }
    }

    private static int controlAt(float x, float y) {
        if (y < 18 || y > 76) return -1;
        float index = (x - 12) / 140f;
        int result = (int) index;
        return result >= 0 && result < CONTROL_LABELS.length ? result : -1;
    }

    private static boolean inside(float x, float y, float left, float bottom, float width, float height) {
        return x >= left && x <= left + width && y >= bottom && y <= bottom + height;
    }

    private static String directionName(int direction) {
        switch (direction) {
            case 0: return "FRENTE";
            case 1: return "DERECHA";
            case 2: return "FONDO";
            default: return "IZQUIERDA";
        }
    }

    private void returnToMenu() {
        stopStereoTest();
        if (ambience != null) ambience.stop();
        if (breathLoop != null) breathLoop.stop();
        screen = ScreenState.MENU;
        monitorRaised = false;
        hidden = false;
        flashlightHeld = false;
        breathHeld = false;
        playMenuMusic();
    }

    private void beginStereoTest() {
        if (menuMusic != null) menuMusic.stop();
        stereoTimer = 0f;
        stereoLeft = true;
        stereoSoundId = sounds.get("stereo").loop(1f, 1f, -1f);
        screen = ScreenState.STEREO;
    }

    private void stopStereoTest() {
        if (stereoSoundId >= 0) {
            sounds.get("stereo").stop(stereoSoundId);
            stereoSoundId = -1L;
        }
    }

    private enum ScreenState {
        MENU, START, ROAM, ELEVATOR, OFFICE, CAMERAS, STEREO, DUMP,
        CUSTOM, GUIDE, JUMPSCARE, GAME_OVER, SIX_AM
    }

    private static final class Hotspot {
        private static final Hotspot ZERO = new Hotspot(0, 0);
        private final int x;
        private final int y;

        private Hotspot(int x, int y) {
            this.x = x;
            this.y = y;
        }
    }

}
