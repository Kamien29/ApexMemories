package pl.apex.memories.guitar.mini;

import java.util.Random;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;

import pl.apex.memories.localization.Lang;
import pl.apex.memories.ui.Ui;

/**
 * Szlifowanie progów: pilnik leży na NAJWYŻSZYCH progach i tylko je zbiera. Przeciągasz go po gryfie,
 * aż wszystkie progi będą w jednej płaszczyźnie — ale każde przejście zabiera materiał, więc przesada
 * kończy się zeszlifowanymi progami i gryfem do wymiany.
 */
public class FretLevelGame extends MiniGame {
    private static final int FRETS = 12;
    /** Wysokości progów w setnych milimetra nad płaszczyzną docelową. */
    private final float[] height = new float[FRETS];
    private final float startMean;
    private float fileX = 0.3f;
    private boolean dragging;
    private float removed;
    private float work;

    public FretLevelGame(Ui ui, float fretCondition, Random rnd) {
        super(ui);
        float rough = 1f - MathUtils.clamp(fretCondition, 0f, 1f);
        float mean = 0f;
        for (int i = 0; i < FRETS; i++) {
            height[i] = 0.35f + rough * (0.25f + Math.abs((float) rnd.nextGaussian()) * 0.55f);
            mean += height[i];
        }
        startMean = mean / FRETS;
        addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                dragging = true;
                fileX = MathUtils.clamp(x / getWidth(), 0f, 1f);
                return true;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int pointer) {
                float nx = MathUtils.clamp(x / getWidth(), 0f, 1f);
                work += Math.abs(nx - fileX);
                fileX = nx;
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                dragging = false;
            }
        });
    }

    @Override
    public String instruction() {
        return Lang.pick("Przeciągaj pilnik po progach. Zbiera tylko te najwyższe — równaj, aż słupki wyrównają się do zera, "
                        + "i nie szlifuj dłużej, niż trzeba. Potem naciśnij GOTOWE.",
                "Drag the file over the frets. It only takes down the highest ones — level them to zero, "
                        + "and do not file longer than needed. Then press DONE.");
    }

    @Override
    public boolean canConfirm() {
        return true;
    }

    private int fileFrom() {
        return MathUtils.clamp(Math.round(fileX * FRETS) - 2, 0, FRETS - 1);
    }

    private int fileTo() {
        return MathUtils.clamp(fileFrom() + 3, 1, FRETS);
    }

    @Override
    public void update(float dt) {
        if (!dragging || isFinished()) {
            return;
        }
        int from = fileFrom();
        int to = fileTo();
        float plane = 0f;
        for (int i = from; i < to; i++) {
            plane = Math.max(plane, height[i]);
        }
        // pilnik dotyka tylko tego, co wystaje nad płaszczyznę jego spodu
        float cut = dt * 0.22f * (0.4f + work * 2.2f);
        work *= 0.9f;
        for (int i = from; i < to; i++) {
            if (height[i] > plane - 0.015f) {
                float d = Math.min(cut, height[i]);
                height[i] -= d;
                removed += d;
            }
        }
    }

    private float spread() {
        float min = 9f;
        float max = 0f;
        for (float h : height) {
            min = Math.min(min, h);
            max = Math.max(max, h);
        }
        return max - min;
    }

    private float meanHeight() {
        float m = 0f;
        for (float h : height) {
            m += h;
        }
        return m / FRETS;
    }

    @Override
    public void confirm() {
        float spread = spread();
        float left = meanHeight();
        float flat = MathUtils.clamp(1f - spread / 0.45f, 0f, 1f);
        float worn = left < 0.12f ? MathUtils.clamp(left / 0.12f, 0f, 1f) : 1f;
        float q = flat * (0.35f + 0.65f * worn);
        String msg;
        if (left < 0.06f) {
            msg = Lang.pick("Progi zeszlifowane do mięsa — trzeba będzie wbijać nowe.", "Frets filed down to nothing — they will need replacing.");
        } else if (spread < 0.08f) {
            msg = Lang.pick("Progi w jednej płaszczyźnie. Równo jak u lutnika.", "Frets in one plane. Level as a pro's.");
        } else if (spread < 0.2f) {
            msg = Lang.pick("Prawie równo, kilka progów jeszcze wystaje.", "Nearly level, a few frets still stand out.");
        } else {
            msg = Lang.pick("Nadal krzywo: struna będzie brzęczeć.", "Still uneven: the string will buzz.");
        }
        finish(q, msg + Lang.pick("  (nierówność " + String.format("%.2f", spread) + " mm, zebrano " + String.format("%.2f", removed) + " mm)",
                "  (unevenness " + String.format("%.2f", spread) + " mm, removed " + String.format("%.2f", removed) + " mm)"));
    }

    @Override
    public void draw(Batch b, float parentAlpha) {
        float x0 = getX();
        float y0 = getY();
        float w = getWidth();
        float h = getHeight();
        float base = y0 + h * 0.18f;
        float colW = w / FRETS;
        float scale = h * 0.5f;

        rect(b, x0, y0, w, h, 0.12f, 0.10f, 0.09f, 1f);
        rect(b, x0, base - 10f, w, 10f, 0.28f, 0.17f, 0.10f, 1f);
        // linia zero (płaszczyzna docelowa)
        rect(b, x0, base + 0.08f * scale, w, 2f, 0.3f, 0.8f, 0.4f, 0.8f);

        for (int i = 0; i < FRETS; i++) {
            float hh = height[i] * scale;
            boolean under = i >= fileFrom() && i < fileTo();
            rect(b, x0 + i * colW + colW * 0.18f, base, colW * 0.64f, Math.max(2f, hh),
                    under ? 0.95f : 0.78f, under ? 0.85f : 0.78f, under ? 0.45f : 0.74f, 1f);
            label(b, String.valueOf(i + 1), x0 + i * colW + colW * 0.3f, base - 14f, 0.7f, 0.7f, 0.65f);
        }
        // pilnik
        float fx = x0 + fileFrom() * colW;
        float fw = 3 * colW;
        float plane = 0f;
        for (int i = fileFrom(); i < fileTo(); i++) {
            plane = Math.max(plane, height[i]);
        }
        rect(b, fx, base + plane * scale, fw, h * 0.07f, 0.55f, 0.58f, 0.62f, 1f);
        rect(b, fx + fw * 0.25f, base + plane * scale + h * 0.07f, fw * 0.5f, h * 0.05f, 0.35f, 0.25f, 0.2f, 1f);

        label(b, Lang.pick("nierówność ", "unevenness ") + String.format("%.2f", spread()) + " mm"
                        + Lang.pick("   zapas progu ", "   fret left ") + String.format("%.2f", meanHeight()) + " mm",
                x0 + 8f, y0 + h - 10f, 1f, 0.9f, 0.5f);
    }
}
