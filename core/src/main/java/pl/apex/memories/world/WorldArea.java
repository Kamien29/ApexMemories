package pl.apex.memories.world;

import java.util.ArrayList;
import java.util.Random;

import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;

import pl.apex.memories.economy.Money;
import pl.apex.memories.game.GameContext;
import pl.apex.memories.interaction.Action;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.vehicles.CarMenuPanel;
import pl.apex.memories.vehicles.StreetRacePanel;
import pl.apex.memories.vehicles.StreetRaceSystem;
import pl.apex.memories.guitar.MarketPerformancePanel;
import pl.apex.memories.vehicles.CarState;
import pl.apex.memories.vehicles.FuelPanel;

/**
 * Otwarty świat: osiedle Michałów w Radomiu, rok 2002, zbudowane na prawdziwym układzie ulic
 * (dane w klasie {@link Michalow}, odczytane z planu OSM i zdjęcia lotniczego od gracza).
 * Gracz mieszka z rodzicami na parterze WIEŻOWCA przy Królewskiej 1, przy samym skrzyżowaniu
 * z Władysława Łokietka. Wnętrza wczytują się, gdy podejdziesz, i zwalniają, gdy odejdziesz.
 */
public class WorldArea extends Area {
    /** Budynek, do którego się wchodzi: stoi przy ulicy o osi zStreet, po stronie side. */
    private static class B {
        final AreaId id;
        final float x;
        final float doorX;
        final float zStreet;
        final int side;
        final float w;
        final float h;
        final float d;
        final Textures.Kind wall;
        final int tint;
        final int signRgb;
        final String sign;
        final boolean shopfront;
        final boolean fence;

        B(AreaId id, float x, float zStreet, int side, float w, float h, float d, Textures.Kind wall,
          int tint, int signRgb, String sign, boolean shopfront, boolean fence) {
            this(id, x, x, zStreet, side, w, h, d, wall, tint, signRgb, sign, shopfront, fence);
        }

        B(AreaId id, float x, float doorX, float zStreet, int side, float w, float h, float d, Textures.Kind wall,
          int tint, int signRgb, String sign, boolean shopfront, boolean fence) {
            this.id = id;
            this.x = x;
            this.doorX = doorX;
            this.zStreet = zStreet;
            this.side = side;
            this.w = w;
            this.h = h;
            this.d = d;
            this.wall = wall;
            this.tint = tint;
            this.signRgb = signRgb;
            this.sign = sign;
            this.shopfront = shopfront;
            this.fence = fence;
        }

        /** Odsunięcie elewacji od osi ulicy: szersza jezdnia, dalsza elewacja. */
        float gap() {
            if (zStreet == Michalow.ZOLKIEWSKIEGO_Z) {
                return 11f;
            }
            if (zStreet == Michalow.JADWIGI_Z) {
                return 9f;
            }
            return 7f;
        }

        /** Z elewacji z wejściem. */
        float frontZ() {
            return zStreet + side * gap();
        }

        /** Z tylnej ściany. */
        float backZ() {
            return zStreet + side * (gap() + d);
        }

        float centreZ() {
            return zStreet + side * (gap() + d / 2f);
        }
    }

    private static final B[] BUILDINGS = {
            // Królewska 1 — wieżowiec, dom gracza; klatka jest z boku, nie na środku elewacji
            new B(AreaId.HOME, 18f, 26f, Michalow.KROLEWSKA_Z, 1, 24f, 31.4f, 14f,
                    Textures.Kind.FACADE, 0xF2E6D2, 0x6A6A74, "KROLEWSKA 1", false, false),
            // pawilon handlowy po drugiej stronie Królewskiej — pięćdziesiąt metrów od klatki
            new B(AreaId.SHOP_FOOD, 62f, Michalow.KROLEWSKA_Z, -1, 16f, 4.2f, 12f,
                    Textures.Kind.BRICK, 0xE8D8C0, 0x2A7A3A, "SPOLEM", true, false),
            new B(AreaId.KIOSK, 82f, Michalow.KROLEWSKA_Z, -1, 7f, 3.4f, 7f,
                    Textures.Kind.PLASTER, 0xC8E0C8, 0xC02020, "KIOSK RUCHU", true, false),
            new B(AreaId.BAR, 100f, Michalow.KROLEWSKA_Z, -1, 13f, 4.2f, 12f,
                    Textures.Kind.BRICK, 0xE0A090, 0x8A2A2A, "BAR POD KOGUTEM", true, false),
            // Królowej Jadwigi — sklepy specjalistyczne i Dom Kultury
            new B(AreaId.SHOP_MUSIC, 96f, Michalow.JADWIGI_Z, -1, 11f, 4.2f, 12f,
                    Textures.Kind.PLASTER, 0xD8B8E8, 0x6A3A8A, "ROCK-POL", true, false),
            new B(AreaId.SHOP_ELEC, 120f, Michalow.JADWIGI_Z, -1, 11f, 4.2f, 12f,
                    Textures.Kind.PLASTER, 0xB8D0E8, 0x2A5A9A, "RADIOTECHNIKA", true, false),
            new B(AreaId.PAWN, 142f, Michalow.JADWIGI_Z, -1, 11f, 4.2f, 12f,
                    Textures.Kind.PLASTER, 0xD8D0B8, 0x30304A, "LOMBARD", true, false),
            new B(AreaId.REHEARSAL, 186f, Michalow.JADWIGI_Z, 1, 16f, 6f, 12f,
                    Textures.Kind.PLASTER, 0xE8E0B0, 0x806020, "DOM KULTURY", false, false),
            // Jagiellońska
            new B(AreaId.SHOP_HARDWARE, 212f, Michalow.JAGIELLONSKA_Z, -1, 12f, 4.2f, 12f,
                    Textures.Kind.BRICK, 0xD8C8B0, 0xB06A20, "SKLEP ZELAZNY", true, false),
            new B(AreaId.CLUB, 252f, Michalow.JAGIELLONSKA_Z, -1, 17f, 6f, 12f,
                    Textures.Kind.PANEL, 0x706880, 0x6A1A6A, "ROCKOWISKO", false, false),
            // Jana III Sobieskiego
            new B(AreaId.LUTHIER, 120f, Michalow.SOBIESKIEGO_Z, -1, 11f, 4.2f, 12f,
                    Textures.Kind.BRICK, 0xD0B090, 0x5A3A1A, "LUTNIK", true, false),
            new B(AreaId.WORKSHOP, 160f, Michalow.SOBIESKIEGO_Z, -1, 18f, 5.4f, 12f,
                    Textures.Kind.PANEL, 0xD8C8B0, 0x6A4A2A, "SLUSARZ I STOLARZ", false, false),
            // Żółkiewskiego — warsztaty, hurtownia, złom
            new B(AreaId.SHOP_AUTO, 60f, Michalow.ZOLKIEWSKIEGO_Z, -1, 13f, 4.2f, 12f,
                    Textures.Kind.PLASTER, 0xE8C8B8, 0xB03020, "AUTO-CZESCI MOTOR", true, false),
            new B(AreaId.GARAGE, 100f, Michalow.ZOLKIEWSKIEGO_Z, -1, 17f, 5.4f, 12f,
                    Textures.Kind.PANEL, 0xC8D0D8, 0x30506A, "WARSZTAT", false, false),
            new B(AreaId.WAREHOUSE, 190f, Michalow.ZOLKIEWSKIEGO_Z, -1, 28f, 7f, 12f,
                    Textures.Kind.PANEL, 0xB8C0B0, 0x3A5A3A, "HURTOWNIA", false, false),
            new B(AreaId.JUNKYARD, 300f, Michalow.ZOLKIEWSKIEGO_Z, -1, 24f, 2.8f, 18f,
                    Textures.Kind.METAL, 0xB0A890, 0x4A4A3A, "SKUP ZLOMU", false, true),
    };

    public static final float PUMP_X = 18f;
    public static final float PUMP_Z = 132f;

    private static class Chunk {
        final B b;
        final Group group;

        Chunk(B b, Group group) {
            this.b = b;
            this.group = group;
        }
    }

    private static class Traffic {
        final Vehicle veh;
        final BoundingBox solid = new BoundingBox();
        final boolean horizontal;
        /** Położenie wzdłuż ulicy. */
        float t;
        /** Oś ulicy (z dla poziomej, x dla pionowej). */
        final float lane;
        final float from;
        final float to;
        final int dir;
        final float maxSpeed;
        float speed;

        Traffic(Vehicle veh, boolean horizontal, float t, float lane, float from, float to, int dir, float maxSpeed) {
            this.veh = veh;
            this.horizontal = horizontal;
            this.t = t;
            this.lane = lane;
            this.from = from;
            this.to = to;
            this.dir = dir;
            this.maxSpeed = maxSpeed;
        }

        float x() {
            return horizontal ? t : lane;
        }

        float z() {
            return horizontal ? lane : t;
        }

        float headingDeg() {
            if (horizontal) {
                return dir > 0 ? 0f : 180f;
            }
            return dir > 0 ? -90f : 90f;
        }
    }

    private static class Leaf {
        final ModelInstance model;
        final float x;
        final float z;
        float phase;
        final float speed;
        Leaf(ModelInstance model, float x, float z, float phase, float speed) {
            this.model = model; this.x = x; this.z = z; this.phase = phase; this.speed = speed;
        }
    }

    private static class Walker {
        final Humanoid body;
        final BoundingBox solid = new BoundingBox();
        float x;
        final float z;
        int dir;
        final float speed;
        final float from;
        final float to;
        float phase;

        Walker(Humanoid body, float x, float z, int dir, float speed, float from, float to) {
            this.body = body;
            this.x = x;
            this.z = z;
            this.dir = dir;
            this.speed = speed;
            this.from = from;
            this.to = to;
        }
    }

    private final ArrayList<Chunk> chunks = new ArrayList<Chunk>();
    private final ArrayList<Traffic> traffic = new ArrayList<Traffic>();
    private final ArrayList<Walker> walkers = new ArrayList<Walker>();
    private final ArrayList<Vehicle> decorCars = new ArrayList<Vehicle>();
    private final Model[] treeModels = {
            Models.tree(0x5A3A1E, 0xB66A2B, 1f),
            Models.tree(0x6A4428, 0xC58B32, 1f),
            Models.tree(0x4E3418, 0x8B492B, 1f),
    };
    private final Model[] leafModels = {
            Models.box(0.13f, 0.018f, 0.07f, new Color(0.76f, 0.45f, 0.12f, 1f)),
            Models.box(0.11f, 0.018f, 0.06f, new Color(0.62f, 0.25f, 0.10f, 1f)),
            Models.box(0.12f, 0.018f, 0.07f, new Color(0.80f, 0.68f, 0.20f, 1f)),
    };
    private final ArrayList<Leaf> fallingLeaves = new ArrayList<Leaf>();
    private final Model lampModel = Models.streetLamp();
    private final Vehicle playerCar;
    private final Action carAction;
    private final Action[] carDoorActions = new Action[4];
    private final Action hoodAction;
    private final Action trunkAction;
    private final Vector3 tmpA = new Vector3();
    private final Vector3 tmpB = new Vector3();
    private boolean carVisible = true;
    /** Pobocze: szary, ubity szuter — stąd przy drodze jest szaro, a trawa zaczyna się dalej. */
    private static final Color VERGE_TINT = new Color(0.52f, 0.50f, 0.47f, 1f);
    private float carX;
    private float carZ;
    private final float startX;
    private final float startZ;

