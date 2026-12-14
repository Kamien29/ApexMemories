package pl.apex.memories.ui;

import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;

/** Przycisk, który trzeba przytrzymać; po puszczeniu zgłasza, jak długo był trzymany (np. lutowanie). */
public class HoldButton extends TextButton {
    public interface Release {
        void released(float seconds);
    }

    private final String label;
    private float held = -1f;

    public HoldButton(String text, TextButtonStyle style, final Release release) {
        super(text, style);
        this.label = text;
        addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                held = 0f;
                return true;
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                if (held >= 0f) {
                    float s = held;
                    held = -1f;
                    setText(label);
                    release.released(s);
                }
            }
        });
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (held >= 0f) {
            held += delta;
            setText(label + "  " + ((int) (held * 10)) / 10f + " s");
        }
    }
}
