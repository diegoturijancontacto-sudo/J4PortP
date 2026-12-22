package com.turnodenoche;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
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
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import java.util.Arrays;
import java.util.Comparator;

final class NightScreen extends ScreenAdapter {
    private static final float WIDTH = 1280f;
    private static final float HEIGHT = 720f;
    private static final float NIGHT_SECONDS = 360f;
    private static final String[] CAMERA_NAMES = {"PISO 1", "VENTILACION", "PISO 2", "TEMPERATURA"};
    private static final String[] OFFICE_TEXTURES = {
        "art/front.png", "art/sideRight.png", "art/back.png", "art/sideLeft.png"
    };

    private final OrthographicCamera camera = new OrthographicCamera();
    private final Viewport viewport = new FitViewport(WIDTH, HEIGHT, camera);
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final BitmapFont font = new BitmapFont();
    private final Vector2 touchPoint = new Vector2();
    private final GlyphLayout glyphLayout = new GlyphLayout();
    private final Texture[] office = new Texture[OFFICE_TEXTURES.length];
    private final Texture[] jumpscareFrames;
    private final Texture cameraFeed;
    private final Texture creature;
    private final Array<Enemy> enemies = new Array<>();
    private final Music ambience;
    private final Sound monitorUp;
    private final Sound monitorDown;
    private final Sound flashlightSound;
    private final Sound gameOverSound;

    private GameState state = GameState.TITLE;
    private float gameTime;
    private float battery = 100f;
    private float air = 100f;
    private float jumpscareTime;
    private float flickerTime;
    private int direction;
    private int cameraIndex;
    private boolean monitorUpState;
    private boolean hidden;
    private boolean leftDoorClosed;
    private boolean rightDoorClosed;
    private boolean flashlightOn;
    private boolean holdingBreath;
    private boolean approached;

    NightScreen() {
        font.getData().setScale(1.25f);
        font.setColor(Color.WHITE);

        for (int i = 0; i < OFFICE_TEXTURES.length; i++) {
            office[i] = loadTexture(OFFICE_TEXTURES[i]);
        }

        cameraFeed = loadTexture("art/camExample.png");
        creature = loadTexture("art/creature.png");
        jumpscareFrames = loadFrameSequence("art/jumpscare-sprites");

        ambience = loadMusic("audio/ambience.ogg");
        monitorUp = loadSound("audio/monitor_up.ogg");
        monitorDown = loadSound("audio/monitor_down.ogg");
        flashlightSound = loadSound("audio/flashlight.ogg");
        gameOverSound = loadSound("audio/gameover.ogg");

        enemies.add(new Enemy("JOLLY", 5.27f, 6, Side.LEFT));
        enemies.add(new Enemy("TAL", 4.63f, 7, Side.RIGHT));
        enemies.add(new Enemy("TWEETIE", 5.04f, 6, Side.VENT));
        enemies.add(new Enemy("GEORGE", 5f, 5, Side.CENTER));

        Gdx.input.setInputProcessor(new Controls());
        Gdx.input.setCatchKey(Input.Keys.BACK, true);
        if (ambience != null) {
            ambience.setLooping(true);
            ambience.setVolume(0.35f);
            ambience.play();
        }
    }

