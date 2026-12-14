package pl.apex.memories.guitar.play;

import java.util.ArrayList;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;

import pl.apex.memories.guitar.GuitarState;
import pl.apex.memories.ui.Ui;

/** Pasek nadlatujących nut: trafiasz je, grając właściwą strunę z właściwym progiem w odpowiednim momencie. */
public class NoteHighwayActor extends Actor {
    public static final class Target {
        public final int t;
        public final int string;
        public final int fret;
        public boolean hit;
        public boolean missed;
        public float accuracy;

        public Target(int t, int string, int fret) {
            this.t = t;
            this.string = string;
            this.fret = fret;
        }
    }

    private static final float PX_PER_MS = 0.22f;
    private static final int WINDOW_MS = 190;

    private final Ui ui;
    private final ArrayList<Target> targets = new ArrayList<Target>();
    private float songTime = -1600f;
    private boolean running;
    private int hits;
    private int misses;
    private float accuracySum;

    public NoteHighwayActor(Ui ui) {
        this.ui = ui;
    }

    public void load(ArrayList<Target> list) {
        targets.clear();
        targets.addAll(list);
        songTime = -1600f;
        hits = 0;
        misses = 0;
        accuracySum = 0f;
        running = true;
    }

    public boolean isRunning() {
        return running;
    }

    public int hits() {
        return hits;
    }

    public int misses() {
        return misses;
    }

    public int total() {
        return targets.size();
    }

    public float accuracy() {
        return hits == 0 ? 0f : accuracySum / hits;
    }

    public float progress() {
        if (targets.isEmpty()) {
            return 1f;
        }
        return Math.min(1f, Math.max(0f, songTime / (targets.get(targets.size() - 1).t + 600f)));
    }

    /** Zgłoszenie zagranej nuty; zwraca celność 0–1 albo −1, gdy nic tu nie pasowało. */
    public float play(int string, int fret) {
        Target best = null;
        float bestDt = WINDOW_MS + 1f;
        for (Target t : targets) {
            if (t.hit || t.missed || t.string != string) {
                continue;
            }
            float dt = Math.abs(t.t - songTime);
            if (dt < bestDt) {
                bestDt = dt;
                best = t;
            }
        }
        if (best == null || bestDt > WINDOW_MS) {
            return -1f;
        }
        if (best.fret != fret) {
            best.missed = true;
            misses++;
            return 0f;
        }
        best.hit = true;
        best.accuracy = 1f - bestDt / WINDOW_MS;
        hits++;
        accuracySum += best.accuracy;
        return best.accuracy;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (!running) {
            return;
        }
        songTime += delta * 1000f;
        for (Target t : targets) {
            if (!t.hit && !t.missed && songTime - t.t > WINDOW_MS) {
                t.missed = true;
                misses++;
            }
        }
        if (!targets.isEmpty() && songTime > targets.get(targets.size() - 1).t + 700f) {
            running = false;
        }
    }

    @Override
    public void draw(Batch b, float parentAlpha) {
        float x0 = getX();
        float y0 = getY();
        float w = getWidth();
        float h = getHeight();
        float rh = h / 6f;
        float hitX = x0 + w * 0.14f;

        b.setColor(0.08f, 0.09f, 0.12f, 1f);
        b.draw(ui.white, x0, y0, w, h);
        for (int s = 0; s < 6; s++) {
            b.setColor(0.2f, 0.2f, 0.24f, 1f);
            b.draw(ui.white, x0, y0 + rh * (s + 0.5f) - 1f, w, 2f);
        }
        b.setColor(0.95f, 0.85f, 0.3f, 1f);
        b.draw(ui.white, hitX - 2f, y0, 4f, h);

        for (Target t : targets) {
            float x = hitX + (t.t - songTime) * PX_PER_MS;
            if (x < x0 - 40f || x > x0 + w + 40f) {
                continue;
            }
            float y = y0 + rh * (t.string + 0.5f);
            if (t.hit) {
                b.setColor(0.25f, 0.85f, 0.35f, 0.75f);
            } else if (t.missed) {
                b.setColor(0.8f, 0.25f, 0.25f, 0.6f);
            } else {
                b.setColor(0.35f, 0.65f, 0.95f, 1f);
            }
            b.draw(ui.white, x - 14f, y - rh * 0.34f, 28f, rh * 0.68f);
            ui.font.setColor(Color.WHITE);
            ui.font.draw(b, (t.fret == 0 ? "0" : String.valueOf(t.fret)), x - 7f, y + 10f);
        }
        for (int s = 0; s < 6; s++) {
            ui.font.setColor(0.7f, 0.7f, 0.7f, 1f);
            ui.font.draw(b, GuitarState.NAMES[s], x0 + 4f, y0 + rh * (s + 0.5f) + 9f);
        }
        ui.font.setColor(Color.WHITE);
        b.setColor(Color.WHITE);
    }
}
