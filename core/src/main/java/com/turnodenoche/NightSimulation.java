package com.turnodenoche;

import java.util.Random;

final class NightSimulation {
    static final int NIGHT_LENGTH_SECONDS = 360;
    static final int CAMERA_COUNT = 25;

    enum Side {
        LEFT, RIGHT, VENT, CENTER, ENVIRONMENT
    }

    boolean activateVentOverride() {
        if (overrideCooldown > 0f) return false;
        overrideCooldown = 30f;
        ventPressure = 100f;
        ventLeakTimer = 0f;
        gas = Math.max(0f, gas - 35f);
        retreat(threats[2]);
        retreat(threats[8]);
        return true;
    }

    enum Outcome {
        NONE, LOST, WON
    }

    static final class Threat {
        final String name;
        Side side;
        final int baseAggression;
        final float interval;
        final int spriteId;
        int[] route;
        final boolean canForcePlayerOut;
        boolean canBreakDoors;
        boolean cameraDisruptor;
        int aggression;
        int stage;
        int room;
        float timer;
        float attackTimer;

        Threat(String name, Side side, int aggression, float interval, int spriteId,
               int[] route, boolean canForcePlayerOut) {
            this.name = name;
            this.side = side;
            this.baseAggression = aggression;
            this.aggression = aggression;
            this.interval = interval;
            this.spriteId = spriteId;
            this.route = route;
            this.canForcePlayerOut = canForcePlayerOut;
        }

        void reset() {
            stage = 0;
            room = route.length == 0 ? -1 : route[0];
            timer = 0f;
            attackTimer = 0f;
        }
    }

    private static final int[][] JOLLY_ROUTES = {
        {0, 2, 4, 7, 10, 13, 16},
        {1, 3, 6, 9, 12, 15, 18}
    };
    private static final int[][] TAL_ROUTES = {
        {1, 3, 5, 8, 11, 14, 17},
        {2, 5, 8, 12, 15, 18},
        {3, 6, 9, 12, 15, 19},
        {4, 7, 10, 13, 17, 20},
        {9, 11, 14, 19, 21, 23},
        {10, 12, 15, 20, 22, 24}
    };

    private final Random random;
    final Threat[] threats = {
        new Threat("JOLLY", Side.LEFT, 2, 5.27f, 200, new int[]{1, 3, 5, 8, 11, 14, 17}, false),
        new Threat("TAL", Side.RIGHT, 1, 4.63f, 216, new int[]{2, 5, 8, 12, 15, 19, 22}, true),
        new Threat("TWEETIE", Side.VENT, 2, 5.04f, 257, new int[]{0, 4, 7, 10, 13, 18, 21, 24}, false),
        new Threat("GEORGE", Side.CENTER, 5, 5f, 281, new int[]{3, 6, 9, 12, 16, 20}, false),
        new Threat("MAXIE", Side.RIGHT, 5, 5f, 286, new int[]{0, 2, 5, 8, 11, 15, 18}, false),
        new Threat("TEMPERATURA", Side.ENVIRONMENT, 5, 0.8f, -1, new int[0], false),
        new Threat("MAXIE DECAIDO", Side.LEFT, 0, 5f, 356, new int[]{2, 4, 8, 11, 14, 17}, false),
        new Threat("GEORGE DECAIDO", Side.CENTER, 0, 5f, 354, new int[]{1, 5, 9, 13, 17, 21}, false),
        new Threat("TWEETIE DECAIDA", Side.VENT, 0, 5f, 344, new int[]{0, 6, 10, 14, 18, 23}, false),
        new Threat("ANTONETTE", Side.VENT, 0, 15f, 357, new int[]{4, 8, 12, 16, 20, 24}, false),
        new Threat("JOLLY DECAIDO", Side.LEFT, 0, 5f, 347, new int[]{3, 6, 9, 12, 15, 18}, true)
    };

    private final float[] floorTemperatures = {35f, 35f, 35f, 35f};
    private float elapsed;
    private float power = 100f;
    private float oxygen = 100f;
    private float gas;
    private float ventPressure = 100f;
    private float ventLeakTimer;
    private float overrideCooldown;
    private float blackoutTimer;
    private float cameraErrorTimer;
    private int temperatureFloor;
    private boolean forcePlayerOut;
    private Side brokenDoorSide;
    private Threat attackingThreat;

    NightSimulation() {
        this(new Random());
    }

    NightSimulation(Random random) {
        this.random = random;
        threats[9].cameraDisruptor = true;
        reset();
    }

