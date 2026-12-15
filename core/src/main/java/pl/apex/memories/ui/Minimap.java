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
    private static final float[] POLY_A = new float[32];
    private static final float[] POLY_B = new float[32];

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

    /** Clipping jednego boku wielokąta do granicy minimapy (Sutherland–Hodgman). */
    private static int clipEdge(float[] input, int count, float[] output, int axis,
                                float boundary, boolean keepGreater) {
        if (count == 0) return 0;
        int out = 0;
        int previous = count - 1;
        float px = input[previous * 2];
        float py = input[previous * 2 + 1];
        float pv = axis == 0 ? px : py;
        boolean pInside = keepGreater ? pv >= boundary : pv <= boundary;
        for (int i = 0; i < count; i++) {
            float x = input[i * 2];
            float y = input[i * 2 + 1];
            float value = axis == 0 ? x : y;
            boolean inside = keepGreater ? value >= boundary : value <= boundary;
            if (inside != pInside) {
                float cv = value;
                float t = (boundary - pv) / (cv - pv);
                output[out * 2] = px + (x - px) * t;
                output[out * 2 + 1] = py + (y - py) * t;
                out++;
            }
            if (inside) {
                output[out * 2] = x;
                output[out * 2 + 1] = y;
                out++;
            }
            px = x;
            py = y;
            pv = value;
            pInside = inside;
        }
        return out;
    }

    /** Odbiorca trójkątów; pozwala przetestować triangulację bez kontekstu OpenGL. */
    interface TriangleSink {
        void triangle(float x1, float y1, float x2, float y2, float x3, float y3);
    }

    /** Dzieli wypukły wielokąt na wachlarz trójkątów od pierwszego wierzchołka; dla count < 3 nic nie robi. */
    static int fanTriangles(float[] pts, int count, TriangleSink sink) {
        if (count < 3) {
            return 0;
        }
        float x0 = pts[0];
        float y0 = pts[1];
        for (int i = 1; i < count - 1; i++) {
            sink.triangle(x0, y0, pts[i * 2], pts[i * 2 + 1], pts[i * 2 + 2], pts[i * 2 + 3]);
        }
        return count - 2;
    }

    /** Wypełnia wypukły wielokąt w trybie Filled. */
    private static void fillConvex(final ShapeRenderer sr, float[] pts, int count) {
        fanTriangles(pts, count, new TriangleSink() {
            @Override
            public void triangle(float x1, float y1, float x2, float y2, float x3, float y3) {
                sr.triangle(x1, y1, x2, y2, x3, y3);
            }
        });
    }

    /** Rysuje obrócony wielokąt, ale nie pozwala mu wyjść poza kwadrat minimapy. */
    private static void polygonRect(ShapeRenderer sr, float cx, float cy, float width, float height,
                                    float angleDeg, float clipX, float clipY, float clipSize) {
        float rad = angleDeg * MathUtils.degreesToRadians;
        float c = MathUtils.cos(rad);
        float sn = MathUtils.sin(rad);
        float hx = width * 0.5f;
        float hy = height * 0.5f;
        float[] lx = {-hx, hx, hx, -hx};
        float[] ly = {-hy, -hy, hy, hy};
        for (int i = 0; i < 4; i++) {
            POLY_A[i * 2] = cx + lx[i] * c - ly[i] * sn;
            POLY_A[i * 2 + 1] = cy + lx[i] * sn + ly[i] * c;
        }
        int count = 4;
        count = clipEdge(POLY_A, count, POLY_B, 0, clipX, true);
        count = clipEdge(POLY_B, count, POLY_A, 0, clipX + clipSize, false);
        count = clipEdge(POLY_A, count, POLY_B, 1, clipY, true);
        count = clipEdge(POLY_B, count, POLY_A, 1, clipY + clipSize, false);
        // ShapeRenderer.polygon() działa tylko w trybie Line, a minimapa rysuje w Filled
        // (to był powód crasha IllegalStateException). Przycięty wielokąt jest wypukły,
        // więc wystarczy wachlarz trójkątów od pierwszego wierzchołka.
        fillConvex(sr, POLY_A, count);
    }

    /** Obracany prostokąt z rzutu budynku lub skweru. */
    private static void rotatedRect(ShapeRenderer sr, float px, float py, float size, float cx, float cz,
                                    float range, float wx, float wz, float w, float d, float yawDeg) {
        float sx = px + (wx - cx) / range * size * 0.5f + size * 0.5f;
        float sy = py - (wz - cz) / range * size * 0.5f + size * 0.5f;
        float sw = w / range * size * 0.5f;
        float sh = d / range * size * 0.5f;
        polygonRect(sr, sx, sy, sw, sh, -yawDeg, px, py, size);
    }

    /** Odcinek drogi wewnętrznej rysowany z tym samym kątem co na świecie 3D. */
    private static void roadSegment(ShapeRenderer sr, float px, float py, float size, float cx, float cz,
                                    float range, Michalow.RoadSegment road) {
        float x1 = px + (road.x1 - cx) / range * size * 0.5f + size * 0.5f;
        float y1 = py - (road.z1 - cz) / range * size * 0.5f + size * 0.5f;
        float x2 = px + (road.x2 - cx) / range * size * 0.5f + size * 0.5f;
        float y2 = py - (road.z2 - cz) / range * size * 0.5f + size * 0.5f;
        float dx = x2 - x1;
        float dy = y2 - y1;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        float width = road.width / range * size * 0.5f;
        polygonRect(sr, (x1 + x2) * 0.5f, (y1 + y2) * 0.5f,
                length, width, (float) Math.atan2(dy, dx) * MathUtils.radiansToDegrees, px, py, size);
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

        // Trawniki i parkingi między blokami.
        sr.setColor(0.48f, 0.64f, 0.39f, 1f);
        for (Michalow.GreenPatch patch : Michalow.GREEN_PATCHES) {
            rotatedRect(sr, px, py, size, cx, cz, range, patch.x, patch.z, patch.w, patch.d, patch.yawDeg);
        }
        sr.setColor(0.45f, 0.46f, 0.43f, 1f);
        for (Michalow.ParkingLot lot : Michalow.PARKING_LOTS) {
            rotatedRect(sr, px, py, size, cx, cz, range, lot.x, lot.z, lot.w, lot.d, lot.yawDeg);
        }

        // Pływalnia MOSiR Delfin i targowisko na osiedlu.
        sr.setColor(0.43f, 0.58f, 0.66f, 1f);
        rect(sr, px, py, size, cx, cz, range,
                Michalow.POOL_X - 20f, Michalow.POOL_Z - 12f,
                Michalow.POOL_X + 20f, Michalow.POOL_Z + 12f);
        sr.setColor(0.72f, 0.60f, 0.42f, 1f);
        rect(sr, px, py, size, cx, cz, range,
                Michalow.TARGOWISKO_X - 22f, Michalow.TARGOWISKO_Z - 14f,
                Michalow.TARGOWISKO_X + 22f, Michalow.TARGOWISKO_Z + 14f);

        // Ten sam graf ulic i alejek, którego używa renderer świata 3D.
        for (Michalow.RoadSegment road : Michalow.ESTATE_ROADS) {
            if (road.footway) {
                sr.setColor(0.82f, 0.78f, 0.66f, 1f);
            } else if (road.main) {
                sr.setColor(0.28f, 0.30f, 0.29f, 1f);
            } else {
                sr.setColor(0.36f, 0.37f, 0.34f, 1f);
            }
            roadSegment(sr, px, py, size, cx, cz, range, road);
        }
        // Bloki z zachowanym kątem ustawienia.
        sr.setColor(0.52f, 0.47f, 0.42f, 1f);
        for (Michalow.Block b : Michalow.BLOCKS) {
            rotatedRect(sr, px, py, size, cx, cz, range, b.x, b.z, b.w, b.d, b.yawDeg);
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
