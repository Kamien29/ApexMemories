package pl.apex.memories.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.vehicles.CarState;
import pl.apex.memories.world.AreaId;
import pl.apex.memories.world.Michalow;
import pl.apex.memories.world.WorldArea;

/**
 * Plan osiedla Michałów: ulice z nazwami, bloki, budynki, do których się wchodzi, ty i twój samochód.
 * Rysowany z tych samych danych, z których zbudowany jest świat, więc zgadza się co do metra.
 */
public class MapPanel extends Panel {
    private static final float X_MIN = WorldArea.mapWest() - 10f;
    private static final float X_MAX = WorldArea.mapEast() + 10f;
    private static final float Z_MIN = WorldArea.mapNorth() - 10f;
    private static final float Z_MAX = WorldArea.mapSouth() + 10f;

    private class MapActor extends Actor {
        private float px(float x) {
            return getX() + (x - X_MIN) / (X_MAX - X_MIN) * getWidth();
        }

        private float pz(float z) {
            return getY() + getHeight() - (z - Z_MIN) / (Z_MAX - Z_MIN) * getHeight();
        }

        private float sx() {
            return getWidth() / (X_MAX - X_MIN);
        }

        private float sz() {
            return getHeight() / (Z_MAX - Z_MIN);
        }

        private void box(Batch b, float x, float z, float w, float d, float r, float g, float bl) {
            b.setColor(r, g, bl, 1f);
            b.draw(ctx.ui.white, px(x - w / 2f), pz(z + d / 2f), w * sx(), d * sz());
        }

        @Override
        public void draw(Batch b, float parentAlpha) {
            b.setColor(0.42f, 0.56f, 0.38f, 1f);
            b.draw(ctx.ui.white, getX(), getY(), getWidth(), getHeight());

            // park
            box(b, 450f, -165f, 140f, 80f, 0.32f, 0.52f, 0.30f);
            b.setColor(0.30f, 0.45f, 0.58f, 1f);
            b.draw(ctx.ui.white, px(457f), pz(-142f), 26f * sx(), 16f * sz());

            // ulice
            for (Michalow.Street s : Michalow.STREETS) {
                float shade = s.main ? 0.34f : 0.28f;
                b.setColor(shade, shade, shade + 0.03f, 1f);
                float from = Math.min(s.from, s.to);
                float len = Math.abs(s.to - s.from);
                if (s.horizontal) {
                    b.draw(ctx.ui.white, px(from), pz(s.pos + s.width / 2f), len * sx(), s.width * sz());
                } else {
                    b.draw(ctx.ui.white, px(s.pos - s.width / 2f), pz(from + len), s.width * sx(), len * sz());
                }
            }
            // bloki
            for (Michalow.Block bl : Michalow.BLOCKS) {
                box(b, bl.x, bl.z, bl.w, bl.d, 0.60f, 0.56f, 0.50f);
            }
            // szkoły i kościół
            box(b, 370f, 112f, 90f, 20f, 0.72f, 0.70f, 0.58f);
            box(b, 240f, -196f, 84f, 20f, 0.72f, 0.70f, 0.58f);
            box(b, 215f, -78f, 24f, 30f, 0.76f, 0.72f, 0.62f);
            // budynki, do których się wchodzi
            for (int i = 0; i < WorldArea.buildingCount(); i++) {
                float[] bi = WorldArea.buildingInfo(i);
                b.setColor(0.85f, 0.72f, 0.35f, 1f);
                b.draw(ctx.ui.white, px(bi[0] - bi[1] / 2f), pz(bi[2] + bi[3]), bi[1] * sx(), bi[3] * sz());
            }
            // stacja paliw
            box(b, WorldArea.PUMP_X, WorldArea.PUMP_Z + 4f, 15f, 9f, 0.80f, 0.30f, 0.25f);

            CarState car = ctx.state.car;
            dot(b, car.x, car.z, 0.95f, 0.25f, 0.2f);
            dot(b, ctx.focusX(), ctx.focusZ(), 1f, 0.95f, 0.25f);

            // nazwy ulic
            for (Michalow.Street s : Michalow.STREETS) {
                if ("dojazdowa".equals(s.name)) {
                    continue;
                }
                ctx.ui.font.setColor(0.95f, 0.95f, 0.9f, 1f);
                float mid = (s.from + s.to) / 2f;
                if (s.horizontal) {
                    ctx.ui.font.draw(b, s.name, px(mid) - s.name.length() * 3.4f, pz(s.pos) + 6f);
                } else {
                    ctx.ui.font.draw(b, s.name, px(s.pos) - s.name.length() * 3.4f, pz(mid) + 6f);
                }
            }
            ctx.ui.font.setColor(Color.WHITE);
            b.setColor(Color.WHITE);
        }