    void reset() {
        elapsed = 0f;
        power = 100f;
        oxygen = 100f;
        gas = 0f;
        ventPressure = 100f;
        ventLeakTimer = 0f;
        overrideCooldown = 0f;
        blackoutTimer = 0f;
        cameraErrorTimer = 0f;
        temperatureFloor = 0;
        forcePlayerOut = false;
        brokenDoorSide = null;
        attackingThreat = null;
        Threat jolly = threats[0];
        jolly.route = JOLLY_ROUTES[random.nextInt(JOLLY_ROUTES.length)];
        jolly.side = jolly.route == JOLLY_ROUTES[0] ? Side.LEFT : Side.RIGHT;
        Threat decayedJolly = threats[10];
        decayedJolly.route = JOLLY_ROUTES[random.nextInt(JOLLY_ROUTES.length)];
        decayedJolly.side = decayedJolly.route == JOLLY_ROUTES[0] ? Side.LEFT : Side.RIGHT;
        int talPath = random.nextInt(TAL_ROUTES.length);
        threats[1].route = TAL_ROUTES[talPath];
        threats[1].side = talPath == 0 ? Side.LEFT
            : talPath == 1 ? Side.RIGHT : Side.VENT;
        threats[1].canBreakDoors = talPath < 4;
        for (Threat threat : threats) {
            threat.reset();
        }
        for (int i = 0; i < floorTemperatures.length; i++) {
            floorTemperatures[i] = 35f;
        }
    }

    Outcome update(float delta, boolean monitorRaised, int cameraRoom, int cameraTab,
                   int direction, boolean leftDoorClosed, boolean rightDoorClosed,
                   boolean hidden, boolean breathHeld, boolean flashlightHeld) {
        elapsed += delta;
        updatePower(delta, monitorRaised, leftDoorClosed, rightDoorClosed, flashlightHeld);
        updateAirAndGas(delta, hidden, breathHeld);
        updateTemperature(delta, cameraTab == 3);
        updateVentilation(delta);
        cameraErrorTimer = Math.max(0f, cameraErrorTimer - delta);

        blackoutTimer = power <= 0f ? blackoutTimer + delta : 0f;
        if (blackoutTimer >= 20f || oxygen <= 0f || maxTemperature() >= 100f
            || (gas >= 100f && hidden && !breathHeld)) {
            return Outcome.LOST;
        }

        for (Threat threat : threats) {
            if (threat.side == Side.ENVIRONMENT || threat.aggression == 0) {
                continue;
            }
            if (threat.cameraDisruptor) {
                updateCameraDisruptor(threat, delta, monitorRaised, cameraRoom);
                continue;
            }
            Outcome outcome = updateThreat(threat, delta, monitorRaised, cameraRoom,
                direction, leftDoorClosed, rightDoorClosed, hidden, flashlightHeld);
            if (outcome != Outcome.NONE) {
                attackingThreat = threat;
                return outcome;
            }
        }

        return elapsed >= NIGHT_LENGTH_SECONDS ? Outcome.WON : Outcome.NONE;
    }

    private void updatePower(float delta, boolean monitorRaised, boolean leftDoorClosed,
                             boolean rightDoorClosed, boolean flashlightHeld) {
        float drainPerSecond = 0.045f
            + (monitorRaised ? 0.16f : 0f)
            + (leftDoorClosed ? 0.22f : 0f)
            + (rightDoorClosed ? 0.22f : 0f)
            + (flashlightHeld ? 0.48f : 0f);
        power = Math.max(0f, power - drainPerSecond * delta);
    }

    private void updateAirAndGas(float delta, boolean hidden, boolean breathHeld) {
        Threat tweetie = threats[2];
        Threat decayedTweetie = threats[8];
        if (tweetie.stage >= 4 || decayedTweetie.stage >= 4) {
            gas = Math.min(100f, gas + (tweetie.stage >= 4 ? 0.12f : 0f)
                * delta + (decayedTweetie.stage >= 4 ? 0.08f * delta : 0f));
        } else {
            gas = Math.max(0f, gas - 1.2f * delta);
        }
        if (ventPressure < 25f) {
            gas = Math.min(100f, gas + (25f - ventPressure) * 0.012f * delta);
        }
        if (breathHeld && hidden) {
            oxygen = Math.max(0f, oxygen - 10f * delta);
        } else if (hidden) {
            oxygen = Math.max(0f, oxygen - (1.5f + gas * 0.035f) * delta);
        } else {
            oxygen = Math.min(100f, oxygen + 8f * delta);
        }
    }

    private void updateTemperature(float delta, boolean monitoringTemperature) {
        Threat temperatureThreat = threats[5];
        float heating = (0.035f + temperatureThreat.aggression * 0.006f) * delta;
        for (int floor = 0; floor < floorTemperatures.length; floor++) {
            floorTemperatures[floor] = Math.min(110f, floorTemperatures[floor] + heating);
        }
        if (monitoringTemperature) {
            floorTemperatures[temperatureFloor] = Math.max(20f,
                floorTemperatures[temperatureFloor] - 1.4f * delta);
        }
    }

