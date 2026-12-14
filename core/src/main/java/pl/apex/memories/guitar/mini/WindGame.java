package pl.apex.memories.guitar.mini;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;

import pl.apex.memories.localization.Lang;
import pl.apex.memories.ui.Ui;

/**
 * Zakładanie struny tak, jak się to robi naprawdę: przewlekasz, nawijasz na klucz i KRĘCISZ,
 * aż struna dojdzie do stroju. Pierwszy obrót tylko wybiera luz, potem dźwięk zaczyna rosnąć.
 * Dwa–trzy zwoje trzymają najlepiej. Struna pęka dopiero, gdy przeciągniesz ją o kilka półtonów
 * ponad strój — nie od tego, że kręcisz szybko.
 *
 * Kręcić można na dwa sposoby: palcem po okręgu albo przyciskiem (ćwierć obrotu na dotknięcie),
 * żeby nie była to próba zręczności.
 */
public class WindGame extends MiniGame {
    private static final float SLACK = 0.8f;
    private static final float CENTS_PER_TURN = 560f;
    private static final float SNAP_CENTS = 700f;

    private final float skill;
    private float angle;
    private float wound;
    private boolean dragging;
    private float lastAngle;
    private boolean snapped;
    private float flash;

    public WindGame(Ui ui, float lutherySkill) {
        super(ui);
        this.skill = MathUtils.clamp(lutherySkill / 100f, 0f, 1f);
        addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                if (isFinished()) {
                    return false;
                }
                if (onButton(x, y)) {
                    turn(90f);
                    return true;
                }
                if (onLoosen(x, y)) {
                    turn(-90f);
                    return true;
                }
                dragging = true;
                lastAngle = angleAt(x, y);
                return true;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int pointer) {
                if (!dragging || isFinished()) {
                    return;
                }
                float a = angleAt(x, y);
                float d = a - lastAngle;
                while (d > 180f) {
                    d -= 360f;
                }
                while (d < -180f) {
                    d += 360f;
                }
                lastAngle = a;
                turn(d);
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                dragging = false;
            }
        });
    }

    private boolean onButton(float x, float y) {
        return x > getWidth() * 0.70f && y < getHeight() * 0.34f;
    }

    private boolean onLoosen(float x, float y) {
        return x < getWidth() * 0.30f && y < getHeight() * 0.34f;
    }

    private float angleAt(float x, float y) {
        return MathUtils.atan2(y - getHeight() * 0.55f, x - getWidth() * 0.5f) * MathUtils.radiansToDegrees;
    }

    private void turn(float degrees) {
        angle += degrees;
        wound = Math.max(0f, wound + degrees / 360f);
        flash = 0.25f;
        if (!snapped && cents() > SNAP_CENTS + skill * 120f) {
            snapped = true;
            finish(0.05f, Lang.pick("Trzask — przeciągnięta struna pękła przy kluczu. Idzie następna z kompletu.",
                    "Snap — the over-tightened string broke at the post. Next one from the set."));
        }
    }

    /** Wynik: na ilu centach od stroju skończyłeś. */
    public float resultCents() {
        return cents();
    }

    /** Ile centów od stroju: na początku struna wisi luźno, potem dźwięk rośnie z każdym obrotem. */
    private float cents() {
        return -1200f + Math.max(0f, wound - SLACK) * CENTS_PER_TURN;
    }

    @Override
    public String instruction() {
        return Lang.pick("Przewlecz strunę i kręć kluczem: palcem po okręgu albo przyciskiem KRĘĆ (ćwierć obrotu). "
                        + "Pierwszy obrót wybiera luz. Doprowadź wskazówkę do zera i zostaw 2–3 zwoje. Potem GOTOWE.",
                "Thread the string and turn the peg: drag your finger in a circle or tap WIND (a quarter turn). "
                        + "The first turn takes up the slack. Bring the needle to zero with 2-3 wraps. Then DONE.");
    }

    @Override
    public boolean canConfirm() {
        return true;
    }

    @Override
    public void update(float dt) {
        flash = Math.max(0f, flash - dt * 3f);
    }

    @Override
    public void confirm() {
        if (snapped) {
            return;
        }
        float c = cents();
        float wrapQ;
        if (wound < 1.4f) {
            wrapQ = 0.45f;
        } else if (wound <= 3.6f) {
            wrapQ = 1f;
        } else if (wound <= 4.6f) {
            wrapQ = 0.8f;
        } else {
            wrapQ = 0.58f;
        }
        float tuneQ = MathUtils.clamp(1f - Math.abs(c) / 500f, 0.25f, 1f);
        float q = wrapQ * (0.5f + 0.5f * tuneQ);
        String msg;
        if (c < -400f) {
            msg = Lang.pick("Struna wisi luźno — trzeba było dokręcić do stroju.", "The string is still slack — it needed winding up to pitch.");
        } else if (wound < 1.4f) {
            msg = Lang.pick("Mało zwojów na kluczu: struna będzie się zsuwać i opadać ze stroju.",
                    "Too few wraps on the post: the string will slip and go flat.");
        } else if (wound > 4.6f) {
            msg = Lang.pick("Kłębek zwojów. Trzyma, ale stroi się kapryśnie.", "A bird's nest of wraps. It holds, but tuning is fussy.");
        } else if (Math.abs(c) < 120f) {
            msg = Lang.pick("Struna założona porządnie: ", "String fitted properly: ") + String.format("%.1f", wound)
                    + Lang.pick(" zwoja, prosto w strój.", " wraps, right at pitch.");
        } else {
            msg = Lang.pick("Dobrze założona, zostaje dostroić.", "Fitted well, just needs fine tuning.");
        }
        finish(q, msg);
    }

    @Override
    public void draw(Batch b, float parentAlpha) {
        float x0 = getX();
        float y0 = getY();
        float w = getWidth();
        float h = getHeight();
        float cx = x0 + w * 0.5f;
        float cy = y0 + h * 0.55f;
        float r = Math.min(w, h) * 0.22f;
        float c = cents();

        rect(b, x0, y0, w, h, 0.10f, 0.09f, 0.08f, 1f);
        // główka gryfu
        rect(b, x0 + w * 0.12f, y0 + h * 0.40f, w * 0.76f, h * 0.30f, 0.26f, 0.15f, 0.09f, 1f);
        // struna: im bliżej stroju, tym bardziej napięta i cieńsza
        float tight = MathUtils.clamp((c + 1200f) / 1200f, 0f, 1.4f);
        float sag = (1f - Math.min(1f, tight)) * 10f;
        for (int i = 0; i < 16; i++) {
            float t = i / 15f;
            float sx = x0 + w * 0.12f + (cx - (x0 + w * 0.12f)) * t;
            float arc = MathUtils.sin(t * MathUtils.PI) * sag;
            rect(b, sx, cy - 1.5f - arc, (cx - (x0 + w * 0.12f)) / 16f + 1f, 3f + (1f - Math.min(1f, tight)) * 2f,
                    0.82f, 0.80f, 0.70f, 1f);
        }
        // klucz
        rect(b, cx - r * 0.20f, cy - r * 0.20f, r * 0.40f, r * 0.40f, 0.72f, 0.74f, 0.78f, 1f);
        float ax = cx + MathUtils.cosDeg(angle) * r;
        float ay = cy + MathUtils.sinDeg(angle) * r;
        for (int i = 0; i < 9; i++) {
            float t = i / 8f;
            rect(b, cx + (ax - cx) * t - 4f, cy + (ay - cy) * t - 4f, 8f, 8f, 0.70f, 0.72f, 0.76f, 1f);
        }
        rect(b, ax - 13f, ay - 13f, 26f, 26f, 0.86f + flash, 0.86f, 0.90f, 1f);
        // zwoje
        int wraps = (int) Math.min(9f, wound);
        for (int i = 0; i < wraps; i++) {
            rect(b, cx - r * 0.22f - i * 2f, cy - r * 0.24f - i * 1.6f, r * 0.44f + i * 4f, 3f, 0.86f, 0.80f, 0.58f, 0.95f);
        }

        // stroik: wskazówka pokazuje, ile brakuje do stroju
        float gw = w * 0.56f;
        float gx = x0 + (w - gw) / 2f;
        float gy = y0 + h * 0.82f;
        rect(b, gx, gy, gw, 14f, 0.18f, 0.18f, 0.20f, 1f);
        rect(b, gx + gw * 0.46f, gy - 3f, gw * 0.08f, 20f, 0.2f, 0.7f, 0.3f, 0.85f);
        float pos = MathUtils.clamp((c + 1200f) / 1900f, 0f, 1f);
        rect(b, gx + gw * pos - 3f, gy - 6f, 6f, 26f, c > SNAP_CENTS * 0.6f ? 0.95f : 0.9f,
                Math.abs(c) < 120f ? 0.9f : 0.5f, 0.3f, 1f);
        label(b, Lang.pick("luźno", "slack"), gx - 4f, gy - 8f, 0.7f, 0.7f, 0.7f);
        label(b, Lang.pick("strój", "pitch"), gx + gw * 0.44f, gy + 30f, 0.4f, 0.9f, 0.4f);
        label(b, Lang.pick("za mocno", "too tight"), gx + gw - 40f, gy - 8f, 0.9f, 0.5f, 0.4f);

        // przyciski
        rect(b, x0 + w * 0.70f, y0 + h * 0.06f, w * 0.26f, h * 0.22f, 0.26f, 0.42f, 0.28f, 1f);
        label(b, Lang.pick("KRĘĆ >", "WIND >"), x0 + w * 0.76f, y0 + h * 0.19f, 1f, 1f, 1f);
        rect(b, x0 + w * 0.04f, y0 + h * 0.06f, w * 0.24f, h * 0.22f, 0.34f, 0.28f, 0.26f, 1f);
        label(b, Lang.pick("< POPUŚĆ", "< LOOSEN"), x0 + w * 0.06f, y0 + h * 0.19f, 1f, 1f, 1f);

        label(b, Lang.pick("zwoje: ", "wraps: ") + String.format("%.1f", wound)
                        + (Math.abs(c) < 120f ? Lang.pick("   w stroju", "   at pitch")
                        : (c < 0f ? Lang.pick("   brakuje ", "   flat by ") + Math.round(-c) + " ct"
                        : Lang.pick("   za wysoko o ", "   sharp by ") + Math.round(c) + " ct")),
                x0 + 10f, y0 + h - 8f, 1f, 0.9f, 0.5f);
    }
}
