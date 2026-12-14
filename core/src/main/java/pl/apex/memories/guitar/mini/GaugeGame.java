package pl.apex.memories.guitar.mini;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;

import pl.apex.memories.localization.Lang;
import pl.apex.memories.ui.Ui;

/**
 * Regulacja według przyrządu: szczelinomierz (gryf), suwmiarka (akcja, przetworniki) albo stroik (intonacja).
 * Kręcisz śrubą — przesuwasz palcem suwak u dołu — i patrzysz na wskazówkę. Bez przyrządu wskazówka
 * drga i nie ma liczb: trzeba na wyczucie. Przy intonacji można szarpnąć strunę i posłuchać.
 */
public class GaugeGame extends MiniGame {
    private final String name;
    private final String unit;
    private final float min;
    private final float max;
    private final float target;
    private final float tolerance;
    private final float noise;
    private final boolean showNumbers;
    private final Runnable onPlay;
    private float value;
    private float jitter;
    private float t;
    private int turns;

    public GaugeGame(Ui ui, String name, String unit, float min, float max, float start, float target,
                     float tolerance, boolean hasTool, Runnable onPlay) {
        super(ui);
        this.name = name;
        this.unit = unit;
        this.min = min;
        this.max = max;
        this.value = start;
        this.target = target;
        this.tolerance = tolerance;
        this.showNumbers = hasTool;
        this.noise = hasTool ? 0.04f : 0.42f;
        this.onPlay = onPlay;
        addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                if (onPlay != null && y > getHeight() * 0.72f && x > getWidth() * 0.72f) {
                    onPlay.run();
                    return true;
                }
                if (y < getHeight() * 0.28f) {
                    set(x);
                }
                return true;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int pointer) {
                if (y < getHeight() * 0.42f) {
                    set(x);
                }
            }
        });
    }

    private void set(float x) {
        float rel = MathUtils.clamp((x - getWidth() * 0.08f) / (getWidth() * 0.84f), 0f, 1f);
        float nv = min + rel * (max - min);
        if (Math.abs(nv - value) > (max - min) * 0.004f) {
            turns++;
        }
        value = nv;
    }

    @Override
    public String instruction() {
        return Lang.pick("Przesuwaj suwak u dołu (to śruba regulacyjna) i patrz na wskazówkę: ma stanąć na zerze. "
                        + name + ". " + (showNumbers ? "Masz przyrząd, więc widzisz liczby." : "Bez przyrządu wskazówka drga — rób na wyczucie.")
                        + (onPlay != null ? " Prawy dolny róg: szarpnij strunę." : "") + " Potem GOTOWE.",
                "Drag the slider at the bottom (that is the adjustment screw) and watch the needle: it must sit at zero. "
                        + name + ". " + (showNumbers ? "You have the tool, so you can read numbers." : "Without the tool the needle wavers — go by feel.")
                        + (onPlay != null ? " Bottom right: pluck the string." : "") + " Then DONE.");
    }

    @Override
    public boolean canConfirm() {
        return true;
    }

    @Override
    public void update(float dt) {
        t += dt;
        jitter = MathUtils.sin(t * 7.3f) * 0.5f + MathUtils.sin(t * 3.1f) * 0.5f;
    }

    public float value() {
        return value;
    }

    @Override
    public void confirm() {
        float err = Math.abs(value - target);
        float q = MathUtils.clamp(1f - err / (tolerance * 3f), 0f, 1f);
        String msg;
        if (err <= tolerance) {
            msg = Lang.pick("Ustawione w punkt.", "Set spot on.");
        } else if (err <= tolerance * 2f) {
            msg = Lang.pick("Blisko, da się grać.", "Close enough to play.");
        } else {
            msg = Lang.pick("Daleko od normy — będzie to słychać.", "Far off — you will hear it.");
        }
        finish(q, msg + (showNumbers ? "  " + String.format("%.2f", value) + " " + unit : ""));
    }

    @Override
    public void draw(Batch b, float parentAlpha) {
        float x0 = getX();
        float y0 = getY();
        float w = getWidth();
        float h = getHeight();
        rect(b, x0, y0, w, h, 0.10f, 0.11f, 0.13f, 1f);

        // tarcza
        float cx = x0 + w * 0.5f;
        float cy = y0 + h * 0.58f;
        float r = Math.min(w, h) * 0.3f;
        rect(b, cx - r, cy - r * 0.12f, r * 2f, r * 0.12f, 0.18f, 0.2f, 0.22f, 1f);
        rect(b, cx - r * 0.1f, cy - r * 0.12f, r * 0.2f, r * 0.14f, 0.2f, 0.7f, 0.3f, 1f);
        float shown = (value - target) / Math.max(1e-4f, (max - min) * 0.5f);
        shown += jitter * noise * 0.35f;
        shown = MathUtils.clamp(shown, -1f, 1f);
        float ang = 90f - shown * 70f;
        for (int i = 0; i < 24; i++) {
            float tt = i / 23f;
            rect(b, cx + MathUtils.cosDeg(ang) * r * tt - 3f, cy + MathUtils.sinDeg(ang) * r * tt - 3f, 6f, 6f,
                    Math.abs(shown) < 0.08f ? 0.3f : 0.95f, Math.abs(shown) < 0.08f ? 0.9f : 0.6f, 0.3f, 1f);
        }
        for (int i = -3; i <= 3; i++) {
            float a = 90f - i * 23f;
            rect(b, cx + MathUtils.cosDeg(a) * r * 1.06f - 2f, cy + MathUtils.sinDeg(a) * r * 1.06f - 2f, 4f, 10f, 0.6f, 0.6f, 0.6f, 1f);
        }

        // suwak = śruba
        float sy = y0 + h * 0.12f;
        rect(b, x0 + w * 0.08f, sy, w * 0.84f, 8f, 0.25f, 0.25f, 0.28f, 1f);
        float rel = (value - min) / (max - min);
        rect(b, x0 + w * 0.08f + rel * w * 0.84f - 16f, sy - 14f, 32f, 36f, 0.8f, 0.76f, 0.5f, 1f);
        label(b, name, x0 + w * 0.08f, y0 + h * 0.06f, 0.85f, 0.85f, 0.8f);

        if (onPlay != null) {
            rect(b, x0 + w * 0.74f, y0 + h * 0.74f, w * 0.22f, h * 0.18f, 0.25f, 0.35f, 0.5f, 1f);
            label(b, Lang.pick("szarpnij", "pluck"), x0 + w * 0.78f, y0 + h * 0.84f, 1f, 1f, 1f);
        }
        if (showNumbers) {
            label(b, String.format("%.2f", value) + " " + unit, cx - 40f, y0 + h - 12f, 1f, 0.9f, 0.5f);
        } else {
            label(b, Lang.pick("bez przyrządu: na wyczucie", "no tool: by feel"), cx - 100f, y0 + h - 12f, 1f, 0.75f, 0.4f);
        }
    }
}
