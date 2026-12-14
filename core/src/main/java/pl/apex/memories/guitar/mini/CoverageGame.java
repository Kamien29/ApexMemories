package pl.apex.memories.guitar.mini;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;

import pl.apex.memories.localization.Lang;
import pl.apex.memories.ui.Ui;

/**
 * Praca po całej powierzchni korpusu: lakierowanie z puszki, polerowanie pastą albo szlifowanie papierem.
 * Prowadzisz palcem po korpusie równym ruchem — za szybko zostają gołe miejsca, za długo w jednym punkcie
 * robi się zaciek. Liczy się równomierność, nie czas.
 */
public class CoverageGame extends MiniGame {
    public enum Kind { PAINT, POLISH, SAND }

    private static final int COLS = 14;
    private static final int ROWS = 8;

    private final Kind kind;
    private final int colorRgb;
    private final float[][] cover = new float[COLS][ROWS];
    private float drips;
    private float px = -1f;
    private float py = -1f;
    private boolean down;
    private float travel;

    public CoverageGame(Ui ui, Kind kind, int colorRgb) {
        super(ui);
        this.kind = kind;
        this.colorRgb = colorRgb;
        addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                down = true;
                px = x;
                py = y;
                return true;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int pointer) {
                travel += Math.abs(x - px) + Math.abs(y - py);
                px = x;
                py = y;
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                down = false;
            }
        });
    }

    @Override
    public String instruction() {
        switch (kind) {
            case PAINT:
                return Lang.pick("Prowadź puszkę po korpusie równym, ciągłym ruchem — tak, aby cała powierzchnia była pokryta "
                                + "bez zacieków. Stanie w jednym miejscu robi zaciek. Potem GOTOWE.",
                        "Move the can across the body in an even, continuous sweep — the whole surface covered, no runs. "
                                + "Stopping in one spot makes a run. Then DONE.");
            case POLISH:
                return Lang.pick("Rozprowadź pastę po całym korpusie kolistym ruchem. Pasta musi dojść wszędzie. Potem GOTOWE.",
                        "Work the paste over the whole body in circles. It must reach everywhere. Then DONE.");
            default:
                return Lang.pick("Szlifuj papierem całą powierzchnię, równo. Zbyt długo w jednym miejscu wyrabia zagłębienie. Potem GOTOWE.",
                        "Sand the whole surface evenly. Too long in one spot digs a hollow. Then DONE.");
        }
    }

    @Override
    public boolean canConfirm() {
        return true;
    }

    private float cellW() {
        return getWidth() * 0.84f / COLS;
    }

    private float cellH() {
        return getHeight() * 0.62f / ROWS;
    }

    @Override
    public void update(float dt) {
        if (isFinished() || !down) {
            travel *= 0.8f;
            return;
        }
        float ox = getWidth() * 0.08f;
        float oy = getHeight() * 0.18f;
        float cw = cellW();
        float ch = cellH();
        float radius = Math.max(cw, ch) * 1.35f;
        boolean moving = travel > 1.2f;
        travel *= 0.72f;
        for (int i = 0; i < COLS; i++) {
            for (int j = 0; j < ROWS; j++) {
                float cx = ox + (i + 0.5f) * cw;
                float cy = oy + (j + 0.5f) * ch;
                float d = (float) Math.sqrt((cx - px) * (cx - px) + (cy - py) * (cy - py));
                if (d < radius) {
                    float f = 1f - d / radius;
                    cover[i][j] += dt * f * 1.5f;
                    if (cover[i][j] > 1.65f && !moving) {
                        drips += dt * 0.9f;
                    }
                }
            }
        }
    }

    private float mean() {
        float m = 0f;
        for (int i = 0; i < COLS; i++) {
            for (int j = 0; j < ROWS; j++) {
                m += Math.min(1.6f, cover[i][j]);
            }
        }
        return m / (COLS * ROWS);
    }

    private float bare() {
        int n = 0;
        for (int i = 0; i < COLS; i++) {
            for (int j = 0; j < ROWS; j++) {
                if (cover[i][j] < 0.55f) {
                    n++;
                }
            }
        }
        return n / (float) (COLS * ROWS);
    }

    @Override
    public void confirm() {
        float bare = bare();
        float mean = mean();
        float even = MathUtils.clamp(1f - bare * 2.4f, 0f, 1f);
        float thickness = MathUtils.clamp(mean / 0.95f, 0f, 1f);
        float q = even * (0.45f + 0.55f * thickness) * MathUtils.clamp(1f - drips * 0.6f, 0.15f, 1f);
        String msg;
        if (bare > 0.3f) {
            msg = Lang.pick("Zostały gołe miejsca.", "Bare patches left.");
        } else if (drips > 0.8f) {
            msg = Lang.pick("Zacieki — trzeba będzie przeszlifować.", "Runs — it will need sanding back.");
        } else if (even > 0.9f && drips < 0.2f) {
            msg = Lang.pick("Równa, gładka powierzchnia. Ładna robota.", "An even, smooth surface. Nice work.");
        } else {
            msg = Lang.pick("Da się, choć miejscami nierówno.", "Acceptable, though uneven in places.");
        }
        finish(q, msg + Lang.pick("  (pokrycie " + Math.round((1f - bare) * 100) + "%, zacieki " + Math.round(drips * 100) + ")",
                "  (coverage " + Math.round((1f - bare) * 100) + "%, runs " + Math.round(drips * 100) + ")"));
    }

    @Override
    public void draw(Batch b, float parentAlpha) {
        float x0 = getX();
        float y0 = getY();
        float w = getWidth();
        float h = getHeight();
        rect(b, x0, y0, w, h, 0.09f, 0.09f, 0.11f, 1f);
        float ox = x0 + w * 0.08f;
        float oy = y0 + h * 0.18f;
        float cw = cellW();
        float ch = cellH();
        float cr = ((colorRgb >> 16) & 255) / 255f;
        float cg = ((colorRgb >> 8) & 255) / 255f;
        float cb = (colorRgb & 255) / 255f;

        for (int i = 0; i < COLS; i++) {
            for (int j = 0; j < ROWS; j++) {
                float c = Math.min(1.6f, cover[i][j]);
                float base = 0.30f;
                float f = Math.min(1f, c);
                float r;
                float g;
                float bl;
                if (kind == Kind.PAINT) {
                    r = base * (1f - f) + cr * f;
                    g = base * 0.8f * (1f - f) + cg * f;
                    bl = base * 0.6f * (1f - f) + cb * f;
                } else if (kind == Kind.POLISH) {
                    r = 0.35f + 0.6f * f;
                    g = 0.33f + 0.6f * f;
                    bl = 0.32f + 0.62f * f;
                } else {
                    r = 0.55f - 0.2f * f;
                    g = 0.45f - 0.1f * f;
                    bl = 0.3f;
                }
                if (c > 1.3f) {
                    r = Math.min(1f, r + 0.2f);
                    bl = Math.max(0f, bl - 0.1f);
                }
                rect(b, ox + i * cw, oy + j * ch, cw - 1f, ch - 1f, r, g, bl, 1f);
            }
        }
        if (down && px >= 0f) {
            float radius = Math.max(cw, ch) * 1.35f;
            rect(b, x0 + px - radius, y0 + py - 2f, radius * 2f, 4f, 1f, 1f, 1f, 0.25f);
            rect(b, x0 + px - 2f, y0 + py - radius, 4f, radius * 2f, 1f, 1f, 1f, 0.25f);
        }
        label(b, Lang.pick("pokrycie ", "coverage ") + Math.round((1f - bare()) * 100) + "%"
                        + Lang.pick("   zacieki ", "   runs ") + Math.round(drips * 100),
                ox, y0 + h - 12f, 1f, 0.9f, 0.5f);
    }
}
