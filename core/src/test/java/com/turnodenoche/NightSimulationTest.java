package com.turnodenoche;

import org.junit.Test;

import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class NightSimulationTest {
    @Test
    public void zeroAggressionCanSurviveSixMinutes() {
        NightSimulation simulation = new NightSimulation(new Random(1));
        for (NightSimulation.Threat threat : simulation.threats) {
            threat.aggression = 0;
        }

        NightSimulation.Outcome result = NightSimulation.Outcome.NONE;
        for (int second = 0; second < NightSimulation.NIGHT_LENGTH_SECONDS; second++) {
            result = simulation.update(1f, false, 0, 0, 0,
                false, false, false, false, false);
        }

        assertEquals(NightSimulation.Outcome.WON, result);
        assertEquals(360f, simulation.getElapsed(), 0.01f);
    }

    @Test
    public void exposedThreatEventuallyCausesLoss() {
        NightSimulation simulation = new NightSimulation(new Random(2));
        disableAllThreatsExcept(simulation, 0);
        simulation.threats[0].aggression = 20;

        NightSimulation.Outcome result = NightSimulation.Outcome.NONE;
        for (int step = 0; step < 400 && result == NightSimulation.Outcome.NONE; step++) {
            result = simulation.update(0.25f, false, 0, 0, 3,
                false, false, false, false, false);
        }

        assertEquals(NightSimulation.Outcome.LOST, result);
        assertEquals("JOLLY", simulation.getAttackingThreat().name);
    }

    @Test
    public void closedDoorLetsThreatRetreat() {
        NightSimulation simulation = new NightSimulation(new Random(3));
        disableAllThreatsExcept(simulation, 0);
        simulation.threats[0].aggression = 20;
        simulation.threats[0].side = NightSimulation.Side.LEFT;

        NightSimulation.Outcome result = NightSimulation.Outcome.NONE;
        for (int second = 0; second < NightSimulation.NIGHT_LENGTH_SECONDS; second++) {
            result = simulation.update(1f, false, 0, 0, 3,
                true, false, false, false, false);
        }

        assertEquals(NightSimulation.Outcome.WON, result);
        assertFalse(simulation.threats[0].attackTimer > 0f);
    }

    @Test
    public void ventilationOverrideHasCooldown() {
        NightSimulation simulation = new NightSimulation(new Random(4));

        assertTrue(simulation.activateVentOverride());
        assertFalse(simulation.activateVentOverride());
    }

    @Test
    public void talBreaksClosedDoorInsteadOfRetreating() {
        NightSimulation simulation = new NightSimulation(new Random(5));
        disableAllThreatsExcept(simulation, 1);
        simulation.threats[1].aggression = 20;
        simulation.threats[1].side = NightSimulation.Side.RIGHT;
        simulation.threats[1].canBreakDoors = true;

        NightSimulation.Side brokenDoor = null;
        for (int step = 0; step < 400 && brokenDoor == null; step++) {
            simulation.update(0.25f, false, 0, 0, 1,
                false, true, false, false, false);
            brokenDoor = simulation.consumeBrokenDoor();
        }

        assertEquals(NightSimulation.Side.RIGHT, brokenDoor);
    }

    @Test
    public void antonetteDisruptsCamerasWithoutEndingTheNight() {
        NightSimulation simulation = new NightSimulation(new Random(6));
        disableAllThreatsExcept(simulation, 9);
        simulation.threats[9].aggression = 30;

        NightSimulation.Outcome result = NightSimulation.Outcome.NONE;
        boolean sawCameraError = false;
        for (int step = 0; step < 400 && result == NightSimulation.Outcome.NONE; step++) {
            result = simulation.update(0.25f, true, 7, 0, 0,
                false, false, false, false, false);
            sawCameraError |= simulation.getCameraErrorTimer() > 0f;
        }

        assertTrue(sawCameraError);
        assertEquals(NightSimulation.Outcome.NONE, result);
        assertEquals(100f, simulation.getElapsed(), 0.01f);
    }

    private static void disableAllThreatsExcept(NightSimulation simulation, int enabledIndex) {
        for (int i = 0; i < simulation.threats.length; i++) {
            if (i != enabledIndex) simulation.threats[i].aggression = 0;
        }
        simulation.threats[5].aggression = 0;
    }
}
