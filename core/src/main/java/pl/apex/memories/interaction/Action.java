package pl.apex.memories.interaction;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;

import pl.apex.memories.game.GameContext;

/** Uniwersalny interaktywny obiekt: pudło, tekst podpowiedzi i działanie. */
public class Action implements Interactable {
    public interface Text {
        String get(GameContext ctx);
    }

    public interface Run {
        void run(GameContext ctx);
    }

    private final BoundingBox bounds = new BoundingBox();
    private final Text text;
    private final Run run;

    public Action(float cx, float cy, float cz, float w, float h, float d, Text text, Run run) {
        this.text = text;
        this.run = run;
        setBox(cx, cy, cz, w, h, d);
    }

    public void setBox(float cx, float cy, float cz, float w, float h, float d) {
        bounds.set(new Vector3(cx - w / 2f, cy - h / 2f, cz - d / 2f),
                new Vector3(cx + w / 2f, cy + h / 2f, cz + d / 2f));
    }

    @Override
    public BoundingBox getBounds() {
        return bounds;
    }

    @Override
    public String prompt(GameContext ctx) {
        return text.get(ctx);
    }

    @Override
    public void interact(GameContext ctx) {
        run.run(ctx);
    }
}