    private static B find(AreaId id) {
        for (B b : BUILDINGS) {
            if (b.id == id) {
                return b;
            }
        }
        return null;
    }

    public static int buildingCount() {
        return BUILDINGS.length;
    }

    /** {x, szerokość, z elewacji, głębokość} budynku o danym numerze — dla mapy. */
    public static float[] buildingInfo(int i) {
        B b = BUILDINGS[i];
        return new float[]{b.x, b.w, Math.min(b.frontZ(), b.backZ()), b.d};
    }

    /**
     * Z miejsca odsuniętego o `dist` od elewacji W STRONĘ ULICY. Sam `doorZ() − dist` wchodziłby
     * w budynek dla budynków stojących po północnej stronie (side = −1) — tak auto z warsztatu
     * lądowało w środku garażu.
     */
    public static float parkZ(AreaId id, float dist) {
        B b = find(id);
        return b == null ? -dist : b.frontZ() - b.side * dist;
    }

    public static AreaId buildingId(int i) {
        return BUILDINGS[i].id;
    }

    public static float doorX(AreaId id) {
        B b = find(id);
        return b == null ? 0f : b.doorX;
    }

    /** Z elewacji budynku (do liczenia odległości auta). */
    public static float doorZ(AreaId id) {
        B b = find(id);
        return b == null ? 0f : b.frontZ();
    }

    public static float mapWest() {
        return Michalow.WEST;
    }

    public static float mapEast() {
        return Michalow.EAST;
    }

    public static float mapNorth() {
        return Michalow.NORTH;
    }

    public static float mapSouth() {
        return Michalow.SOUTH;
    }

    private static Color rgb(int hex) {
        return new Color((hex << 8) | 0xff);
    }

    public float startX() {
        return startX;
    }

    public float startZ() {
        return startZ;
    }

    public WorldArea(final GameContext ctx) {
        terrain();
        roads();
        for (B b : BUILDINGS) {
            exterior(b);
            float z0 = Math.min(b.frontZ(), b.backZ());
            Group g = newGroup(b.id, b.x - b.w / 2f, b.x + b.w / 2f, z0, z0 + b.d);
            chunks.add(new Chunk(b, g));
        }
        estate();
        estateCourtyards();
        landmarks();
        poolAndMarketplace();
        marketSquare();
        raceStartLine();
        scenery();
        fallingLeaves();
        gasStation();

        B home = find(AreaId.HOME);
        setOrigin(home.x, home.centreZ(), home.side > 0);
        Group hg = chunkOf(AreaId.HOME).group;
        beginGroup(hg);
        HomeBlock.build(this, ctx);
        endGroup();
        startX = wx(HomeBlock.START_X, HomeBlock.START_Z);
        startZ = wz(HomeBlock.START_X, HomeBlock.START_Z);
        setOrigin(0f, 0f, false);
        refreshNpcs(ctx, hg);

        playerCar = new Vehicle(0x8A1C1C, true);
        carAction = new Action(0f, 0f, 0f, 1f, 1f, 1f,
                c -> carVisible && !c.driving ? Lang.pick("Samochód: ", "Car: ") + c.state.car.name : null,
                c -> c.open(new CarMenuPanel(c)));
        addAction(carAction);
        final String[] doorNames = {"kierowcy", "pasażera", "tylne lewe", "tylne prawe"};
        for (int i = 0; i < carDoorActions.length; i++) {
            final int door = i;
            carDoorActions[i] = new Action(0f, 0f, 0f, 1.4f, 1.8f, 1.2f,
                    c -> carVisible ? Lang.pick("Drzwi " + doorNames[door] + (c.state.car.doorsOpen[door] ? ": zamknij" : ": otwórz"),
                            "Door " + doorNames[door] + (c.state.car.doorsOpen[door] ? ": close" : ": open")) : null,
                    c -> {
                        if (!c.state.car.doorsOpen[door] && c.state.car.doorCondition[door] < 0.12f) {
                            c.toast(Lang.pick("Zamek i zawias są uszkodzone. Tych drzwi nie da się otworzyć.",
                                    "The lock and hinge are damaged. This door will not open."));
                            return;
                        }
                        c.state.car.doorsOpen[door] = !c.state.car.doorsOpen[door];
                        c.toast(Lang.pick("Drzwi " + doorNames[door] + (c.state.car.doorsOpen[door] ? " otwarte." : " zamknięte."),
                                "Door " + doorNames[door] + (c.state.car.doorsOpen[door] ? " open." : " closed.")));
                    });
            addAction(carDoorActions[i]);
        }
        hoodAction = new Action(0f, 0f, 0f, 1.4f, 1.8f, 1.2f,
                c -> carVisible ? Lang.pick(c.state.car.hoodOpen ? "Maska: zamknij" : "Maska: otwórz",
                        c.state.car.hoodOpen ? "Bonnet: close" : "Bonnet: open") : null,
                c -> {
                    c.state.car.hoodOpen = !c.state.car.hoodOpen;
                    c.toast(Lang.pick(c.state.car.hoodOpen ? "Podnosisz maskę. Możesz dostać się do silnika." : "Zamykasz maskę.",
                            c.state.car.hoodOpen ? "Bonnet raised. The engine is accessible." : "Bonnet closed."));
                });
        addAction(hoodAction);
        trunkAction = new Action(0f, 0f, 0f, 1.4f, 1.8f, 1.2f,
                c -> carVisible ? Lang.pick(c.state.car.trunkOpen ? "Bagażnik: zamknij" : "Bagażnik: otwórz",
                        c.state.car.trunkOpen ? "Boot: close" : "Boot: open") : null,
                c -> {
                    c.state.car.trunkOpen = !c.state.car.trunkOpen;
                    c.toast(Lang.pick(c.state.car.trunkOpen ? "Otwierasz bagażnik." : "Zamykasz bagażnik.",
                            c.state.car.trunkOpen ? "Boot opened." : "Boot closed."));
                });
        addAction(trunkAction);
        addAction(-18f, 0.9f, Michalow.ZOLKIEWSKIEGO_Z, 4f, 2f, 4f,
                c -> StreetRaceSystem.prompt(c),
                c -> c.open(new StreetRacePanel(c)));

        life();
    }

    private Chunk chunkOf(AreaId id) {
        for (Chunk c : chunks) {
            if (c.b.id == id) {
                return c;
            }
        }
        return null;
    }

    // --- teren i ulice ---

    private void terrain() {
        float cx = (Michalow.WEST + Michalow.EAST) / 2f;
        float cz = (Michalow.NORTH + Michalow.SOUTH) / 2f;
        float w = Michalow.EAST - Michalow.WEST + 60f;
        float d = Michalow.SOUTH - Michalow.NORTH + 60f;
        // wczesna jesień: przyschnięta trawa, nie prześwietlona biel
        solidTex(cx, -0.5f, cz, w, 1f, d, Textures.get(Textures.Kind.GRASS), 9f, 9f, new Color(0.58f, 0.56f, 0.40f, 1f));
        solid(cx, 1.5f, Michalow.SOUTH + 12f, w, 3f, 1f, 0x4A4A4A);
        solid(cx, 1.5f, Michalow.NORTH - 12f, w, 3f, 1f, 0x4A4A4A);
        solid(Michalow.WEST - 24f, 1.5f, cz, 1f, 3f, d, 0x4A4A4A);
        solid(Michalow.EAST + 24f, 1.5f, cz, 1f, 3f, d, 0x4A4A4A);
        // rzeka Mleczna za Warszawską, na zachodnim skraju
        visualTex(Michalow.WEST - 14f, 0.02f, cz, 10f, 0.03f, d - 40f,
                Textures.get(Textures.Kind.METAL), 6f, 6f, new Color(0.35f, 0.5f, 0.62f, 1f));
    }

