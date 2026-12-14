package pl.apex.memories.guitar.mini;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;

import pl.apex.memories.ui.Ui;

/** Minigra warsztatowa: robisz czynność rękami, a wynik (jakość 0–1) idzie wprost w stan gitary. */
public abstract class MiniGame extends Actor {
    public interface Done {
        void finished(float quality, String message);
    }

    protected final Ui ui;
    private Done done;
    private boolean finished;

    protected MiniGame(Ui ui) {
        this.ui = ui;
    }

    /** Co trzeba zrobić — jedno zdanie. */
    public abstract String instruction();

    /** Czy przycisk „Gotowe” ma sens w tej minigrze. */
    public boolean canConfirm() {
        return false;
    }

    public void confirm() {
    }

    public void setDone(Done d) {
        this.done = d;
    }

    public boolean isFinished() {
        return finished;
    }

    protected void finish(float quality, String message) {
        if (finished) {
            return;
        }
        finished = true;
        if (done != null) {
            done.finished(Math.max(0f, Math.min(1f, quality)), message);
        }
    }

    public void update(float dt) {
    }

    protected void rect(Batch b, float x, float y, float w, float h, float r, float g, float bl, float a) {
        b.setColor(r, g, bl, a);
        b.draw(ui.white, x, y, w, h);
    }

    protected void label(Batch b, String s, float x, float y, float r, float g, float bl) {
        ui.font.setColor(r, g, bl, 1f);
        ui.font.draw(b, s, x, y);
        ui.font.setColor(Color.WHITE);
    }
}
