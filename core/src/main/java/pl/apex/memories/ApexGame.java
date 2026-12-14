package pl.apex.memories;

import com.badlogic.gdx.Game;

import pl.apex.memories.localization.Lang;
import pl.apex.memories.screens.GameScreen;

/** Punkt wejścia gry (wspólny dla każdej platformy). Tylko wybiera język i uruchamia ekran gry. */
public class ApexGame extends Game {
    @Override
    public void create() {
        Lang.detect();
        setScreen(new GameScreen());
    }

    @Override
    public void dispose() {
        if (getScreen() != null) {
            getScreen().dispose();
        }
    }
}
