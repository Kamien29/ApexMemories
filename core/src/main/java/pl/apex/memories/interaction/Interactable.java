package pl.apex.memories.interaction;

import com.badlogic.gdx.math.collision.BoundingBox;

import pl.apex.memories.game.GameContext;

/** Coś, na co można popatrzeć i nacisnąć przycisk akcji: drzwi, kasa, stół roboczy, postać… */
public interface Interactable {
    BoundingBox getBounds();

    /** Tekst podpowiedzi albo null, gdy teraz nie da się z tym nic zrobić. */
    String prompt(GameContext ctx);

    void interact(GameContext ctx);
}