        private void dot(Batch b, float wx, float wz, float r, float g, float bl) {
            b.setColor(r, g, bl, 1f);
            b.draw(ctx.ui.white, px(wx) - 5f, pz(wz) - 5f, 10f, 10f);
        }
    }

    public MapPanel(GameContext ctx) {
        super(ctx);
    }

    @Override
    public String title() {
        return Lang.pick("Plan osiedla Michałów, Radom 2002", "Michałów estate plan, Radom 2002");
    }

    @Override
    protected void build(Table t) {
        t.defaults().left().pad(3f);
        MapActor map = new MapActor();
        t.add(map).width(width()).height(width() * (Z_MAX - Z_MIN) / (X_MAX - X_MIN)).row();
        t.add(ctx.ui.text(Lang.pick("Żółta kropka: ty. Czerwona: twój samochód. Mieszkasz w wieżowcu przy Królewskiej 1, "
                        + "przy samym Władysława Łokietka.",
                "Yellow dot: you. Red: your car. You live in the tower block at Królewska 1, right by Władysława Łokietka."))).width(width()).row();
        float px = ctx.focusX();
        float pz = ctx.focusZ();
        Table nav = new Table();
        nav.defaults().pad(2f);
        nav.add(ctx.ui.line(ctx.state.navActive
                ? Lang.pick("Prowadzę do: ", "Navigating to: ") + ctx.state.navName
                : Lang.pick("Nawigacja wyłączona", "Navigation off")));
        if (ctx.state.navActive) {
            nav.add(ctx.ui.btn(Lang.pick("Wyłącz", "Stop"), () -> {
                Minimap.stop(ctx);
                ctx.ui.refresh();
            }));
        }
        t.add(nav).padTop(4f).row();
        t.add(ctx.ui.line(Lang.pick("— Miejsca —", "— Places —"))).padTop(6f).row();
        for (int i = 0; i < WorldArea.buildingCount(); i++) {
            final AreaId id = WorldArea.buildingId(i);
            float[] bi = WorldArea.buildingInfo(i);
            float dx = bi[0] - px;
            float dz = bi[2] - pz;
            int d = Math.round((float) Math.sqrt(dx * dx + dz * dz));
            Table r = new Table();
            r.defaults().pad(2f);
            r.add(ctx.ui.line(id.label() + " — " + d + " m " + compass(dx, dz) + "  (" + id.hoursText() + ")"))
                    .width(width() * 0.72f).left();
            r.add(ctx.ui.btn(Lang.pick("Prowadź", "Navigate"), () -> {
                Minimap.navigate(ctx, id);
                ctx.ui.refresh();
            }));
            t.add(r).left().row();
        }
        float fx = WorldArea.PUMP_X - px;
        float fz = WorldArea.PUMP_Z - pz;
        Table fuel = new Table();
        fuel.defaults().pad(2f);
        fuel.add(ctx.ui.line(Lang.pick("Stacja CPN — ", "CPN petrol station — ")
                + Math.round((float) Math.sqrt(fx * fx + fz * fz)) + " m " + compass(fx, fz))).width(width() * 0.72f).left();
        fuel.add(ctx.ui.btn(Lang.pick("Prowadź", "Navigate"), () -> {
            Minimap.navigate(ctx, Lang.pick("Stacja CPN", "CPN station"), WorldArea.PUMP_X, WorldArea.PUMP_Z);
            ctx.ui.refresh();
        }));
        t.add(fuel).left().row();
        Table home = new Table();
        home.defaults().pad(2f);
        home.add(ctx.ui.line(Lang.pick("Dom — Królewska 1", "Home — Królewska 1"))).width(width() * 0.72f).left();
        home.add(ctx.ui.btn(Lang.pick("Prowadź", "Navigate"), () -> {
            Minimap.navigate(ctx, AreaId.HOME);
            ctx.ui.refresh();
        }));
        t.add(home).left().row();
    }

    private String compass(float dx, float dz) {
        String ns = dz < -15f ? Lang.pick("na północ", "north") : dz > 15f ? Lang.pick("na południe", "south") : "";
        String ew = dx > 15f ? Lang.pick("na wschód", "east") : dx < -15f ? Lang.pick("na zachód", "west") : "";
        if (ns.isEmpty() && ew.isEmpty()) {
            return Lang.pick("tuż obok", "right here");
        }
        return (ns + (ns.isEmpty() || ew.isEmpty() ? "" : "-") + ew).trim();
    }
}
