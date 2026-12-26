package com.turnodenoche;

import com.badlogic.gdx.Game;

public class NightGame extends Game {
    @Override
    public void create() {
        setScreen(new TurnoScreen());
    }

    @Override
    public void dispose() {
        if (getScreen() != null) getScreen().dispose();
        super.dispose();
    }
}