    private void roads() {
        Texture asphalt = Textures.get(Textures.Kind.ASPHALT);
        Texture pave = Textures.get(Textures.Kind.PAVEMENT);
        Texture verge = Textures.get(Textures.Kind.DIRT);
        for (Michalow.Street s : Michalow.STREETS) {
            float len = Math.abs(s.to - s.from);
            float mid = (s.from + s.to) / 2f;
            float y = s.main ? 0.011f : 0.013f;
            if (s.horizontal) {
                visualTex(mid, y, s.pos, len, 0.022f, s.width, asphalt, 4f, 4f, Color.WHITE);
                if (!"dojazdowa".equals(s.name)) {
                    visualTex(mid, 0.015f, s.pos - s.width / 2f - 1.8f, len, 0.03f, 3.2f, pave, 1.5f, 1.5f, Color.WHITE);
                    visualTex(mid, 0.015f, s.pos + s.width / 2f + 1.8f, len, 0.03f, 3.2f, pave, 1.5f, 1.5f, Color.WHITE);
                }
                if (s.main) {
                    for (float x = s.from + 6f; x < s.to; x += 11f) {
                        visual(x, 0.031f, s.pos, 4f, 0.006f, 0.16f, 0xE8E8E0);
                    }
                }
                // szare, ubite pobocze przy jezdni; dalej dopiero trawa
                float vh = "dojazdowa".equals(s.name) ? s.width / 2f + 1.3f : s.width / 2f + 4.6f;
                visualTex(mid, 0.013f, s.pos - vh, len, 0.024f, 2.6f, verge, 3f, 3f, VERGE_TINT);
                visualTex(mid, 0.013f, s.pos + vh, len, 0.024f, 2.6f, verge, 3f, 3f, VERGE_TINT);
            } else {
                visualTex(s.pos, y, mid, s.width, 0.022f, len, asphalt, 4f, 4f, Color.WHITE);
                if (!"dojazdowa".equals(s.name)) {
                    visualTex(s.pos - s.width / 2f - 1.8f, 0.015f, mid, 3.2f, 0.03f, len, pave, 1.5f, 1.5f, Color.WHITE);
                    visualTex(s.pos + s.width / 2f + 1.8f, 0.015f, mid, 3.2f, 0.03f, len, pave, 1.5f, 1.5f, Color.WHITE);
                }
                float vv = "dojazdowa".equals(s.name) ? s.width / 2f + 1.3f : s.width / 2f + 4.6f;
                visualTex(s.pos - vv, 0.013f, mid, 2.6f, 0.024f, len, verge, 3f, 3f, VERGE_TINT);
                visualTex(s.pos + vv, 0.013f, mid, 2.6f, 0.024f, len, verge, 3f, 3f, VERGE_TINT);
                if (s.main) {
                    for (float z = s.from + 6f; z < s.to; z += 11f) {
                        visual(s.pos, 0.031f, z, 0.16f, 0.006f, 4f, 0xE8E8E0);
                    }
                }
            }
        }
        estateRoads();
        // przejścia dla pieszych na Królewskiej i Królowej Jadwigi
        float[] crossX = {60f, 170f, 262f};
        for (float x : crossX) {
            for (int i = 0; i < 8; i++) {
                visual(x, 0.034f, Michalow.KROLEWSKA_Z - 3.5f + i, 3f, 0.006f, 0.5f, 0xF0F0F0);
                visual(x + 80f, 0.034f, Michalow.JADWIGI_Z - 4.5f + i * 1.2f, 3.4f, 0.006f, 0.55f, 0xF0F0F0);
            }
        }
        // zatoczki parkingowe przy Królewskiej i pod blokami
        for (float x = 40f; x < 290f; x += 46f) {
            visualTex(x, 0.014f, Michalow.KROLEWSKA_Z + 9.5f, 20f, 0.026f, 5f, asphalt, 4f, 4f, new Color(0.9f, 0.9f, 0.9f, 1f));
            for (int i = 0; i < 4; i++) {
                visual(x - 7.5f + i * 5f, 0.032f, Michalow.KROLEWSKA_Z + 9.5f, 0.12f, 0.006f, 4.8f, 0xD8D8C8);
            }
        }
        for (float x = 180f; x < 310f; x += 30f) {
            visualTex(x, 0.014f, Michalow.JADWIGI_Z - 10f, 22f, 0.026f, 5f, asphalt, 4f, 4f, new Color(0.9f, 0.9f, 0.9f, 1f));
        }
        // rondo przy Warszawskiej i Żółkiewskiego
        visualTex(Michalow.RONDO_X, 0.016f, Michalow.RONDO_Z, 46f, 0.03f, 46f, asphalt, 4f, 4f, Color.WHITE);
        solidTex(Michalow.RONDO_X, 0.35f, Michalow.RONDO_Z, 16f, 0.7f, 16f,
                Textures.get(Textures.Kind.GRASS), 2f, 2f, new Color(0.60f, 0.62f, 0.42f, 1f));
        for (int i = 0; i < 10; i++) {
            float a = i * 36f;
            visual(Michalow.RONDO_X + MathUtils.cosDeg(a) * 10f, 0.4f, Michalow.RONDO_Z + MathUtils.sinDeg(a) * 10f,
                    0.5f, 0.8f, 0.5f, 0xD8D8D0);
        }
    }

    // --- budynki, do których się wchodzi ---

    private void exterior(B b) {
        float t = 0.3f;
        float h = b.h;
        boolean facade = b.wall == Textures.Kind.FACADE;
        Texture wt = Textures.get(b.wall);
        float tu = facade ? 3f : 2f;
        float tv = facade ? 2.8f : 2f;
        Color tint = rgb(b.tint);
        float zc = b.centreZ();
        float zf = b.frontZ() + b.side * t / 2f;
        float zb = b.backZ();
        float x0 = b.x - b.w / 2f;
        float x1 = b.x + b.w / 2f;

        solidTex(b.x, h / 2f, zb - b.side * t / 2f, b.w, h, t, wt, tu, tv, tint);
        solidTex(x0 + t / 2f, h / 2f, zc, t, h, b.d, wt, tu, tv, tint);
        solidTex(x1 - t / 2f, h / 2f, zc, t, h, b.d, wt, tu, tv, tint);

        float gl = b.doorX - 0.6f;
        float gr = b.doorX + 0.6f;
        float join = Math.min(2.8f, h);
        Texture ft = b.shopfront ? Textures.get(Textures.Kind.SHOPFRONT) : wt;
        float ftu = b.shopfront ? 4f : tu;
        float ftv = b.shopfront ? 3f : tv;
        Color ftint = b.shopfront ? Color.WHITE : tint;
        solidTex((x0 + gl) / 2f, join / 2f, zf, gl - x0, join, t, ft, ftu, ftv, ftint);
        solidTex((gr + x1) / 2f, join / 2f, zf, x1 - gr, join, t, ft, ftu, ftv, ftint);
        solidTex(b.doorX, (2.15f + join) / 2f, zf, 1.2f, join - 2.15f, t, wt, tu, tv, tint);
        if (h > join + 0.01f) {
            solidTex(b.x, join + (h - join) / 2f, zf, b.w, h - join, t, wt, tu, tv, tint);
        }
        if (!b.fence) {
            visualTex(b.x, h + 0.1f, zc, b.w + 0.3f, 0.2f, b.d + 0.3f, Textures.get(Textures.Kind.ROOF), 2f, 2f, Color.WHITE);
        }
        visual(b.doorX, 2.32f, b.frontZ() - b.side * 0.8f, 2.4f, 0.12f, 1.8f, 0xB8B4A8);
        addDoor(new DoorEntity(this, b.id, b.doorX - 0.55f, zf, 1.1f, true, b.side > 0 ? -1 : 1, false, false));

        if (b.signRgb != 0 && b.sign != null) {
            Texture st = Textures.sign(b.sign, b.signRgb);
            float sw = Math.min(b.w - 1f, 8f);
            float sy = Math.min(h - 0.6f, 3.3f);
            signBoard(b.doorX, sy, b.frontZ() - b.side * 0.1f, sw, 0.85f, 0.16f, st, b.side > 0 ? -1 : 1);
            if (b.fence) {
                visual(b.doorX - sw / 2f, 1.7f, b.frontZ(), 0.12f, 3.4f, 0.12f, 0x3A3A3A);
                visual(b.doorX + sw / 2f, 1.7f, b.frontZ(), 0.12f, 3.4f, 0.12f, 0x3A3A3A);
            }
        }
        if (b.id == AreaId.HOME) {
            homeTowerOutside(b);
        }
    }

    /** Wieżowiec przy Królewskiej 1: balkony na jedenastu piętrach, numer, podwórze z trzepakiem. */
    private void homeTowerOutside(B b) {
        float zf = b.frontZ() - b.side * 0.15f;
        int storeys = 11;
        for (int floor = 1; floor < storeys; floor++) {
            float y = 0.3f + floor * 2.8f;
            for (int i = 0; i < 4; i++) {
                float bx = b.x - b.w / 2f + 3.5f + i * 5.6f;
                visual(bx, y + 0.5f, zf - b.side * 0.6f, 2.8f, 0.1f, 1.2f, 0xC0BCB0);
                visual(bx, y + 0.95f, zf - b.side * 1.2f, 2.8f, 1.0f, 0.08f, 0x9AA6AE);
                visual(bx - 1.4f, y + 0.95f, zf - b.side * 0.6f, 0.08f, 1.0f, 1.2f, 0x9AA6AE);
                visual(bx + 1.4f, y + 0.95f, zf - b.side * 0.6f, 0.08f, 1.0f, 1.2f, 0x9AA6AE);
            }
        }
        Texture num = Textures.sign("1", 0x30304A);
        signBoard(b.doorX + 1.6f, 2.9f, zf, 0.8f, 0.8f, 0.1f, num, b.side > 0 ? -1 : 1);

        float yz = b.backZ() + b.side * 8f;
        // trzepak
        solid(b.x - 7f, 1.0f, yz, 0.1f, 2.0f, 0.1f, 0x6A6A6A);
        solid(b.x - 1f, 1.0f, yz, 0.1f, 2.0f, 0.1f, 0x6A6A6A);
        visual(b.x - 4f, 1.95f, yz, 6.2f, 0.1f, 0.1f, 0x6A6A6A);
        visual(b.x - 4f, 1.55f, yz, 6.2f, 0.08f, 0.08f, 0x6A6A6A);
        addAction(b.x - 4f, 1.2f, yz, 7f, 2.4f, 1.6f,
                c -> Lang.pick("Trzepak", "Carpet-beating frame"),
                c -> {
                    c.state.mood = Math.min(100f, c.state.mood + 2f);
                    c.toast(Lang.pick("Podciągasz się kilka razy na trzepaku. Jak za dzieciaka.",
                            "You do a few pull-ups on the frame. Just like as a kid."));
                });
        // piaskownica i śmietnik
        visualTex(b.x + 7f, 0.1f, yz, 4f, 0.2f, 4f, Textures.get(Textures.Kind.DIRT), 2f, 2f, new Color(1f, 0.95f, 0.7f, 1f));
        solid(b.x + 7f, 0.16f, yz - 2.1f, 4.2f, 0.32f, 0.2f, 0x8A6A3A);
        solid(b.x + 7f, 0.16f, yz + 2.1f, 4.2f, 0.32f, 0.2f, 0x8A6A3A);
        solid(b.x + 13f, 0.6f, yz, 2.2f, 1.2f, 1.2f, 0x3A6A4A);
        for (int i = 0; i < 3; i++) {
            bench(b.x - 12f + i * 2.6f, yz - 1f);
        }
    }

    // --- osiedle z danych Michałowa ---