    @Override
    public void render(float delta) {
        float dt = Math.min(delta, 0.05f);
        flickerTime += dt;
        Gdx.gl.glClearColor(0.015f, 0.02f, 0.025f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply();

        if (state == GameState.TITLE) {
            drawTitle();
            return;
        }
        if (state == GameState.PLAYING || state == GameState.CAMERAS) {
            updateGame(dt);
        }
        drawScene();
    }

    private void updateGame(float dt) {
        gameTime += dt;
        if (flashlightOn && battery > 0f) {
            battery = Math.max(0f, battery - 11f * dt);
            if (battery == 0f) flashlightOn = false;
        } else {
            battery = Math.min(100f, battery + 4f * dt);
        }

        if (hidden) {
            if (holdingBreath) {
                air = Math.max(0f, air - 13f * dt);
                if (air == 0f) endNight(false);
            } else {
                air = Math.min(100f, air + 8f * dt);
            }
        } else {
            air = Math.min(100f, air + 14f * dt);
        }

        for (Enemy enemy : enemies) {
            enemy.update(dt, monitorUpState, flashlightOn && flashlightTargets(enemy));
            if (enemy.progress >= 3 && canReachPlayer(enemy)) {
                endNight(false);
                return;
            }
        }

        if (gameTime >= NIGHT_SECONDS) {
            endNight(true);
        }
    }

    private boolean canReachPlayer(Enemy enemy) {
        if (hidden) return enemy.side == Side.VENT && !holdingBreath;
        if (enemy.side == Side.LEFT) return !leftDoorClosed;
        if (enemy.side == Side.RIGHT) return !rightDoorClosed;
        if (enemy.side == Side.VENT) return true;
        return direction == 0 && !monitorUpState;
    }

    private boolean flashlightTargets(Enemy enemy) {
        return (enemy.side == Side.LEFT && direction == 3)
            || (enemy.side == Side.RIGHT && direction == 1)
            || (enemy.side == Side.CENTER && direction == 0);
    }

    private void drawTitle() {
        camera.update();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        drawCover(batch, office[0]);
        batch.end();
        drawDarkOverlay(0.72f);
        beginText();
        drawCentered("TURNO DE NOCHE", 0, 432, 64f, Color.WHITE);
        drawCentered("SUPERVIVENCIA EN LA OSCURIDAD", 0, 374, 25f, new Color(0.72f, 0.82f, 0.82f, 1f));
        drawCentered("TOCA PARA COMENZAR", 0, 204, 27f, new Color(0.9f, 0.73f, 0.42f, 1f));
        drawCentered("A / D GIRAR     SPACE CAMARAS     S ESCONDERSE     Q LINTERNA", 0, 145, 17f, Color.LIGHT_GRAY);
        drawCentered("MANTEN SHIFT PARA CONTENER LA RESPIRACION", 0, 112, 17f, Color.LIGHT_GRAY);
        font.draw(batch, "6:00", 0, 0);
        batch.end();
    }

    private void drawScene() {
        camera.update();
        batch.setProjectionMatrix(camera.combined);

        batch.begin();
        if (state == GameState.CAMERAS) drawCover(batch, cameraFeed);
        else drawOffice();
        batch.end();

        if (state == GameState.CAMERAS) {
            drawCameraEffects();
        } else if (state == GameState.JUMPSCARE) {
            drawJumpscare();
            return;
        } else if (state == GameState.WON) {
            drawDarkOverlay(0.73f);
            drawEndCard(true);
            return;
        } else if (state == GameState.LOST) {
            drawDarkOverlay(0.78f);
            drawEndCard(false);
            return;
        } else {
            drawDarkOverlay(flashlightOn ? 0.035f : (0.08f + MathUtils.sin(flickerTime * 2.2f) * 0.02f));
            if (flashlightOn) drawFlashlightGlow();
            if (hidden) drawHiddenOverlay();
            if (direction == 0) drawDoors();
        }
        drawHud();
        drawControls();
    }

    private void drawCameraEffects() {
        drawDarkOverlay(0.24f);
        beginShapes();
        shapes.setColor(0.03f, 0.11f, 0.12f, 0.87f);
        shapes.rect(0, 650, WIDTH, 70);
        shapes.setColor(0.1f, 0.75f, 0.72f, 0.9f);
        shapes.rect(18, 12, WIDTH - 36, HEIGHT - 82);
        shapes.setColor(0.015f, 0.02f, 0.025f, 0.35f);
        shapes.rect(19, 13, WIDTH - 38, HEIGHT - 84);
        shapes.end();

        batch.begin();
        for (int i = 0; i < enemies.size; i++) {
            Enemy enemy = enemies.get(i);
            if (enemy.progress > 0) {
                float x = 225 + (i % 2) * 450f + (enemy.progress - 1) * 42f;
                float y = 245 + (i % 2) * 26f;
                batch.setColor(1f, 1f, 1f, Math.min(0.95f, 0.4f + enemy.progress * 0.18f));
                batch.draw(creature, x, y, 250, 190);
            }
        }
        batch.setColor(Color.WHITE);
        batch.end();

        beginText();
        drawCentered("SISTEMA DE VIGILANCIA  //  " + CAMERA_NAMES[cameraIndex], 0, 675, 23f, Color.WHITE);
        font.draw(batch, "CAM " + String.format("%02d", cameraIndex + 1), 44, 624);
        font.draw(batch, "SENAL INESTABLE", 1030, 624);
        for (int i = 0; i < enemies.size; i++) {
            Enemy enemy = enemies.get(i);
            font.setColor(enemy.progress > 0 ? new Color(1f, 0.65f, 0.35f, 1f) : Color.LIGHT_GRAY);
            font.draw(batch, enemy.name + "  " + (enemy.progress > 0 ? "MOVIMIENTO DETECTADO" : "SIN ACTIVIDAD"), 50, 90 + i * 28);
        }
        font.setColor(Color.WHITE);
        batch.end();
    }

    private void drawHud() {
        beginShapes();
        shapes.setColor(0f, 0f, 0f, 0.42f);
        shapes.rect(0, HEIGHT - 76, WIDTH, 76);
        shapes.rect(0, 0, WIDTH, 86);
        shapes.end();

        int minute = Math.min(6 * 60, (int) gameTime);
        int hour = 12 + minute / 60;
        if (hour > 12) hour -= 12;
        String clock = String.format("%d:%02d AM", hour, minute % 60);
        beginText();
        font.draw(batch, "NOCHE 1", 34, 680);
        font.draw(batch, "HORA  " + clock, WIDTH - 236, 680);
        font.draw(batch, "BATERIA", 37, 45);
        font.draw(batch, "AIRE", 300, 45);
        font.draw(batch, "MANTEN SHIFT PARA CONTENER LA RESPIRACION", 570, 45);
        batch.end();

        beginShapes();
        drawMeter(111, 29, 142, 14, battery, new Color(0.85f, 0.68f, 0.24f, 1f));
        drawMeter(350, 29, 142, 14, air, new Color(0.25f, 0.75f, 0.72f, 1f));
        shapes.end();

        if (state == GameState.CAMERAS) {
            beginText();
            font.draw(batch, "A / D CAMBIAR CAMARA", 46, 605);
            batch.end();
        }
    }

    private void drawControls() {
        beginShapes();
        float[][] positions = {
            {18, 92}, {154, 92}, {290, 92}, {426, 92},
            {562, 92}, {698, 92}, {834, 92}, {970, 92}, {1106, 92}
        };
        String[] labels = {"A  IZQ", "D  DER", "S  OCULTAR", "PUERTA IZQ", "PUERTA DER", "SHIFT  AIRE", "Q  LUZ", "W  ACERCAR", "SPACE  CAM"};
        for (int i = 0; i < positions.length; i++) {
            boolean active = (i == 3 && leftDoorClosed) || (i == 4 && rightDoorClosed)
                || (i == 5 && holdingBreath) || (i == 6 && flashlightOn)
                || (i == 7 && approached) || (i == 8 && monitorUpState);
            shapes.setColor(active ? 0.35f : 0.015f, active ? 0.28f : 0.04f, active ? 0.15f : 0.05f, 0.88f);
            shapes.rect(positions[i][0], positions[i][1], 122, 54);
            shapes.setColor(0.7f, 0.76f, 0.72f, 0.75f);
            shapes.rect(positions[i][0], positions[i][1], 122, 2);
            shapes.rect(positions[i][0], positions[i][1] + 52, 122, 2);
            shapes.rect(positions[i][0], positions[i][1], 2, 54);
            shapes.rect(positions[i][0] + 120, positions[i][1], 2, 54);
        }
        shapes.end();

        beginText();
        for (int i = 0; i < positions.length; i++) {
            font.draw(batch, labels[i], positions[i][0] + 8, positions[i][1] + 33);
        }
        batch.end();
    }

    private void drawDoors() {
        beginShapes();
        if (leftDoorClosed) {
            shapes.setColor(0.025f, 0.035f, 0.035f, 0.88f);
            shapes.rect(0, 122, 140, 470);
            shapes.setColor(0.47f, 0.36f, 0.19f, 0.8f);
            shapes.rect(132, 122, 8, 470);
        }
        if (rightDoorClosed) {
            shapes.setColor(0.025f, 0.035f, 0.035f, 0.88f);
            shapes.rect(WIDTH - 140, 122, 140, 470);
            shapes.setColor(0.47f, 0.36f, 0.19f, 0.8f);
            shapes.rect(WIDTH - 140, 122, 8, 470);
        }
        shapes.end();

        if (direction == 0) {
            beginText();
            if (enemies.get(0).progress >= 2 && !leftDoorClosed) {
                font.setColor(Color.ORANGE);
                font.draw(batch, "PRESENCIA", 28, 590);
            }
            if (enemies.get(1).progress >= 2 && !rightDoorClosed) {
                font.setColor(Color.ORANGE);
                font.draw(batch, "PRESENCIA", WIDTH - 165, 590);
            }
            font.setColor(Color.WHITE);
            batch.end();
        }
    }

    private void drawFlashlightGlow() {
        beginShapes();
        shapes.setColor(0.78f, 0.74f, 0.47f, 0.16f);
        shapes.ellipse(340, 125, 600, 470);
        shapes.setColor(0.9f, 0.87f, 0.69f, 0.08f);
        shapes.ellipse(430, 180, 420, 350);
        shapes.end();
    }

    private void drawHiddenOverlay() {
        drawDarkOverlay(0.78f);
        beginText();
        drawCentered("ESCONDIDO", 0, 414, 44f, new Color(0.82f, 0.84f, 0.79f, 1f));
        drawCentered(holdingBreath ? "NO RESPIRES..." : "ESCUCHA ANTES DE SALIR", 0, 362, 21f, Color.LIGHT_GRAY);
        batch.end();
    }

    private void drawJumpscare() {
        if (jumpscareFrames.length > 0) {
            int frame = Math.min(jumpscareFrames.length - 1, (int) (jumpscareTime * 16f));
            batch.begin();
            drawCover(batch, jumpscareFrames[frame]);
            batch.end();
            jumpscareTime += Gdx.graphics.getDeltaTime();
            if (jumpscareTime > 2.4f) {
                state = GameState.LOST;
            }
        } else {
            state = GameState.LOST;
        }
    }

    private void drawEndCard(boolean won) {
        beginText();
        drawCentered(won ? "6:00 AM" : "FIN DE LA NOCHE", 0, 424, 58f,
            won ? new Color(0.93f, 0.83f, 0.55f, 1f) : Color.WHITE);
        drawCentered(won ? "SOBREVIVISTE AL TURNO" : "ALGO TE ENCONTRO EN LA OSCURIDAD", 0, 362, 22f, Color.LIGHT_GRAY);
        drawCentered("TOCA PARA VOLVER A INTENTAR", 0, 206, 22f, Color.WHITE);
        batch.end();
    }

    private void drawDarkOverlay(float alpha) {
        beginShapes();
        shapes.setColor(0f, 0f, 0f, MathUtils.clamp(alpha, 0f, 0.95f));
        shapes.rect(0, 0, WIDTH, HEIGHT);
        shapes.end();
    }

    private void drawCover(SpriteBatch spriteBatch, Texture texture) {
        if (texture != null) {
            spriteBatch.setColor(Color.WHITE);
            spriteBatch.draw(texture, 0, 0, WIDTH, HEIGHT);
        }
    }

    private void drawOffice() {
        Texture texture = office[direction];
        if (texture == null) return;
        batch.setColor(Color.WHITE);
        float zoom = approached ? 1.12f : 1f;
        float width = WIDTH * zoom;
        float height = HEIGHT * zoom;
        batch.draw(texture, (WIDTH - width) / 2f, (HEIGHT - height) / 2f, width, height);
    }

    private void drawMeter(float x, float y, float width, float height, float value, Color color) {
        shapes.setColor(0.05f, 0.06f, 0.06f, 0.9f);
        shapes.rect(x, y, width, height);
        shapes.setColor(color);
        shapes.rect(x, y, width * value / 100f, height);
    }

    private void beginShapes() {
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
    }

    private void beginText() {
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
    }

    private void drawCentered(String text, float x, float y, float size, Color color) {
        font.getData().setScale(size / 16f);
        font.setColor(color);
        glyphLayout.setText(font, text);
        float textWidth = glyphLayout.width;
        font.draw(batch, text, (WIDTH - textWidth) / 2f + x, y);
        font.getData().setScale(1.25f);
        font.setColor(Color.WHITE);
    }

    private Texture loadTexture(String path) {
        if (!Gdx.files.internal(path).exists()) {
            throw new IllegalStateException("Falta el recurso requerido: " + path + ". Ejecuta scripts/setup-assets.sh");
        }
        Texture texture = new Texture(Gdx.files.internal(path));
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return texture;
    }

    private Texture[] loadFrameSequence(String path) {
        com.badlogic.gdx.files.FileHandle directory = Gdx.files.internal(path);
        if (!directory.exists()) return new Texture[0];
        com.badlogic.gdx.files.FileHandle[] files = directory.list(".png");
        Arrays.sort(files, Comparator.comparing(com.badlogic.gdx.files.FileHandle::name));
        Texture[] result = new Texture[files.length];
        for (int i = 0; i < files.length; i++) {
            result[i] = new Texture(files[i]);
            result[i].setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        }
        return result;
    }

    private Music loadMusic(String path) {
        return Gdx.files.internal(path).exists() ? Gdx.audio.newMusic(Gdx.files.internal(path)) : null;
    }

    private Sound loadSound(String path) {
        return Gdx.files.internal(path).exists() ? Gdx.audio.newSound(Gdx.files.internal(path)) : null;
    }

    private void turn(int amount) {
        if (state == GameState.CAMERAS) {
            cameraIndex = (cameraIndex + amount + CAMERA_NAMES.length) % CAMERA_NAMES.length;
        } else if (state == GameState.PLAYING && !hidden && !monitorUpState) {
            direction = (direction + amount + office.length) % office.length;
            approached = false;
        }
    }

    private void approach() {
        if (state == GameState.PLAYING && direction == 0 && !hidden && !monitorUpState) {
            approached = !approached;
        }
    }

    private void toggleHide() {
        if (state == GameState.CAMERAS) {
            lowerMonitor();
            return;
        }
        if (state != GameState.PLAYING) return;
        if (monitorUpState) {
            lowerMonitor();
            return;
        }
        hidden = !hidden;
        approached = false;
        if (!hidden) holdingBreath = false;
    }

    private void raiseMonitor() {
        if (state != GameState.PLAYING || hidden || direction != 0) return;
        if (monitorUpState) {
            lowerMonitor();
            return;
        }
        monitorUpState = true;
        approached = false;
        state = GameState.CAMERAS;
        if (monitorUp != null) monitorUp.play(0.8f);
    }

    private void lowerMonitor() {
        if (!monitorUpState) return;
        monitorUpState = false;
        state = GameState.PLAYING;
        if (monitorDown != null) monitorDown.play(0.8f);
    }

    private void toggleDoor(boolean left) {
        if (state != GameState.PLAYING || direction != 0 || hidden || monitorUpState) return;
        if (left) leftDoorClosed = !leftDoorClosed;
        else rightDoorClosed = !rightDoorClosed;
    }

    private void endNight(boolean won) {
        if (state != GameState.PLAYING && state != GameState.CAMERAS) return;
        monitorUpState = false;
        state = won ? GameState.WON : GameState.JUMPSCARE;
        jumpscareTime = 0f;
        if (ambience != null) ambience.stop();
        if (!won && gameOverSound != null) gameOverSound.play(0.8f);
    }

    private void startNight() {
        state = GameState.PLAYING;
        gameTime = 0f;
        battery = 100f;
        air = 100f;
        direction = 0;
        cameraIndex = 0;
        monitorUpState = false;
        hidden = false;
        leftDoorClosed = false;
        rightDoorClosed = false;
        approached = false;
        for (Enemy enemy : enemies) enemy.reset();
        if (ambience != null) ambience.play();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void dispose() {
        batch.dispose();
        shapes.dispose();
        font.dispose();
        for (Texture texture : office) dispose(texture);
        dispose(cameraFeed);
        dispose(creature);
        for (Texture texture : jumpscareFrames) dispose(texture);
        dispose(ambience);
        dispose(monitorUp);
        dispose(monitorDown);
        dispose(flashlightSound);
        dispose(gameOverSound);
    }

    private void dispose(Disposable disposable) {
        if (disposable != null) disposable.dispose();
    }

    private final class Controls extends InputAdapter {
        @Override
        public boolean keyDown(int keycode) {
            switch (keycode) {
                case Input.Keys.A: turn(-1); return true;
                case Input.Keys.D: turn(1); return true;
                case Input.Keys.S: toggleHide(); return true;
                case Input.Keys.W: approach(); return true;
                case Input.Keys.SPACE: raiseMonitor(); return true;
                case Input.Keys.Q:
                    flashlightOn = true;
                    if (flashlightSound != null) flashlightSound.play(0.55f);
                    return true;
                case Input.Keys.SHIFT_LEFT:
                case Input.Keys.SHIFT_RIGHT:
                    holdingBreath = hidden;
                    return true;
                case Input.Keys.ESCAPE:
                case Input.Keys.BACK:
                    if (state == GameState.CAMERAS) {
                        lowerMonitor();
                    } else {
                        state = GameState.TITLE;
                        if (ambience != null) ambience.stop();
                    }
                    return true;
                default: return false;
            }
        }

        @Override
        public boolean keyUp(int keycode) {
            if (keycode == Input.Keys.Q) {
                flashlightOn = false;
                return true;
            }
            if (keycode == Input.Keys.SHIFT_LEFT || keycode == Input.Keys.SHIFT_RIGHT) {
                holdingBreath = false;
                return true;
            }
            return false;
        }

        @Override
        public boolean touchDown(int screenX, int screenY, int pointer, int button) {
            viewport.unproject(touchPoint.set(screenX, screenY));
            float x = touchPoint.x;
            float y = touchPoint.y;
            if (state == GameState.TITLE || state == GameState.WON || state == GameState.LOST) {
                startNight();
                return true;
            }

            if (isInside(x, y, 698, 92)) {
                holdingBreath = hidden;
                return true;
            }
            if (isInside(x, y, 834, 92)) {
                flashlightOn = true;
                if (flashlightSound != null) flashlightSound.play(0.55f);
                return true;
            }
            if (isInside(x, y, 18, 92)) { turn(-1); return true; }
            if (isInside(x, y, 154, 92)) { turn(1); return true; }
            if (isInside(x, y, 290, 92)) { toggleHide(); return true; }
            if (isInside(x, y, 426, 92)) { toggleDoor(true); return true; }
            if (isInside(x, y, 562, 92)) { toggleDoor(false); return true; }
            if (isInside(x, y, 970, 92)) { approach(); return true; }
            if (isInside(x, y, 1106, 92)) { raiseMonitor(); return true; }
            if (state == GameState.CAMERAS && y > 640) {
                int tab = MathUtils.clamp((int) ((x - 190) / 225f), 0, CAMERA_NAMES.length - 1);
                cameraIndex = tab;
                return true;
            }
            return true;
        }

        @Override
        public boolean touchUp(int screenX, int screenY, int pointer, int button) {
            flashlightOn = false;
            holdingBreath = false;
            return true;
        }
    }

    private static boolean isInside(float x, float y, float left, float bottom) {
        return x >= left && x <= left + 122 && y >= bottom && y <= bottom + 54;
    }

    private enum GameState { TITLE, PLAYING, CAMERAS, JUMPSCARE, WON, LOST }
    private enum Side { LEFT, RIGHT, VENT, CENTER }

    private static final class Enemy {
        private final String name;
        private final float interval;
        private final int aggression;
        private final Side side;
        private float timer;
        private int progress;

        private Enemy(String name, float interval, int aggression, Side side) {
            this.name = name;
            this.interval = interval;
            this.aggression = aggression;
            this.side = side;
        }

        private void update(float dt, boolean camerasAreUp, boolean repelledByLight) {
            timer += dt;
            if (timer < interval) return;
            timer -= interval;
            if (repelledByLight && progress > 0) {
                progress--;
                return;
            }
            if (MathUtils.random(0, 20) < aggression) {
                if (camerasAreUp && progress > 0 && MathUtils.randomBoolean(0.18f)) {
                    progress--;
                } else {
                    progress = Math.min(3, progress + 1);
                }
            }
        }

        private void reset() {
            timer = 0f;
            progress = 0;
        }
    }
}
