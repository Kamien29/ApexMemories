package pl.apex.memories.ui;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.world.AreaId;
import pl.apex.memories.world.Michalow;
import pl.apex.memories.world.WorldArea;

/**
 * Mapa na żywo w rogu ekranu: ulice, bloki, miejsca, do których się wchodzi, twój samochód
 * i cel nawigacji. Rysowana z tych samych danych, z których zbudowany jest świat.
 */
public final class Minimap {
    private Minimap() {
    }

    private static float clampLow(float v, float lo) {
        return v < lo ? lo : v;
    }

    /** Prostokąt świata przycięty do okna mapy; zwraca false, gdy nic z niego nie widać. */
    private static boolean rect(ShapeRenderer sr, float px, float py, float size, float cx, float cz, float range,
                                float x0, float z0, float x1, float z1) {
        float sx0 = px + (x0 - cx) / range * size * 0.5f + size * 0.5f;
        float sx1 = px + (x1 - cx) / range * size * 0.5f + size * 0.5f;
        float sy0 = py - (z1 - cz) / range * size * 0.5f + size * 0.5f;
        float sy1 = py - (z0 - cz) / range * size * 0.5f + size * 0.5f;
        float a = Math.max(sx0, px);
        float b = Math.max(sy0, py);
        float c = Math.min(sx1, px + size);
        float d = Math.min(sy1, py + size);
        if (c <= a || d <= b) {
            return false;
        }
        sr.rect(a, b, c - a, d - b);
        return true;
    }

    /** Tła i kształty (ShapeRenderer w trybie Filled). */
    public static void draw(ShapeRenderer sr, GameContext ctx, float px, float py, float size, float range) {
        float cx = ctx.focusX();
        float cz = ctx.focusZ();

        sr.setColor(0.07f, 0.09f, 0.07f, 0.88f);
        sr.rect(px - 2f, py - 2f, size + 4f, size + 4f);
        sr.setColor(0.33f, 0.44f, 0.30f, 1f);
        sr.rect(px, py, size, size);

        // Rynek i ratusz w centrum Radomia.
        sr.setColor(0.66f, 0.62f, 0.54f, 1f);
        rect(sr, px, py, size, cx, cz, range, Michalow.MARKET_X - 36f, Michalow.MARKET_Z - 34f,
                Michalow.MARKET_X + 36f, Michalow.MARKET_Z + 34f);

        // park
        sr.setColor(0.26f, 0.42f, 0.26f, 1f);
        rect(sr, px, py, size, cx, cz, range, Michalow.PARK_X - 32f, Michalow.PARK_Z - 23f,
                Michalow.PARK_X + 32f, Michalow.PARK_Z + 23f);

        // ulice
        for (Michalow.Street s : Michalow.STREETS) {
            sr.setColor(s.main ? 0.40f : 0.33f, s.main ? 0.40f : 0.33f, 0.36f, 1f);
            float from = Math.min(s.from, s.to);
            float to = Math.max(s.from, s.to);
            if (s.horizontal) {
                rect(sr, px, py, size, cx, cz, range, from, s.pos - s.width / 2f, to, s.pos + s.width / 2f);
            } else {
                rect(sr, px, py, size, cx, cz, range, s.pos - s.width / 2f, from, s.pos + s.width / 2f, to);
            }
        }
        // bloki
        sr.setColor(0.52f, 0.47f, 0.42f, 1f);
        for (Michalow.Block b : Michalow.BLOCKS) {
            rect(sr, px, py, size, cx, cz, range, b.x - b.w / 2f, b.z - b.d / 2f, b.x + b.w / 2f, b.z + b.d / 2f);
        }
        // miejsca, do których się wchodzi
        sr.setColor(0.92f, 0.76f, 0.30f, 1f);
        for (int i = 0; i < WorldArea.buildingCount(); i++) {
            float[] bi = WorldArea.buildingInfo(i);
            rect(sr, px, py, size, cx, cz, range, bi[0] - bi[1] / 2f, bi[2], bi[0] + bi[1] / 2f, bi[2] + bi[3]);
        }

        // samochód
        if (ctx.state.car.mechanicReadyDay < 0 && !ctx.driving) {
            dot(sr, px, py, size, cx, cz, range, ctx.state.car.x, ctx.state.car.z, 0.9f, 0.25f, 0.2f, 4f);
        }
        // cel nawigacji
        if (ctx.state.navActive) {
            dot(sr, px, py, size, cx, cz, range, ctx.state.navX, ctx.state.navZ, 0.25f, 0.95f, 0.35f, 5f);
        }
        // gracz: trójkąt pokazujący, w którą stronę patrzysz
        float dx = ctx.player.getCamera().direction.x;
        float dz = ctx.player.getCamera().direction.z;
        float len = (float) Math.sqrt(dx * dx + dz * dz);
        if (len < 1e-4f) {
            len = 1f;
        }
        dx /= len;
        dz /= len;
        float mx = px + size * 0.5f;
        float my = py + size * 0.5f;
        sr.setColor(1f, 0.95f, 0.3f, 1f);
        sr.triangle(mx + dx * 7f, my - dz * 7f,
                mx - dx * 5f + dz * 4f, my + dz * 5f + dx * 4f,
                mx - dx * 5f - dz * 4f, my + dz * 5f - dx * 4f);
        // ramka
        sr.setColor(0.15f, 0.16f, 0.15f, 1f);
        sr.rect(px, py + size - 2f, size, 2f);
        sr.rect(px, py, size, 2f);
        sr.rect(px, py, 2f, size);
        sr.rect(px + size - 2f, py, 2f, size);
    }