    private void estate() {
        Texture facade = Textures.get(Textures.Kind.FACADE);
        for (Michalow.Block b : Michalow.BLOCKS) {
            float h = b.storeys * 2.8f + 0.6f;
            float rad = b.yawDeg * MathUtils.degreesToRadians;
            float c = MathUtils.cos(rad);
            float sn = MathUtils.sin(rad);
            solidTexRotated(b.x, h / 2f, b.z, b.w, h, b.d, facade, 3f, 2.8f,
                    rgb(b.tint), b.yawDeg);
            visualTexRotated(b.x, h + 0.12f, b.z, b.w + 0.3f, 0.24f, b.d + 0.3f,
                    Textures.get(Textures.Kind.ROOF), 2f, 2f, Color.WHITE, b.yawDeg);

            float front = b.entranceSide * (b.d / 2f + 0.08f);
            int entrances = Math.max(1, Math.round(b.w / 15f));
            for (int e = 0; e < entrances; e++) {
                float localX = -b.w / 2f + b.w * (e + 0.5f) / entrances;
                float[] door = estatePoint(b, localX, front);
                visualRotated(door[0], 1.05f, door[1], 1.2f, 2.1f, 0.14f,
                        new Color(0.29f, 0.18f, 0.09f, 1f), b.yawDeg);
                float[] pad = estatePoint(b, localX, front + b.entranceSide * 0.92f);
                visualTexRotated(pad[0], 0.035f, pad[1], 2.4f, 0.025f, 1.8f,
                        Textures.get(Textures.Kind.PAVEMENT), 1f, 1f, Color.WHITE, b.yawDeg);
            }
            if (b.detailed) {
                int windows = Math.max(2, Math.round(b.w / 5.4f));
                for (int floor = 1; floor < b.storeys; floor++) {
                    float y = 0.3f + floor * 2.8f;
                    for (int i = 0; i < windows; i++) {
                        float localX = -b.w / 2f + b.w * (i + 0.5f) / windows;
                        float[] balcony = estatePoint(b, localX, front + b.entranceSide * 0.6f);
                        visualRotated(balcony[0], y + 0.5f, balcony[1], 2.4f, 0.1f, 1.2f,
                                new Color(0.75f, 0.74f, 0.69f, 1f), b.yawDeg);
                        float[] rail = estatePoint(b, localX, front + b.entranceSide * 1.2f);
                        visualRotated(rail[0], y + 0.95f, rail[1], 2.4f, 1.0f, 0.08f,
                                new Color(0.60f, 0.65f, 0.68f, 1f), b.yawDeg);
                    }
                }
            }
            if (b.number != null) {
                float[] number = estatePoint(b, -b.w / 2f + 1.8f, front + b.entranceSide * 0.1f);
                signBoard(number[0], 3.1f, number[1], 1.3f, 0.8f, 0.1f,
                        Textures.sign(b.number, 0x30304A), b.entranceSide > 0 ? 1 : -1);
            }
            float[] roofVent = estatePoint(b, b.w * 0.3f, 0f);
            visualRotated(roofVent[0], h + 0.5f, roofVent[1], 0.8f, 0.1f, 0.8f,
                    new Color(0.82f, 0.82f, 0.78f, 1f), b.yawDeg);
        }
    }

    /** Transformuje lokalny punkt elewacji/bloku do mapy świata. */
    private static float[] estatePoint(Michalow.Block b, float localX, float localZ) {
        float rad = b.yawDeg * MathUtils.degreesToRadians;
        float c = MathUtils.cos(rad);
        float sn = MathUtils.sin(rad);
        return new float[]{b.x + localX * c + localZ * sn,
                b.z - localX * sn + localZ * c};
    }

    /** Odcinki osiedlowych jezdni i jaśniejszych chodników z mapy referencyjnej. */
    /** Renderuje każdy odcinek grafu drogowego tą samą geometrią co minimapa. */
    private void estateRoads() {
        Texture asphalt = Textures.get(Textures.Kind.ASPHALT);
        Texture pavement = Textures.get(Textures.Kind.PAVEMENT);
        Texture verge = Textures.get(Textures.Kind.DIRT);
        for (Michalow.RoadSegment road : Michalow.ESTATE_ROADS) {
            float dx = road.x2 - road.x1;
            float dz = road.z2 - road.z1;
            float length = (float) Math.sqrt(dx * dx + dz * dz);
            if (length < 0.05f) continue;
            float yaw = MathUtils.atan2(-dz, dx) * MathUtils.radiansToDegrees;
            float mx = (road.x1 + road.x2) * 0.5f;
            float mz = (road.z1 + road.z2) * 0.5f;

            if (road.footway) {
                visualTexRotated(mx, 0.018f, mz, length + 0.35f, 0.024f, road.width,
                        pavement, 1.5f, 1.5f, Color.WHITE, yaw);
                continue;
            }

            visualTexRotated(mx, road.main ? 0.013f : 0.012f, mz,
                    length + Math.min(1.3f, road.width * 0.16f), 0.026f, road.width,
                    asphalt, 4f, 4f, Color.WHITE, yaw);

            // Krawężniki i chodniki pojawiają się przy ulicach publicznych,
            // natomiast drogi dojazdowe pozostają węższe i bez sztucznego chodnika.
            if (road.main) {
                for (int side = -1; side <= 1; side += 2) {
                    float offset = side * (road.width / 2f + 1.65f);
                    float[] sidewalk = estateRoadPoint(mx, mz, 0f, offset, yaw);
                    visualTexRotated(sidewalk[0], 0.021f, sidewalk[1], length + 0.7f,
                            0.032f, 1.55f, pavement, 1.5f, 1.5f,
                            new Color(0.94f, 0.92f, 0.86f, 1f), yaw);
                    float vergeOffset = side * (road.width / 2f + 3.2f);
                    float[] edge = estateRoadPoint(mx, mz, 0f, vergeOffset, yaw);
                    visualTexRotated(edge[0], 0.014f, edge[1], length + 0.6f,
                            0.022f, 1.25f, verge, 2f, 2f, VERGE_TINT, yaw);
                }
            } else if (road.width >= 5f) {
                for (int side = -1; side <= 1; side += 2) {
                    float[] shoulder = estateRoadPoint(mx, mz, 0f,
                            side * (road.width / 2f + 0.55f), yaw);
                    visualTexRotated(shoulder[0], 0.015f, shoulder[1], length + 0.35f,
                            0.02f, 0.55f, pavement, 1f, 1f,
                            new Color(0.78f, 0.76f, 0.69f, 1f), yaw);
                }
            }

            // Przerywana oś jezdni na szerszych ulicach osiedlowych.
            if (road.main && road.width >= 9f) {
                int marks = Math.max(1, (int) (length / 15f));
                for (int i = 0; i < marks; i++) {
                    float t = (i + 0.5f) / marks;
                    float x = road.x1 + dx * t;
                    float z = road.z1 + dz * t;
                    visualRotated(x, 0.034f, z, 2.8f, 0.008f, 0.12f,
                            new Color(0.88f, 0.87f, 0.80f, 1f), yaw);
                }
            }
        }
    }

    private static float[] estateRoadPoint(float x, float z, float localX, float localZ, float yawDeg) {
        float rad = yawDeg * MathUtils.degreesToRadians;
        return new float[]{x + localX * MathUtils.cos(rad) + localZ * MathUtils.sin(rad),
                z - localX * MathUtils.sin(rad) + localZ * MathUtils.cos(rad)};
    }

    /** Podwórka: trawniki, nieregularne żywopłoty, alejki i parkingi widoczne na zbliżeniu mapy. */
    private void estateCourtyards() {
        Texture grass = Textures.get(Textures.Kind.GRASS);
        for (Michalow.GreenPatch patch : Michalow.GREEN_PATCHES) {
            visualTexRotated(patch.x, 0.019f, patch.z, patch.w, 0.028f, patch.d,
                    grass, 3f, 3f, new Color(0.73f, 0.78f, 0.48f, 1f), patch.yawDeg);
            // Nieregularne pasy krzewów zamiast równego szpaleru drzew.
            float rad = patch.yawDeg * MathUtils.degreesToRadians;
            for (int i = 0; i < 4; i++) {
                float lx = -patch.w * 0.36f + i * patch.w * 0.24f;
                float lz = (i % 2 == 0 ? -1f : 1f) * patch.d * 0.40f;
                float[] p = estateRoadPoint(patch.x, patch.z, lx, lz, patch.yawDeg);
                visualRotated(p[0], 0.34f, p[1], 2.8f, 0.62f, 0.65f,
                        new Color(0.27f, 0.43f, 0.22f, 1f), patch.yawDeg);
            }
        }

        for (Michalow.ParkingLot lot : Michalow.PARKING_LOTS) {
            parkingLot(lot);
        }

        // Przejścia piesze między klatkami, przystankiem i parkingami.
        Texture paving = Textures.get(Textures.Kind.PAVEMENT);
        visualTexRotated(26f, 0.025f, 32f, 30f, 0.028f, 1.7f, paving, 1.5f, 1.5f, Color.WHITE, -18f);
        visualTexRotated(75f, 0.025f, 43f, 27f, 0.028f, 1.65f, paving, 1.5f, 1.5f, Color.WHITE, 24f);
        visualTexRotated(139f, 0.025f, 57f, 34f, 0.028f, 1.65f, paving, 1.5f, 1.5f, Color.WHITE, -13f);
        visualTexRotated(211f, 0.025f, 80f, 31f, 0.028f, 1.65f, paving, 1.5f, 1.5f, Color.WHITE, 25f);

        // Niskie żywopłoty oddzielają parkingi i chodniki od trawników.
        visualRotated(5f, 0.42f, -10f, 25f, 0.78f, 0.65f,
                new Color(0.25f, 0.39f, 0.20f, 1f), -10f);
        visualRotated(119f, 0.42f, -17f, 22f, 0.78f, 0.65f,
                new Color(0.25f, 0.39f, 0.20f, 1f), 7f);
        visualRotated(184f, 0.42f, 59f, 24f, 0.78f, 0.65f,
                new Color(0.25f, 0.39f, 0.20f, 1f), -8f);
        visualRotated(274f, 0.42f, 38f, 20f, 0.78f, 0.65f,
                new Color(0.25f, 0.39f, 0.20f, 1f), 6f);

        // Kilka grup drzew i ławek w prawdziwych wnętrzach kwartałów.
        float[][] trees = {
                {-17f, -28f, 0.88f}, {-2f, -16f, 0.82f}, {12f, -46f, 0.90f},
                {52f, -28f, 0.86f}, {69f, -50f, 0.92f}, {100f, -18f, 0.82f},
                {187f, -18f, 0.86f}, {207f, -49f, 0.90f}, {278f, -20f, 0.88f},
                {13f, 49f, 0.90f}, {48f, 60f, 0.84f}, {95f, 48f, 0.88f},
                {174f, 78f, 0.92f}, {195f, 90f, 0.82f}, {270f, 68f, 0.88f},
                {22f, 123f, 0.80f}, {224f, 132f, 0.84f}
        };
        for (float[] p : trees) {
            if (!Michalow.onBlock(p[0], p[1], 1f) && !Michalow.onStreet(p[0], p[1], 1f)
                    && !inParking(p[0], p[1]) && !inLandmark(p[0], p[1], 3f)) {
                tree(p[0], p[1], p[2]);
            }
        }
        bench(34f, 42f);
        bench(114f, -21f);
        bench(197f, 78f);
        bench(257f, -13f);
    }