    private void updateVentilation(float delta) {
        overrideCooldown = Math.max(0f, overrideCooldown - delta);
        boolean leakActive = threats[2].stage >= 4 || threats[8].stage >= 4;
        if (leakActive) {
            ventPressure = Math.max(0f, ventPressure - 0.35f * delta);
            ventLeakTimer += delta;
        } else {
            ventPressure = Math.min(100f, ventPressure + 0.1f * delta);
            ventLeakTimer = Math.max(0f, ventLeakTimer - delta);
        }
    }

    private Outcome updateThreat(Threat threat, float delta, boolean monitorRaised,
                                 int cameraRoom, int direction, boolean leftDoorClosed,
                                 boolean rightDoorClosed, boolean hidden, boolean flashlightHeld) {
        boolean facingThreat = threat.side == Side.LEFT && direction == 3
            || threat.side == Side.RIGHT && direction == 1
            || threat.side == Side.CENTER && direction == 0
            || threat.side == Side.VENT && (direction == 0 || direction == 2);
        if (threat.attackTimer > 0f) {
            if (flashlightHeld && facingThreat) {
                retreat(threat);
                return Outcome.NONE;
            }
            boolean blocked = threat.side == Side.LEFT && leftDoorClosed
                || threat.side == Side.RIGHT && rightDoorClosed;
            if (blocked) {
                threat.attackTimer -= delta;
                if (threat.attackTimer <= 0f) {
                    if (threat.canBreakDoors) {
                        brokenDoorSide = threat.side;
                    } else {
                        retreat(threat);
                    }
                }
                return Outcome.NONE;
            }
            if (hidden && !threat.canForcePlayerOut) {
                threat.attackTimer -= delta * 0.5f;
                return Outcome.NONE;
            }
            if (hidden) {
                forcePlayerOut = true;
            }
            threat.attackTimer -= delta;
            return threat.attackTimer <= 0f ? Outcome.LOST : Outcome.NONE;
        }

        threat.timer += delta;
        if (threat.timer < threat.interval) {
            return Outcome.NONE;
        }
        threat.timer %= threat.interval;
        if (random.nextInt(21) >= threat.aggression) {
            return Outcome.NONE;
        }
        if (monitorRaised && threat.room == cameraRoom && random.nextBoolean()) {
            return Outcome.NONE;
        }

        if (threat.stage < threat.route.length) {
            threat.room = threat.route[threat.stage];
            threat.stage++;
        } else {
            threat.attackTimer = facingThreat ? 5f : 8f;
        }
        return Outcome.NONE;
    }

    private void updateCameraDisruptor(Threat threat, float delta, boolean monitorRaised, int cameraRoom) {
        if (threat.attackTimer > 0f) {
            threat.attackTimer -= delta;
            if (threat.attackTimer <= 0f) {
                threat.stage = 0;
                threat.room = -1;
            }
            return;
        }
        threat.timer += delta;
        if (threat.timer < threat.interval) return;
        threat.timer %= threat.interval;
        if (!monitorRaised || random.nextInt(21) >= threat.aggression) return;
        threat.room = cameraRoom;
        threat.stage = 1;
        threat.attackTimer = 2f;
        cameraErrorTimer = 3f;
    }

    private void retreat(Threat threat) {
        threat.stage = Math.max(0, threat.stage - 2);
        threat.room = threat.stage == 0 ? threat.route[0] : threat.route[threat.stage - 1];
        threat.attackTimer = 0f;
    }

    void coolFloor(int floor) {
        temperatureFloor = Math.max(0, Math.min(floorTemperatures.length - 1, floor));
        floorTemperatures[temperatureFloor] = Math.max(20f, floorTemperatures[temperatureFloor] - 7f);
    }

    boolean consumeForcePlayerOut() {
        boolean result = forcePlayerOut;
        forcePlayerOut = false;
        return result;
    }

    Side consumeBrokenDoor() {
        Side result = brokenDoorSide;
        brokenDoorSide = null;
        return result;
    }

    float getElapsed() {
        return elapsed;
    }

    float getPower() {
        return power;
    }

    float getOxygen() {
        return oxygen;
    }

    float getGas() {
        return gas;
    }

    float getVentPressure() {
        return ventPressure;
    }

    float getOverrideCooldown() {
        return overrideCooldown;
    }

    float getCameraErrorTimer() {
        return cameraErrorTimer;
    }

    float getFloorTemperature(int floor) {
        return floorTemperatures[floor];
    }

    float maxTemperature() {
        float maximum = floorTemperatures[0];
        for (int i = 1; i < floorTemperatures.length; i++) {
            maximum = Math.max(maximum, floorTemperatures[i]);
        }
        return maximum;
    }

    Threat getAttackingThreat() {
        return attackingThreat;
    }
}