    private static void dot(ShapeRenderer sr, float px, float py, float size, float cx, float cz, float range,
                            float wx, float wz, float r, float g, float b, float rad) {
        float sx = px + (wx - cx) / range * size * 0.5f + size * 0.5f;
        float sy = py - (wz - cz) / range * size * 0.5f + size * 0.5f;
        sx = MathUtils.clamp(sx, px + rad, px + size - rad);
        sy = MathUtils.clamp(sy, py + rad, py + size - rad);
        sr.setColor(r, g, b, 1f);
        sr.circle(sx, sy, rad, 10);
    }

    /** Pasek nawigacji nad mapą: dokąd i ile metrów. */
    public static void drawText(SpriteBatch batch, Ui ui, GameContext ctx, float px, float py, float size) {
        ui.font.setColor(0.85f, 0.88f, 0.82f, 1f);
        ui.font.draw(batch, Lang.pick("N", "N"), px + size / 2f - 4f, py + size - 4f);
        if (!ctx.state.navActive) {
            ui.font.setColor(1f, 1f, 1f, 1f);
            return;
        }
        float dx = ctx.state.navX - ctx.focusX();
        float dz = ctx.state.navZ - ctx.focusZ();
        int dist = Math.round((float) Math.sqrt(dx * dx + dz * dz));
        ui.font.setColor(0.45f, 0.95f, 0.5f, 1f);
        ui.font.draw(batch, "> " + ctx.state.navName + "  " + dist + " m " + arrow(ctx, dx, dz), px, py + size + ui.font.getLineHeight() + 2f);
        ui.font.setColor(1f, 1f, 1f, 1f);
    }

    /** Strzałka względem tego, w którą stronę patrzysz — żeby nie trzeba było myśleć o stronach świata. */
    private static String arrow(GameContext ctx, float dx, float dz) {
        float fx = ctx.player.getCamera().direction.x;
        float fz = ctx.player.getCamera().direction.z;
        float ang = MathUtils.atan2(dx, -dz) - MathUtils.atan2(fx, -fz);
        while (ang > MathUtils.PI) {
            ang -= MathUtils.PI2;
        }
        while (ang < -MathUtils.PI) {
            ang += MathUtils.PI2;
        }
        float deg = ang * MathUtils.radiansToDegrees;
        if (Math.abs(deg) < 25f) {
            return Lang.pick("prosto", "ahead");
        }
        if (Math.abs(deg) > 150f) {
            return Lang.pick("zawróć", "turn back");
        }
        return deg > 0f ? Lang.pick("w prawo", "to the right") : Lang.pick("w lewo", "to the left");
    }

    /** Ustawia cel nawigacji. */
    public static void navigate(GameContext ctx, String name, float x, float z) {
        ctx.state.navName = name;
        ctx.state.navX = x;
        ctx.state.navZ = z;
        ctx.state.navActive = true;
        ctx.toast(Lang.pick("Nawigacja: ", "Navigating to: ") + name);
    }

    public static void navigate(GameContext ctx, AreaId id) {
        navigate(ctx, id.label(), WorldArea.doorX(id), WorldArea.doorZ(id));
    }

    public static void stop(GameContext ctx) {
        ctx.state.navActive = false;
        ctx.state.navName = "";
    }
}