    /** Parking z liniami stanowisk; każdy znak i obrys jest zgodny z kątem zatoki. */
    private void parkingLot(Michalow.ParkingLot lot) {
        visualTexRotated(lot.x, 0.024f, lot.z, lot.w, 0.028f, lot.d,
                Textures.get(Textures.Kind.ASPHALT), 4f, 4f,
                new Color(0.62f, 0.62f, 0.60f, 1f), lot.yawDeg);
        float step = lot.w / Math.max(1, lot.spaces);
        for (int i = 0; i <= lot.spaces; i++) {
            float localX = -lot.w / 2f + i * step;
            float[] line = estateRoadPoint(lot.x, lot.z, localX, 0f, lot.yawDeg);
            visualRotated(line[0], 0.045f, line[1], 0.075f, 0.012f, lot.d - 1.4f,
                    new Color(0.88f, 0.87f, 0.78f, 1f), lot.yawDeg);
        }
        // Krawężniki ograniczające parking.
        for (int side = -1; side <= 1; side += 2) {
            float[] edge = estateRoadPoint(lot.x, lot.z, 0f, side * lot.d / 2f, lot.yawDeg);
            visualRotated(edge[0], 0.11f, edge[1], lot.w, 0.14f, 0.22f,
                    new Color(0.70f, 0.70f, 0.66f, 1f), lot.yawDeg);
        }
    }

    // --- park, kościół, szkoły, kotłownia, garaże ---

    private void marketSquare() {
        float x = Michalow.MARKET_X;
        float z = Michalow.MARKET_Z;
        // Rynek i pierzeje: brukowany plac, ratusz, kamienice i mała infrastruktura.
        visualTex(x, 0.025f, z, 72f, 0.035f, 68f, Textures.get(Textures.Kind.PAVEMENT), 4f, 4f,
                new Color(0.76f, 0.72f, 0.64f, 1f));
        visualTex(x, 0.045f, z, 42f, 0.025f, 40f, Textures.get(Textures.Kind.CONCRETE), 3f, 3f,
                new Color(0.87f, 0.83f, 0.75f, 1f));
        // Ratusz przy północnej pierzei.
        solidTex(x, 4.2f, z + 24f, 15f, 8.4f, 12f, Textures.get(Textures.Kind.PLASTER), 2f, 2f,
                new Color(0.86f, 0.79f, 0.65f, 1f));
        visualTex(x, 8.55f, z + 24f, 15.6f, 0.45f, 12.6f, Textures.get(Textures.Kind.ROOF), 2f, 2f, Color.WHITE);
        solidTex(x, 11.6f, z + 24f, 4.2f, 6.2f, 4.2f, Textures.get(Textures.Kind.PLASTER), 1f, 1f,
                new Color(0.86f, 0.79f, 0.65f, 1f));
        visualTex(x, 15f, z + 24f, 4.5f, 0.35f, 4.5f, Textures.get(Textures.Kind.ROOF), 1f, 1f, Color.WHITE);
        for (int i = -2; i <= 2; i++) {
            visual(x + i * 2.4f, 2.5f, z + 17.85f, 1.1f, 1.6f, 0.08f, 0x536A78);
        }
        signBoard(x, 3.2f, z + 17.7f, 6.5f, 0.8f, 0.12f,
                Textures.sign("RATUSZ", 0x303C4A), -1);

        // Niskie kamienice w pierzejach rynku.
        for (int i = 0; i < 4; i++) {
            float bx = x - 34f + i * 22f;
            solidTex(bx, 5f, z - 34f, 16f, 10f, 8f,
                    Textures.get(i % 2 == 0 ? Textures.Kind.PLASTER : Textures.Kind.BRICK), 2f, 2f,
                    new Color(0.76f + i * 0.025f, 0.68f + i * 0.02f, 0.56f + i * 0.025f, 1f));
            visualTex(bx, 10.15f, z - 34f, 16.4f, 0.3f, 8.4f, Textures.get(Textures.Kind.ROOF), 2f, 2f, Color.WHITE);
            for (int w = -1; w <= 1; w++) {
                visual(bx + w * 4.3f, 6.5f, z - 29.85f, 1.5f, 1.7f, 0.08f, 0x687D8A);
            }
        }
        solid(x, 0.22f, z, 3.2f, 0.44f, 3.2f, 0x8A8A82);
        visual(x, 0.48f, z, 2.4f, 0.08f, 2.4f, 0x54849A);
        for (int i = 0; i < 4; i++) {
            bench(x - 22f + i * 14.5f, z - 18f);
            lamp(x - 30f + i * 20f, z + 1f, 90f);
        }
        for (int i = 0; i < 3; i++) {
            float sx = x - 20f + i * 20f;
            solid(sx, 1.1f, z + 12f, 4.2f, 2.2f, 2.6f, 0x725032 + i * 0x080604);
            visual(sx, 2.25f, z + 12f, 4.4f, 0.12f, 2.8f, 0x9E3D2D);
        }
        signBoard(x - 24f, 2.8f, z - 5f, 7f, 0.9f, 0.14f,
                Textures.sign("RYNEK RADOM", 0x3A4A42), -1);
        // Uliczny muzyk: futerał i gitara obok miejsca interakcji.
        visual(x - 25f, 0.18f, z - 10f, 0.52f, 0.08f, 0.82f, 0x814A24);
        visual(x - 25f, 0.62f, z - 10f, 0.12f, 0.86f, 0.12f, 0x6A3A1E);
        visual(x - 25f, 0.98f, z - 10f, 0.1f, 0.4f, 0.1f, 0x9A7A4A);
        addAction(x - 25f, 1f, z - 13f, 4.2f, 2f, 3.2f,
                c -> Lang.pick("Występ uliczny na Rynku: zagraj na gitarze", "Street performance: play guitar on the market"),
                c -> c.open(new MarketPerformancePanel(c)));
    }

    private void raceStartLine() {
        float z = Michalow.ZOLKIEWSKIEGO_Z;
        for (int i = 0; i < 8; i++) {
            visual(-18f + i * 0.5f, 0.04f, z, 0.35f, 0.012f, 3.6f, i % 2 == 0 ? 0xF0F0E8 : 0x202020);
        }
        signBoard(-17f, 2.7f, z - 6f, 5.2f, 0.8f, 0.14f,
                Textures.sign("NOCNY SPRINT", 0x7A2020), -1);
    }

    private void fallingLeaves() {
        Random random = new Random(20020923);
        for (int i = 0; i < 34; i++) {
            Model model = leafModels[i % leafModels.length];
            ModelInstance instance = new ModelInstance(model);
            float x = Michalow.WEST + 8f + random.nextFloat() * (Michalow.EAST - Michalow.WEST - 16f);
            float z = Michalow.NORTH + 8f + random.nextFloat() * (Michalow.SOUTH - Michalow.NORTH - 16f);
            fallingLeaves.add(new Leaf(instance, x, z, random.nextFloat() * 6f, 0.55f + random.nextFloat() * 0.8f));
        }
    }

    private void updateFallingLeaves(float dt) {
        for (Leaf leaf : fallingLeaves) {
            leaf.phase += dt * leaf.speed;
            float drop = (leaf.phase * 0.42f) % 5.2f;
            float y = 5.4f - drop;
            float x = leaf.x + MathUtils.sin(leaf.phase * 0.72f) * 1.4f;
            float z = leaf.z + MathUtils.cos(leaf.phase * 0.51f) * 1.2f;
            leaf.model.transform.idt().setToTranslation(x, y, z)
                    .rotate(Vector3.Y, leaf.phase * 52f).rotate(Vector3.X, MathUtils.sin(leaf.phase) * 18f);
        }
    }

    private void landmarks() {
        // Park Michałów ze stawem i alejkami, na północ od Królowej Jadwigi
        visualTex(Michalow.PARK_X, 0.02f, Michalow.PARK_Z, 64f, 0.03f, 46f,
                Textures.get(Textures.Kind.GRASS), 3f, 3f, new Color(0.56f, 0.60f, 0.40f, 1f));
        visualTex(Michalow.PARK_X + 12f, 0.03f, Michalow.PARK_Z + 6f, 20f, 0.04f, 12f,
                Textures.get(Textures.Kind.METAL), 4f, 4f, new Color(0.30f, 0.46f, 0.60f, 1f));
        visualTex(Michalow.PARK_X, 0.028f, Michalow.PARK_Z - 14f, 60f, 0.035f, 2.4f,
                Textures.get(Textures.Kind.PAVEMENT), 1.5f, 1.5f, new Color(0.92f, 0.9f, 0.84f, 1f));
        for (int i = 0; i < 12; i++) {
            float a = i * 30f;
            tree(Michalow.PARK_X + MathUtils.cosDeg(a) * (14f + (i % 3) * 8f),
                    Michalow.PARK_Z + MathUtils.sinDeg(a) * (12f + (i % 4) * 4f), 1.0f + (i % 3) * 0.12f);
        }
        for (int i = 0; i < 4; i++) {
            bench(Michalow.PARK_X - 22f + i * 14f, Michalow.PARK_Z - 16f);
        }
        signBoard(Michalow.PARK_X - 24f, 2.6f, Michalow.PARK_Z - 22f, 6f, 0.8f, 0.16f,
                Textures.sign("PARK MICHALOW", 0x1E5A2A), 1);

        // kościół parafialny między Królowej Jadwigi a Królewską
        solidTex(Michalow.KOSCIOL_X, 7f, Michalow.KOSCIOL_Z, 24f, 14f, 30f,
                Textures.get(Textures.Kind.PLASTER), 2.5f, 2.5f, new Color(0.93f, 0.89f, 0.80f, 1f));
        solidTex(Michalow.KOSCIOL_X - 9f, 15f, Michalow.KOSCIOL_Z - 12f, 8f, 30f, 8f,
                Textures.get(Textures.Kind.PLASTER), 2.5f, 2.5f, new Color(0.93f, 0.89f, 0.80f, 1f));
        visual(Michalow.KOSCIOL_X - 9f, 31f, Michalow.KOSCIOL_Z - 12f, 1.2f, 3f, 1.2f, 0xC8B870);
        visual(Michalow.KOSCIOL_X - 9f, 33f, Michalow.KOSCIOL_Z - 12f, 0.9f, 0.18f, 0.18f, 0xC8B870);
        visualTex(Michalow.KOSCIOL_X, 14.2f, Michalow.KOSCIOL_Z, 24.4f, 0.3f, 30.4f,
                Textures.get(Textures.Kind.ROOF), 2f, 2f, Color.WHITE);

        // PSP nr 3 im. Jana Długosza — na południe od zakrętu Królewskiej
        solidTex(236f, 5f, 70f, 60f, 10f, 18f, Textures.get(Textures.Kind.PANEL), 2.5f, 2.5f,
                new Color(0.90f, 0.86f, 0.72f, 1f));
        visualTex(236f, 10.2f, 70f, 60.4f, 0.26f, 18.4f, Textures.get(Textures.Kind.ROOF), 2f, 2f, Color.WHITE);
        signBoard(236f, 6.2f, 60.8f, 12f, 1f, 0.2f, Textures.sign("PSP NR 3 IM. JANA DLUGOSZA", 0x2A4A8A), -1);
        boisko(236f, 90f);

        // PSP nr 30 im. Królowej Jadwigi — na północy
        solidTex(180f, 5f, -121f, 60f, 10f, 18f, Textures.get(Textures.Kind.PANEL), 2.5f, 2.5f,
                new Color(0.90f, 0.88f, 0.76f, 1f));
        visualTex(180f, 10.2f, -121f, 60.4f, 0.26f, 18.4f, Textures.get(Textures.Kind.ROOF), 2f, 2f, Color.WHITE);
        signBoard(180f, 6.2f, -111.8f, 12f, 1f, 0.2f, Textures.sign("PSP NR 30 IM. KROLOWEJ JADWIGI", 0x2A4A8A), 1);

        // kotłownia osiedlowa z kominem
        solidTex(40f, 4f, 118f, 18f, 8f, 12f, Textures.get(Textures.Kind.BRICK), 2f, 2f,
                new Color(0.84f, 0.76f, 0.68f, 1f));
        for (int i = 0; i < 6; i++) {
            solidTex(46f, 8f + i * 5f, 121f, 2.4f - i * 0.12f, 5f, 2.4f - i * 0.12f,
                    Textures.get(Textures.Kind.BRICK), 1f, 1f, new Color(0.8f, 0.5f, 0.4f, 1f));
        }
        // blaszane garaże przy uliczce dojazdowej za blokami
        for (int i = 0; i < 12; i++) {
            float gx = 36f + i * 3.4f;
            solidTex(gx, 1.3f, Michalow.DOJAZD_Z + 6.5f, 3.2f, 2.6f, 5.4f, Textures.get(Textures.Kind.METAL), 1.2f, 1.2f,
                    new Color(0.6f + (i % 4) * 0.09f, 0.66f, 0.62f, 1f));
            visual(gx, 1.2f, Michalow.DOJAZD_Z + 3.75f, 2.8f, 2.2f, 0.06f, 0x6A6A60);
        }
        // plac zabaw między blokami przy Królewskiej
        float px = 170f;
        float pz = 40f;
        solid(px, 0.6f, pz, 3.2f, 0.16f, 3.2f, 0xC8B070);
        solid(px + 2.6f, 1.0f, pz, 0.12f, 2.0f, 0.12f, 0xB04040);
        solid(px - 2.6f, 1.0f, pz, 0.12f, 2.0f, 0.12f, 0xB04040);
        visual(px, 2.0f, pz, 5.4f, 0.12f, 0.12f, 0xB04040);
        visual(px - 1f, 1.3f, pz, 0.5f, 0.08f, 0.9f, 0x6A4A2A);
        visual(px + 1f, 1.3f, pz, 0.5f, 0.08f, 0.9f, 0x6A4A2A);
        visualTex(px, 0.04f, pz + 5f, 8f, 0.02f, 6f, Textures.get(Textures.Kind.DIRT), 2f, 2f,
                new Color(1f, 0.95f, 0.72f, 1f));
    }

