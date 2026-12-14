package pl.apex.memories.guitar.mini;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;

import pl.apex.memories.localization.Lang;
import pl.apex.memories.ui.Ui;

/**
 * Lutowanie: grot dociskasz palcem do punktu lutowniczego. Punkt się nagrzewa — za zimny lut jest matowy
 * i odpada, za gorący spala ścieżkę. Puszczasz dokładnie wtedy, gdy cyna „siada”: w zielonym okienku.
 */
public class SolderGame extends MiniGame {
    private final float skill;
    private boolean pressing;
    private float temp;
    private float flow;
    private float burn;
    private float holdTime;
    private boolean touchedJoint;

    public SolderGame(Ui ui, float electronicsSkill) {
        super(ui);
        this.skill = MathUtils.clamp(electronicsSkill / 100f, 0f, 1f);
        addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                if (onJoint(x, y)) {
                    pressing = true;
                    touchedJoint = true;
                }
                return true;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int pointer) {
                pressing = onJoint(x, y);
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                if (pressing) {
                    pressing = false;
                    release();
                }
            }
        });
    }

    private boolean onJoint(float x, float y) {
        float cx = getWidth() * 0.5f;
        float cy = getHeight() * 0.45f;
        float r = Math.min(getWidth(), getHeight()) * 0.22f;
        float dx = x - cx;
        float dy = y - cy;
        return dx * dx + dy * dy < r * r;
    }

    @Override
    public String instruction() {
        return Lang.pick("Przytrzymaj palec na punkcie lutowniczym. Cyna płynie, gdy wskaźnik wejdzie w zielone pole — "
                        + "wtedy puść. Za krótko = zimny lut, za długo = spalona ścieżka.",
                "Hold your finger on the joint. The solder flows when the gauge enters the green band — "
                        + "release then. Too short = cold joint, too long = burnt pad.");
    }

    @Override
    public void update(float dt) {
        if (isFinished()) {
            return;
        }
        if (pressing) {
            holdTime += dt;
            temp = Math.min(1.35f, temp + dt * 0.42f);
        } else {
            temp = Math.max(0f, temp - dt * 0.55f);
        }
        float lo = 0.60f - 0.06f * skill;
        float hi = 0.92f + 0.05f * skill;
        if (temp >= lo && temp <= hi) {
            flow = Math.min(1f, flow + dt * 1.4f);
        }
        if (temp > hi) {
            burn = Math.min(1f, burn + dt * (temp - hi) * 2.6f);
        }
    }

    private void release() {
        float q;
        String msg;
        if (holdTime < 0.5f || flow < 0.25f) {
            q = 0.25f;
            msg = Lang.pick("Zimny lut: matowa kulka, która odpadnie przy pierwszym szarpnięciu kabla.",
                    "Cold joint: a dull blob that will fall off at the first tug of the cable.");
        } else if (burn > 0.55f) {
            q = 0.28f;
            msg = Lang.pick("Spalona ścieżka i zwęglona kalafonia.", "Burnt pad and charred rosin.");
        } else if (burn > 0.2f) {
            q = 0.6f;
            msg = Lang.pick("Przegrzane, ale trzyma.", "Overheated, but it holds.");
        } else if (flow > 0.8f) {
            q = 0.96f;
            msg = Lang.pick("Lut błyszczy i ładnie oblewa nóżkę. Tak to ma wyglądać.", "The joint is shiny and wets the lead nicely. That is how it should look.");
        } else {
            q = 0.75f;
            msg = Lang.pick("Dobry lut, choć cyna mogła lepiej rozpłynąć się.", "A good joint, though the solder could have flowed more.");
        }
        finish(q, msg);
    }

    @Override
    public void draw(Batch b, float parentAlpha) {
        float x0 = getX();
        float y0 = getY();
        float w = getWidth();
        float h = getHeight();
        rect(b, x0, y0, w, h, 0.09f, 0.11f, 0.10f, 1f);
        // płytka i ścieżki
        rect(b, x0 + w * 0.18f, y0 + h * 0.22f, w * 0.64f, h * 0.46f, 0.13f, 0.32f, 0.17f, 1f);
        rect(b, x0 + w * 0.22f, y0 + h * 0.44f, w * 0.26f, 6f, 0.75f, 0.6f, 0.25f, 1f);
        rect(b, x0 + w * 0.52f, y0 + h * 0.44f, w * 0.26f, 6f, 0.75f, 0.6f, 0.25f, 1f);
        // punkt lutowniczy
        float cx = x0 + w * 0.5f;
        float cy = y0 + h * 0.45f;
        float r = Math.min(w, h) * 0.22f;
        float heat = MathUtils.clamp(temp, 0f, 1.2f);
        rect(b, cx - r, cy - r, r * 2f, r * 2f, 0.55f + 0.45f * heat, 0.5f + 0.2f * heat - 0.3f * burn, 0.5f - 0.35f * heat, 1f);
        if (flow > 0f) {
            float fr = r * (0.4f + 0.5f * flow);
            rect(b, cx - fr, cy - fr, fr * 2f, fr * 2f, 0.85f, 0.85f, 0.9f, 0.8f);
        }
        if (pressing) {
            rect(b, cx - 6f, cy, 12f, h * 0.4f, 0.8f, 0.3f, 0.2f, 1f);
        }
        // wskaźnik temperatury z zielonym okienkiem
        float gx = x0 + w * 0.08f;
        float gw = w * 0.07f;
        float gh = h * 0.62f;
        float gy = y0 + h * 0.2f;
        rect(b, gx, gy, gw, gh, 0.2f, 0.2f, 0.22f, 1f);
        float lo = 0.60f - 0.06f * skill;
        float hi = 0.92f + 0.05f * skill;
        rect(b, gx, gy + gh * lo / 1.35f, gw, gh * (hi - lo) / 1.35f, 0.2f, 0.75f, 0.3f, 0.85f);
        rect(b, gx, gy, gw, gh * Math.min(1f, temp / 1.35f), 0.95f, 0.45f, 0.2f, 0.75f);
        label(b, Lang.pick("temp.", "temp"), gx - 4f, gy - 8f, 0.8f, 0.8f, 0.8f);

        label(b, Lang.pick("cyna: ", "flow: ") + Math.round(flow * 100) + "%"
                        + Lang.pick("   przegrzanie: ", "   burn: ") + Math.round(burn * 100) + "%",
                x0 + w * 0.2f, y0 + h - 10f, 1f, 0.9f, 0.5f);
        if (!touchedJoint) {
            label(b, Lang.pick("dotknij punktu lutowniczego", "touch the joint"), cx - 90f, cy - r - 20f, 0.9f, 0.9f, 0.4f);
        }
    }
}
