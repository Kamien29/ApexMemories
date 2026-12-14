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
 * Pełny plan osiedla Michałów i dojazdu do centrum: ulice, alejki, bloki, punkty orientacyjne,
 * budynki interaktywne, pozycja gracza i samochodu. Drogi i obrysy bloków współdzielą dane ze światem 3D.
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

        private void rotatedBox(Batch b, float x, float z, float w, float d, float yaw,
                                float r, float g, float bl) {
            float cx = px(x);
            float cy = pz(z);
            float sw = w * sx();
            float sh = d * sz();
            b.setColor(r, g, bl, 1f);
            b.draw(ctx.ui.white, cx - sw / 2f, cy - sh / 2f,
                    sw / 2f, sh / 2f, sw, sh, 1f, 1f, -yaw);
        }

        private void road(Batch b, Michalow.RoadSegment segment) {
            float x1 = px(segment.x1);
            float y1 = pz(segment.z1);
            float x2 = px(segment.x2);
            float y2 = pz(segment.z2);
            float dx = x2 - x1;
            float dy = y2 - y1;
            float length = (float) Math.sqrt(dx * dx + dy * dy);
            if (length < 0.01f) return;
            float width = segment.width * sz();
            if (segment.footway) {
                b.setColor(0.82f, 0.77f, 0.66f, 1f);
            } else if (segment.main) {
                b.setColor(0.25f, 0.27f, 0.27f, 1f);
            } else {
                b.setColor(0.34f, 0.35f, 0.33f, 1f);
            }
            float cx = (x1 + x2) * 0.5f;
            float cy = (y1 + y2) * 0.5f;
            float angle = (float) Math.atan2(dy, dx) * com.badlogic.gdx.math.MathUtils.radiansToDegrees;
            b.draw(ctx.ui.white, cx - length / 2f, cy - width / 2f,
                    length / 2f, width / 2f, length, width, 1f, 1f, angle);
        }

        private void roadLabels(Batch b) {
            ctx.ui.font.setColor(0.95f, 0.95f, 0.9f, 1f);
            for (Michalow.RoadPath path : Michalow.ROAD_GRID) {
                if (path.type == Michalow.RoadType.LOCAL || path.type == Michalow.RoadType.FOOTWAY) continue;
                int middle = path.nodeCount() / 2;
                ctx.ui.font.draw(b, path.name, px(path.x(middle)) + 3f, pz(path.z(middle)) + 4f);
            }
        }

        @Override
        public void draw(Batch b, float parentAlpha) {
            b.setColor(0.42f, 0.56f, 0.38f, 1f);
            b.draw(ctx.ui.white, getX(), getY(), getWidth(), getHeight());

            // Park Michałów, zbiornik i pływalnia.
            box(b, Michalow.PARK_X, Michalow.PARK_Z, 64f, 46f, 0.32f, 0.52f, 0.30f);
            box(b, Michalow.PARK_X + 12f, Michalow.PARK_Z + 6f, 20f, 12f, 0.30f, 0.45f, 0.58f);
            box(b, Michalow.POOL_X, Michalow.POOL_Z, 39f, 23f, 0.43f, 0.58f, 0.66f);
            box(b, Michalow.TARGOWISKO_X, Michalow.TARGOWISKO_Z, 43f, 28f, 0.72f, 0.60f, 0.42f);
            box(b, Michalow.MARKET_X, Michalow.MARKET_Z, 72f, 68f, 0.70f, 0.66f, 0.58f);

            // Jedna sieć dróg i alejek, identyczna jak w świecie 3D i minimapie.
            for (Michalow.RoadSegment segment : Michalow.ESTATE_ROADS) {
                road(b, segment);
            }
            roadLabels(b);

            // Bloki z zachowanym kątem ustawienia i rzeczywistym obrysem z modelu świata.
            for (Michalow.Block bl : Michalow.BLOCKS) {
                rotatedBox(b, bl.x, bl.z, bl.w, bl.d, bl.yawDeg,
                        0.60f, 0.56f, 0.50f);
            }

            // Charakterystyczne budynki z Michałowa.
            box(b, 236f, 70f, 60f, 18f, 0.72f, 0.70f, 0.58f);     // PSP nr 3
            box(b, 180f, -121f, 60f, 18f, 0.72f, 0.70f, 0.58f);   // PSP nr 30
            box(b, Michalow.KOSCIOL_X, Michalow.KOSCIOL_Z, 24f, 30f, 0.76f, 0.72f, 0.62f);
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