    /** Pływalnia Delfin przy Piastowskiej 17 oraz pobliskie targowisko osiedlowe. */
    private void poolAndMarketplace() {
        float px = Michalow.POOL_X;
        float pz = Michalow.POOL_Z;
        // Hala krytej pływalni z wysokim dachem, pasem okien i dużą bryłą sportową.
        solidTex(px, 3.45f, pz, 39f, 6.9f, 23f, Textures.get(Textures.Kind.PANEL), 2.8f, 2.8f,
                new Color(0.82f, 0.82f, 0.77f, 1f));
        visualTex(px, 7.05f, pz, 39.8f, 0.32f, 23.8f, Textures.get(Textures.Kind.ROOF), 2f, 2f, Color.WHITE);
        // Duże przeszklenie hali pływackiej od strony dojścia.
        for (int i = 0; i < 7; i++) {
            float wx = px - 15f + i * 5f;
            visual(wx, 3.8f, pz + 11.62f, 3.8f, 2.8f, 0.08f, 0x7294A0);
            visual(wx, 3.8f, pz - 11.62f, 3.8f, 2.8f, 0.08f, 0x7294A0);
        }
        // Niebieska niecka widoczna za pasem okien, sześć torów po 25 m.
        visual(px, 0.62f, pz, 29f, 0.08f, 13f, 0x3E91A8);
        for (int i = -2; i <= 3; i++) {
            visual(px - 12f + i * 4.8f, 0.68f, pz, 0.055f, 0.012f, 12.2f, 0xE8E6D8);
        }
        // Wejście i napis nad drzwiami.
        visual(px, 1.65f, pz + 11.75f, 3.4f, 2.8f, 0.12f, 0x4A5960);
        signBoard(px, 6.0f, pz + 11.85f, 10.5f, 1.0f, 0.16f,
                Textures.sign("MOSiR DELFIN", 0x2E6684), -1);
        visualTex(px, 0.025f, pz + 17f, 34f, 0.025f, 7f,
                Textures.get(Textures.Kind.PAVEMENT), 2f, 2f, Color.WHITE);
        // Ogrodzenie i parking przed halą.
        for (int i = 0; i < 8; i++) {
            float x = px - 22f + i * 6.2f;
            visual(x, 0.8f, pz + 20f, 0.08f, 1.6f, 0.08f, 0x6A7478);
        }
        visualTexRotated(px + 23f, 0.025f, pz + 5f, 12f, 0.03f, 22f,
                Textures.get(Textures.Kind.ASPHALT), 3f, 3f, Color.WHITE, -2f);

        // Targowisko osiedlowe Michałów: otwarty plac z kramami, daszkami i przejściami.
        float tx = Michalow.TARGOWISKO_X;
        float tz = Michalow.TARGOWISKO_Z;
        visualTex(tx, 0.025f, tz, 43f, 0.03f, 28f, Textures.get(Textures.Kind.PAVEMENT), 3f, 3f,
                new Color(0.84f, 0.81f, 0.72f, 1f));
        for (int row = 0; row < 2; row++) {
            for (int stall = 0; stall < 5; stall++) {
                float x = tx - 16f + stall * 8f;
                float z = tz - 6.5f + row * 13f;
                visual(x, 1.15f, z, 5.4f, 2.1f, 3.2f, row == 0 ? 0xD5C9AE : 0xC8D0BA);
                visual(x, 2.28f, z, 5.9f, 0.18f, 3.7f,
                        ((stall + row) % 2 == 0) ? 0x9E4939 : 0x3E687E);
                // Skrzynki i pojemniki z towarem na ladach.
                for (int crate = -1; crate <= 1; crate++) {
                    visual(x + crate * 1.35f, 0.78f, z, 0.9f, 0.45f, 0.72f,
                            crate == 0 ? 0x8A6840 : 0x6E7740);
                }
            }
        }
        signBoard(tx, 2.9f, tz - 15f, 12f, 0.9f, 0.15f,
                Textures.sign("TARGOWISKO MICHAŁÓW", 0x435A44), 1);
        for (int i = 0; i < 5; i++) {
            lamp(tx - 20f + i * 10f, tz + 15f, 180f);
        }
        for (int i = 0; i < 3; i++) {
            bench(tx - 13f + i * 13f, tz + 17f);
        }
    }

    private void boisko(float x, float z) {
        visualTex(x, 0.02f, z, 32f, 0.03f, 18f, Textures.get(Textures.Kind.ASPHALT), 4f, 4f,
                new Color(0.84f, 0.84f, 0.9f, 1f));
        visual(x - 14f, 1.6f, z, 0.14f, 3.2f, 0.14f, 0xE8E8E8);
        visual(x + 14f, 1.6f, z, 0.14f, 3.2f, 0.14f, 0xE8E8E8);
        visual(x - 14f, 3.2f, z, 0.14f, 0.14f, 3.6f, 0xE8E8E8);
        visual(x + 14f, 3.2f, z, 0.14f, 0.14f, 3.6f, 0xE8E8E8);
    }

    // --- zieleń, latarnie, auta ---

    /** Drzewo ze wspólnego modelu: korona z kul, pień z walca. */
    private void tree(float x, float z, float scale) {
        int v = Math.abs((int) (x * 7f + z * 13f)) % treeModels.length;
        addDecor(treeModels[v], x, 0f, z, (x * 37f) % 360f, scale, 5.2f * scale, 6.2f * scale);
        shadow(x, z, 3.2f * scale, 3.2f * scale, 0.3f);
        collide(x, 1.2f * scale, z, 0.5f, 2.4f * scale, 0.5f);
    }

    private void bench(float x, float z) {
        solid(x, 0.45f, z, 1.8f, 0.1f, 0.5f, 0x6A4A2A);
        solid(x, 0.75f, z - 0.22f, 1.8f, 0.5f, 0.08f, 0x6A4A2A);
        solid(x - 0.8f, 0.22f, z, 0.1f, 0.45f, 0.5f, 0x4A4A4A);
        solid(x + 0.8f, 0.22f, z, 0.1f, 0.45f, 0.5f, 0x4A4A4A);
    }

    private void lamp(float x, float z, float yaw) {
        addDecor(lampModel, x, 0f, z, yaw, 1f, 2.6f, 6.4f);
        collide(x, 3.1f, z, 0.3f, 6.2f, 0.3f);
    }

    /** Pudła już postawionych aut — żeby nie wstawić drugiego w to samo miejsce. */
    private final ArrayList<float[]> parkedBoxes = new ArrayList<float[]>();

    /**
     * Stawia zaparkowane auto, ale tylko gdy miejsce jest wolne: poza budynkiem, poza blokiem
     * i poza innym autem. Zwraca false, gdy miejsce odpada — wcześniej auta wjeżdżały w elewacje
     * sklepów przy Królowej Jadwigi i stały jedno w drugim na uliczce dojazdowej.
     */
    private boolean parkedCar(float x, float z, int color, int dir) {
        return parkedCarRotated(x, z, color, dir > 0 ? 0f : 180f);
    }

    /** Parkuje model z prawidłowym obrysem także w skośnych zatokach osiedlowych. */
    private boolean parkedCarRotated(float x, float z, int color, float yawDeg) {
        float rad = yawDeg * MathUtils.degreesToRadians;
        float hx = Math.abs(MathUtils.cos(rad)) * 2.15f + Math.abs(MathUtils.sin(rad)) * 0.9f;
        float hz = Math.abs(MathUtils.sin(rad)) * 2.15f + Math.abs(MathUtils.cos(rad)) * 0.9f;
        if (nearBuilding(x, z, 1.2f) || Michalow.onBlock(x, z, Math.max(hx, hz)) || inLandmark(x, z, 3f)) {
            return false;
        }
        for (float[] p : parkedBoxes) {
            if (Math.abs(x - p[0]) < hx + p[2] && Math.abs(z - p[1]) < hz + p[3]) {
                return false;
            }
        }
        parkedBoxes.add(new float[]{x, z, hx, hz});
        Vehicle v = new Vehicle(color);
        v.place(x, z, yawDeg);
        decorCars.add(v);
        collide(x, 0.75f, z, hx * 2f, 1.5f, hz * 2f);
        return true;
    }

