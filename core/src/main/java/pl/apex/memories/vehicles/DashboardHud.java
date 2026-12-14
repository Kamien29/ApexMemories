package pl.apex.memories.vehicles;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

import pl.apex.memories.localization.Lang;
import pl.apex.memories.ui.Ui;

/** Zegary na tablicy: obrotomierz, prędkościomierz, temperatura, paliwo, bieg i lampki kontrolne. */
public final class DashboardHud {
    private DashboardHud() {
    }

    private static void needle(ShapeRenderer sr, float cx, float cy, float r, float t, float r0, float g0, float b0) {
        float ang = 220f - MathUtils.clamp(t, 0f, 1.05f) * 260f;
        float x = cx + MathUtils.cosDeg(ang) * r * 0.82f;
        float y = cy + MathUtils.sinDeg(ang) * r * 0.82f;
        sr.setColor(r0, g0, b0, 1f);
        sr.rectLine(cx, cy, x, y, Math.max(2f, r * 0.055f));
        sr.circle(cx, cy, r * 0.09f, 12);
    }

    private static void dial(ShapeRenderer sr, float cx, float cy, float r) {
        sr.setColor(0.05f, 0.05f, 0.06f, 0.88f);
        sr.circle(cx, cy, r, 36);
        sr.setColor(0.3f, 0.3f, 0.34f, 1f);
        for (int i = 0; i <= 10; i++) {
            float ang = 220f - i * 26f;
            float x1 = cx + MathUtils.cosDeg(ang) * r * 0.86f;
            float y1 = cy + MathUtils.sinDeg(ang) * r * 0.86f;
            float x2 = cx + MathUtils.cosDeg(ang) * r * 0.97f;
            float y2 = cy + MathUtils.sinDeg(ang) * r * 0.97f;
            sr.rectLine(x1, y1, x2, y2, Math.max(1.5f, r * 0.03f));
        }
    }

    /** Tła i wskazówki (ShapeRenderer w trybie Filled). */
    public static void drawShapes(ShapeRenderer sr, CarController cc, CarState car, float w, float h) {
        float r = h * 0.11f;
        float cy = h * 0.145f;
        float cxTacho = w * 0.5f - r * 1.25f;
        float cxSpeed = w * 0.5f + r * 1.25f;

        sr.setColor(0.03f, 0.03f, 0.04f, 0.55f);
        sr.rect(w * 0.5f - r * 2.9f, 0f, r * 5.8f, cy + r * 1.35f);

        dial(sr, cxTacho, cy, r);
        float red = MathUtils.clamp((cc.rpm() - 5200f) / 900f, 0f, 1f);
        needle(sr, cxTacho, cy, r, cc.rpmNorm(), 0.95f, 0.85f - 0.6f * red, 0.3f - 0.2f * red);

        dial(sr, cxSpeed, cy, r);
        needle(sr, cxSpeed, cy, r, cc.speedKmh() / 160f, 0.95f, 0.95f, 0.9f);

        // paski: paliwo i temperatura
        float bx = w * 0.5f - r * 2.75f;
        float bw = r * 0.34f;
        sr.setColor(0.15f, 0.15f, 0.17f, 1f);
        sr.rect(bx, cy - r * 0.8f, bw, r * 1.6f);
        sr.rect(bx + bw * 1.5f, cy - r * 0.8f, bw, r * 1.6f);
        float fuel = MathUtils.clamp(car.fuel / car.tank, 0f, 1f);
        sr.setColor(fuel < 0.12f ? 0.9f : 0.3f, fuel < 0.12f ? 0.3f : 0.8f, 0.35f, 1f);
        sr.rect(bx, cy - r * 0.8f, bw, r * 1.6f * fuel);
        float temp = MathUtils.clamp(car.temp, 0f, 1.2f) / 1.2f;
        sr.setColor(temp > 0.72f ? 0.95f : 0.35f, temp > 0.72f ? 0.25f : 0.7f, 0.4f, 1f);
        sr.rect(bx + bw * 1.5f, cy - r * 0.8f, bw, r * 1.6f * temp);

        // lampki kontrolne
        float lx = w * 0.5f + r * 2.3f;
        boolean oil = car.oil < 0.16f || car.eff(CarPart.ENGINE) < 0.25f;
        boolean batt = !car.engineOn || car.eff(CarPart.ELECTRICAL) < 0.3f;
        boolean brakeWarn = car.eff(CarPart.BRAKES) < 0.3f || cc.handbrake > 0.1f;
        light(sr, lx, cy + r * 0.55f, r * 0.17f, oil, 0.9f, 0.4f, 0.1f);
        light(sr, lx, cy, r * 0.17f, batt, 0.9f, 0.2f, 0.2f);
        light(sr, lx, cy - r * 0.55f, r * 0.17f, brakeWarn, 0.95f, 0.75f, 0.1f);
    }

    private static void light(ShapeRenderer sr, float x, float y, float r, boolean on, float cr, float cg, float cb) {
        sr.setColor(on ? cr : 0.14f, on ? cg : 0.14f, on ? cb : 0.15f, 1f);
        sr.circle(x, y, r, 14);
    }

    /** Napisy (SpriteBatch już rozpoczęty). */
    public static void drawText(SpriteBatch batch, Ui ui, CarController cc, CarState car, float w, float h) {
        float r = h * 0.11f;
        float cy = h * 0.145f;
        String gear;
        int gd = cc.gearDisplay();
        if (gd < 0) {
            gear = "R";
        } else if (gd == 0) {
            gear = "N";
        } else {
            gear = String.valueOf(gd);
        }
        ui.font.setColor(1f, 0.95f, 0.75f, 1f);
        ui.font.draw(batch, gear + (cc.autoGearbox ? Lang.pick(" (auto)", " (auto)") : ""), w * 0.5f - 12f, cy + r * 1.1f);
        ui.font.draw(batch, Math.round(cc.speedKmh()) + " km/h", w * 0.5f + r * 1.25f - 34f, cy - r * 1.1f);
        ui.font.draw(batch, Math.round(cc.rpm() / 100f) + "00", w * 0.5f - r * 1.25f - 22f, cy - r * 1.1f);
        ui.font.setColor(0.8f, 0.8f, 0.8f, 1f);
        ui.font.draw(batch, Lang.pick("P", "F"), w * 0.5f - r * 2.75f, cy - r * 0.95f);
        ui.font.draw(batch, Lang.pick("T", "T"), w * 0.5f - r * 2.75f + r * 0.5f, cy - r * 0.95f);
        if (cc.wheelLock() > 0.2f) {
            ui.font.setColor(1f, 0.5f, 0.4f, 1f);
            ui.font.draw(batch, Lang.pick("KOŁA BLOKUJĄ", "WHEELS LOCKING"), w * 0.5f - 90f, h * 0.42f);
        } else if (cc.lateralSlip() > 0.92f) {
            ui.font.setColor(1f, 0.75f, 0.35f, 1f);
            ui.font.draw(batch, Lang.pick("POŚLIZG", "SLIDING"), w * 0.5f - 50f, h * 0.42f);
        }
        ui.font.setColor(1f, 1f, 1f, 1f);
    }
}