    private boolean nearBuilding(float x, float z, float margin) {
        for (B b : BUILDINGS) {
            float z0 = Math.min(b.frontZ(), b.backZ());
            float z1 = Math.max(b.frontZ(), b.backZ());
            if (x > b.x - b.w / 2f - margin && x < b.x + b.w / 2f + margin && z > z0 - margin && z < z1 + margin) {
                return true;
            }
        }
        return false;
    }

    private void scenery() {
        Random r = new Random(2002);
        // drzewa wzdłuż Królewskiej i Królowej Jadwigi
        for (float x = 8f; x < Michalow.KROLEWSKA_BEND_X; x += 11f) {
            for (int side = -1; side <= 1; side += 2) {
                float tx = x + r.nextFloat() * 3f;
                float tz = Michalow.KROLEWSKA_Z + side * 6.4f;
                if (!Michalow.onStreet(tx, tz, 1.5f) && !Michalow.onBlock(tx, tz, 3f) && !nearBuilding(tx, tz, 4f)) {
                    tree(tx, tz, 0.78f + r.nextFloat() * 0.35f);
                }
            }
        }
        for (float x = -30f; x < 320f; x += 14f) {
            float tz = Michalow.JADWIGI_Z + 8.4f;
            if (!Michalow.onBlock(x, tz, 3f) && !nearBuilding(x, tz, 5f)) {
                tree(x + r.nextFloat() * 3f, tz, 0.85f + r.nextFloat() * 0.4f);
            }
        }
        // zieleń między blokami
        for (int i = 0; i < 110; i++) {
            float x = Michalow.WEST + r.nextFloat() * (Michalow.EAST - Michalow.WEST);
            float z = Michalow.NORTH + r.nextFloat() * (Michalow.SOUTH - Michalow.NORTH);
            if (!Michalow.onStreet(x, z, 5f) && !Michalow.onBlock(x, z, 5f) && !nearBuilding(x, z, 6f)
                    && !inPark(x, z) && !inParking(x, z) && !inLandmark(x, z, 3f)) {
                tree(x, z, 0.78f + r.nextFloat() * 0.5f);
            }
        }
        // latarnie
        for (float x = 8f; x < Michalow.KROLEWSKA_BEND_X; x += 26f) {
            lamp(x, Michalow.KROLEWSKA_Z + 5.4f, 180f);
        }
        for (float x = -30f; x < 325f; x += 28f) {
            lamp(x, Michalow.JADWIGI_Z + 6.4f, 180f);
            lamp(x + 14f, Michalow.JADWIGI_Z - 6.4f, 0f);
        }
        for (float x = -40f; x < 355f; x += 30f) {
            lamp(x, Michalow.ZOLKIEWSKIEGO_Z - 8.8f, 0f);
        }
        // ławki i kosze pod blokami przy Królewskiej
        for (float x = 36f; x < 185f; x += 26f) {
            bench(x, Michalow.KROLEWSKA_Z + 6.2f);
            solid(x + 2.4f, 0.3f, Michalow.KROLEWSKA_Z + 6.2f, 0.5f, 0.6f, 0.5f, 0x3A5A3A);
        }
        // zaparkowane auta w zatoczkach
        int[] colors = {0xB8B8B8, 0x3A5A8A, 0x6A8A4A, 0xA08040, 0x2A2A2A, 0x8A3A3A, 0xD8D0B0, 0x5A6A7A};
        int k = 0;
        for (float x = 34f; x < 186f; x += 11.5f) {
            if (Math.abs(x - 46f) < 6f) {
                continue;
            }
            parkedCar(x, Michalow.KROLEWSKA_Z + 9.6f, colors[k % colors.length], 1);
            k++;
        }
        for (float x = 88f; x < 160f; x += 11.5f) {
            parkedCar(x, Michalow.JADWIGI_Z - 6.5f, colors[(k++) % colors.length], -1);
        }
        for (int i = 0; i < 8; i++) {
            parkedCar(38f + i * 5.6f, Michalow.DOJAZD_Z + 1.8f, colors[(k++) % colors.length], -1);
        }
        // Samochody również zajmują część stanowisk z nowych parkingów wewnątrz kwartałów.
        for (Michalow.ParkingLot lot : Michalow.PARKING_LOTS) {
            int occupied = Math.max(1, Math.min(3, lot.spaces / 4));
            for (int i = 0; i < occupied; i++) {
                float localX = -lot.w / 2f + lot.w * (i + 0.5f) / occupied;
                float[] p = estateRoadPoint(lot.x, lot.z, localX, 0f, lot.yawDeg);
                parkedCarRotated(p[0], p[1], colors[(k++) % colors.length], lot.yawDeg + 90f);
            }
        }
        // przystanek autobusowy przy Królowej Jadwigi i budka telefoniczna
        float bx = 70f;
        float bz = Michalow.JADWIGI_Z + 7.6f;
        solid(bx, 1.2f, bz, 3.4f, 0.1f, 1.5f, 0x4A6A8A);
        visual(bx, 0.95f, bz + 0.7f, 3.4f, 1.9f, 0.06f, 0xB0C8D8);
        solid(bx - 1.7f, 1.15f, bz, 0.09f, 2.3f, 0.09f, 0x303030);
        solid(bx + 1.7f, 1.15f, bz, 0.09f, 2.3f, 0.09f, 0x303030);
        bench(bx, bz - 0.4f);
        visual(bx - 3.4f, 1.3f, bz - 0.2f, 0.1f, 2.6f, 0.1f, 0x6A6A6A);
        visual(bx - 3.4f, 2.3f, bz - 0.2f, 0.8f, 0.5f, 0.1f, 0xD8C020);
        solid(bx - 7f, 1.1f, bz - 0.2f, 1.0f, 2.2f, 1.0f, 0x2A4A8A);
        visual(bx - 7f, 1.35f, bz - 0.7f, 0.8f, 1.4f, 0.04f, 0xA8C8D8);
        addAction(bx - 7f, 1.1f, bz - 0.2f, 1.8f, 2.4f, 1.8f,
                c -> Lang.pick("Budka telefoniczna (na kartę)", "Phone box (card)"),
                c -> c.toast(Lang.pick("Masz komórkę w kieszeni — budka nie jest ci potrzebna.",
                        "You have a mobile in your pocket — you do not need the box.")));
        // kałuże na jezdni
        for (int i = 0; i < 14; i++) {
            float x = Michalow.WEST + r.nextFloat() * (Michalow.EAST - Michalow.WEST);
            float z = r.nextBoolean() ? Michalow.KROLEWSKA_Z : Michalow.JADWIGI_Z;
            visual(x, 0.028f, z + (r.nextFloat() - 0.5f) * 6f, 1.5f + r.nextFloat() * 2.5f, 0.004f,
                    1f + r.nextFloat() * 1.6f, 0x2A3038);
        }
    }

    /** Strefy pływalni i targowiska są wolne od losowych drzew i zaparkowanych aut. */
    private boolean inLandmark(float x, float z, float margin) {
        boolean pool = Math.abs(x - Michalow.POOL_X) < 20f + margin
                && Math.abs(z - Michalow.POOL_Z) < 12f + margin;
        boolean market = Math.abs(x - Michalow.TARGOWISKO_X) < 21.5f + margin
                && Math.abs(z - Michalow.TARGOWISKO_Z) < 14f + margin;
        return pool || market;
    }

    private boolean inParking(float x, float z) {
        for (Michalow.ParkingLot lot : Michalow.PARKING_LOTS) {
            float rad = lot.yawDeg * MathUtils.degreesToRadians;
            float dx = x - lot.x;
            float dz = z - lot.z;
            float localX = dx * MathUtils.cos(rad) - dz * MathUtils.sin(rad);
            float localZ = dx * MathUtils.sin(rad) + dz * MathUtils.cos(rad);
            if (Math.abs(localX) < lot.w / 2f && Math.abs(localZ) < lot.d / 2f) return true;
        }
        return false;
    }

    private boolean inPark(float x, float z) {
        return Math.abs(x - Michalow.PARK_X) < 34f && Math.abs(z - Michalow.PARK_Z) < 26f;
    }

    private void gasStation() {
        visual(PUMP_X, 4.3f, PUMP_Z + 4f, 15f, 0.35f, 9f, 0xD04030);
        visual(PUMP_X, 4.1f, PUMP_Z - 0.4f, 15f, 0.4f, 0.12f, 0xF0F0F0);
        solid(PUMP_X - 6.5f, 2.1f, PUMP_Z + 7f, 0.42f, 4.2f, 0.42f, 0xC8C8C8);
        solid(PUMP_X + 6.5f, 2.1f, PUMP_Z + 7f, 0.42f, 4.2f, 0.42f, 0xC8C8C8);
        solid(PUMP_X - 3.5f, 0.8f, PUMP_Z, 0.65f, 1.65f, 0.55f, 0xE8E8E8);
        solid(PUMP_X + 3.5f, 0.8f, PUMP_Z, 0.65f, 1.65f, 0.55f, 0xE8E8E8);
        visualTex(PUMP_X, 0.04f, PUMP_Z + 4f, 15f, 0.02f, 9f, Textures.get(Textures.Kind.CONCRETE), 2f, 2f, Color.WHITE);
        solidTex(PUMP_X + 9f, 1.5f, PUMP_Z + 9f, 5f, 3f, 5f, Textures.get(Textures.Kind.BRICK), 2f, 2f,
                new Color(0.9f, 0.85f, 0.8f, 1f));
        Texture sign = Textures.sign("CPN", 0x1A5A2A);
        signBoard(PUMP_X, 5.4f, PUMP_Z - 0.6f, 5f, 1.1f, 0.2f, sign, -1);
        addAction(PUMP_X, 0.9f, PUMP_Z, 11f, 1.9f, 2f,
                c -> Lang.pick("Dystrybutor: tankuj (Pb95 ", "Fuel pump (Pb95 ") + Money.fmt(Money.FUEL_PER_LITRE) + "/l)",
                c -> c.open(new FuelPanel(c)));
    }

    // --- ruch i przechodnie ---

    private void life() {
        int[] colors = {0x3A5A8A, 0xB8B8B8, 0x6A8A4A, 0xA08040, 0x8A3A3A, 0x5A6A7A, 0x9A9AA0, 0x404848};
        // Królowej Jadwigi
        addTraffic(colors[0], true, -20f, Michalow.JADWIGI_Z + 2.4f, Michalow.WEST, Michalow.EAST, 1, 9f);
        addTraffic(colors[1], true, 220f, Michalow.JADWIGI_Z + 2.4f, Michalow.WEST, Michalow.EAST, 1, 7.5f);
        addTraffic(colors[2], true, 400f, Michalow.JADWIGI_Z - 2.4f, Michalow.WEST, Michalow.EAST, -1, 8.5f);
        // Żółkiewskiego
        addTraffic(colors[3], true, 60f, Michalow.ZOLKIEWSKIEGO_Z + 3.6f, Michalow.WEST, Michalow.EAST, 1, 12f);
        addTraffic(colors[4], true, 380f, Michalow.ZOLKIEWSKIEGO_Z - 3.6f, Michalow.WEST, Michalow.EAST, -1, 11f);
        // Królewska i Mieszka I
        addTraffic(colors[5], true, 120f, Michalow.KROLEWSKA_Z + 1.8f, 0f, Michalow.KROLEWSKA_BEND_X, 1, 6f);
        addTraffic(colors[6], false, -60f, Michalow.MIESZKA_X - 2.4f, Michalow.NORTH, Michalow.SOUTH, 1, 9f);
        addTraffic(colors[7], false, 120f, Michalow.MIESZKA_X + 2.4f, Michalow.NORTH, Michalow.SOUTH, -1, 8f);

        int[] shirts = {0xB04040, 0x4070B0, 0x40A060, 0xC0A040, 0x8060A0, 0xA06040, 0x606080, 0x904060, 0x50708A, 0xA87050};
        float[][] routes = {
                {20f, Michalow.KROLEWSKA_Z + 5.6f, 0f, 300f},
                {140f, Michalow.KROLEWSKA_Z + 5.6f, 0f, 300f},
                {90f, Michalow.KROLEWSKA_Z - 5.6f, 0f, 300f},
                {230f, Michalow.KROLEWSKA_Z - 5.6f, 0f, 300f},
                {60f, Michalow.JADWIGI_Z + 7.2f, -40f, 540f},
                {200f, Michalow.JADWIGI_Z + 7.2f, -40f, 540f},
                {320f, Michalow.JADWIGI_Z - 7.2f, -40f, 540f},
                {440f, Michalow.JADWIGI_Z - 7.2f, -40f, 540f},
                {180f, Michalow.SOBIESKIEGO_Z - 5.6f, 120f, 540f},
                {380f, Michalow.JAGIELLONSKA_Z + 5.6f, 300f, 520f},
        };
        for (int i = 0; i < routes.length; i++) {
            Walker w = new Walker(new Humanoid(shirts[i]), routes[i][0], routes[i][1],
                    i % 3 == 0 ? -1 : 1, 1.05f + (i % 3) * 0.22f, routes[i][2], routes[i][3]);
            w.solid.set(new Vector3(w.x - 0.3f, 0f, w.z - 0.3f), new Vector3(w.x + 0.3f, 1.8f, w.z + 0.3f));
            collision.addSolid(w.solid);
            walkers.add(w);
        }
    }

    private void addTraffic(int color, boolean horizontal, float t, float lane, float from, float to, int dir, float speed) {
        Traffic tr = new Traffic(new Vehicle(color), horizontal, t, lane, from, to, dir, speed);
        tr.solid.set(new Vector3(tr.x() - 2.15f, 0f, tr.z() - 0.9f), new Vector3(tr.x() + 2.15f, 1.5f, tr.z() + 0.9f));
        collision.addSolid(tr.solid);
        traffic.add(tr);
    }

    @Override
    protected void updateExtra(GameContext c, float dt) {
        CarState car = c.state.car;
        car.normalize();
        // siedząc w środku nie rysujemy karoserii: kamera jest w jej wnętrzu i zasłaniała cały obraz
        carVisible = car.mechanicReadyDay < 0 && !c.driving;
        carX = car.x;
        carZ = car.z;
        float deg = car.heading * MathUtils.radiansToDegrees;
        playerCar.place(car.x, car.z, deg);
        playerCar.setDoorState(car);
        updateCarActions(car);
        updateFallingLeaves(dt);
        StreetRaceSystem.update(c, dt);
        float hx = Math.abs(MathUtils.cos(car.heading)) * 2.15f + Math.abs(MathUtils.sin(car.heading)) * 0.85f + 0.6f;
        float hz = Math.abs(MathUtils.sin(car.heading)) * 2.15f + Math.abs(MathUtils.cos(car.heading)) * 0.85f + 0.6f;
        carAction.setBox(car.x, 0.9f, car.z, hx * 2f, 1.8f, hz * 2f);

        stream(c);

        boolean night = c.state.hour() >= 22 || c.state.hour() < 6;
        for (Traffic tr : traffic) {
            boolean blocked = false;
            if (carVisible) {
                float dLane = tr.horizontal ? Math.abs(car.z - tr.lane) : Math.abs(car.x - tr.lane);
                if (dLane < 2.2f) {
                    float gap = ((tr.horizontal ? car.x : car.z) - tr.t) * tr.dir;
                    blocked = gap > 0f && gap < 16f;
                }
            }
            for (Traffic o : traffic) {
                if (o != tr && o.dir == tr.dir && o.horizontal == tr.horizontal && Math.abs(o.lane - tr.lane) < 1f) {
                    float gap = (o.t - tr.t) * tr.dir;
                    if (gap > 0f && gap < 12f) {
                        blocked = true;
                    }
                }
            }
            float target = blocked ? 0f : tr.maxSpeed * (night ? 0.7f : 1f);
            tr.speed += MathUtils.clamp(target - tr.speed, -8f * dt, 2.8f * dt);
            tr.t += tr.dir * tr.speed * dt;
            if (tr.t > tr.to + 8f) {
                tr.t = tr.from - 8f;
            } else if (tr.t < tr.from - 8f) {
                tr.t = tr.to + 8f;
            }
            tr.veh.place(tr.x(), tr.z(), tr.headingDeg());
            tr.solid.set(tmpA.set(tr.x() - 2.2f, 0f, tr.z() - 1.0f), tmpB.set(tr.x() + 2.2f, 1.5f, tr.z() + 1.0f));
        }
        for (Walker w : walkers) {
            w.x += w.dir * w.speed * dt;
            w.phase += dt * w.speed * 4.5f;
            if (w.x > w.to) {
                w.dir = -1;
            } else if (w.x < w.from) {
                w.dir = 1;
            }
            w.body.setWalk(w.phase);
            w.body.place(w.x, w.z, w.dir > 0 ? 90f : -90f, Math.abs(MathUtils.sin(w.phase * 2f)) * 0.022f);
            w.solid.set(tmpA.set(w.x - 0.3f, 0f, w.z - 0.3f), tmpB.set(w.x + 0.3f, 1.8f, w.z + 0.3f));
        }
    }

    private void updateCarActions(CarState car) {
        float c = MathUtils.cos(car.heading);
        float s = MathUtils.sin(car.heading);
        float[][] offsets = {{0.25f, -1.02f}, {0.25f, 1.02f}, {-0.68f, -1.02f}, {-0.68f, 1.02f}};
        for (int i = 0; i < carDoorActions.length; i++) {
            float ox = offsets[i][0];
            float oz = offsets[i][1];
            float x = car.x + ox * c + oz * s;
            float z = car.z - ox * s + oz * c;
            carDoorActions[i].setBox(x, 0.82f, z, 1.55f, 1.75f, 1.15f);
        }
        float hoodX = car.x + 1.75f * c;
        float hoodZ = car.z - 1.75f * s;
        hoodAction.setBox(hoodX, 0.86f, hoodZ, 1.25f, 1.6f, 1.45f);
        float trunkX = car.x - 1.72f * c;
        float trunkZ = car.z + 1.72f * s;
        trunkAction.setBox(trunkX, 0.84f, trunkZ, 1.2f, 1.55f, 1.4f);
    }

    /** Wczytuje wnętrza w pobliżu i zwalnia odległe (jedna zmiana na klatkę). */
    private void stream(GameContext c) {
        float fx = c.focusX();
        float fz = c.focusZ();
        for (Chunk ch : chunks) {
            if (ch.b.id == AreaId.HOME) {
                continue;
            }
            float dist = ch.group.distanceTo(fx, fz);
            if (!ch.group.loaded && dist < 55f) {
                B b = ch.b;
                setOrigin(b.x, b.centreZ(), b.side > 0);
                beginGroup(ch.group);
                InteriorAreas.fill(this, b.id, b.w - 0.6f, b.d - 0.6f, 0f, c);
                endGroup();
                setOrigin(0f, 0f, false);
                refreshNpcs(c, ch.group);
                return;
            }
            if (ch.group.loaded && dist > 100f && !ch.group.contains(fx, fz)
                    && !holdsHeldIn(ch.group, c.interaction.getHeld())) {
                unloadGroup(ch.group, c.interaction.getHeld());
                return;
            }
        }
    }

    @Override
    protected void renderExtra(ModelBatch mb, Environment env, Camera cam) {
        float far2 = (cam.far + 20f) * (cam.far + 20f);
        if (carVisible && cam.position.dst2(tmpA.set(carX, 0.8f, carZ)) < far2) {
            playerCar.render(mb, env, cam);
        }
        for (Vehicle v : decorCars) {
            if (v.inRange(cam, far2)) {
                v.render(mb, env, cam);
            }
        }
        for (Traffic tr : traffic) {
            if (cam.position.dst2(tmpB.set(tr.x(), 0.8f, tr.z())) < far2) {
                tr.veh.render(mb, env, cam);
            }
        }
        for (Walker w : walkers) {
            if (cam.position.dst2(tmpB.set(w.x, 0.9f, w.z)) < far2) {
                w.body.render(mb, env);
            }
        }
        for (Leaf leaf : fallingLeaves) {
            leaf.model.transform.getTranslation(tmpB);
            if (cam.position.dst2(tmpB) < far2) mb.render(leaf.model, env);
        }
    }

    @Override
    public void dispose() {
        super.dispose();
        playerCar.dispose();
        for (Vehicle v : decorCars) {
            v.dispose();
        }
        for (Traffic tr : traffic) {
            tr.veh.dispose();
        }
        for (Walker w : walkers) {
            w.body.dispose();
        }
        for (Model m : treeModels) {
            m.dispose();
        }
        lampModel.dispose();
        for (Model m : leafModels) m.dispose();
    }
}
