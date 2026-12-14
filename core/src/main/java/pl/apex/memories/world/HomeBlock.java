package pl.apex.memories.world;

import com.badlogic.gdx.graphics.Color;

import pl.apex.memories.band.SongwriterPanel;
import pl.apex.memories.game.GameContext;
import pl.apex.memories.game.GameState;
import pl.apex.memories.guitar.GuitarWorkbenchPanel;
import pl.apex.memories.guitar.play.RecorderPanel;
import pl.apex.memories.inventory.ItemStack;
import pl.apex.memories.inventory.ItemType;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.save.SaveManager;
import pl.apex.memories.gear.AmpPanel;
import pl.apex.memories.gear.Gear;
import pl.apex.memories.guitar.GuitarState;
import pl.apex.memories.ui.StoragePanel;

/**
 * Wieżowiec przy Królewskiej 1, parter: klatka schodowa (skrzynki, schody) i mieszkanie rodziców, w którym mieszka gracz:
 * przedpokój, łazienka, kuchnia, pokój dzienny, sypialnia rodziców i pokój gracza.
 * Współrzędne lokalne (początek w środku wnętrza budynku, +z w stronę ulicy; układ obrócony o 180°).
 */
public final class HomeBlock {
    private static final float H = 3.0f;
    /** Ten sam krem co ściany — nadproża muszą zniknąć w ścianie. */
    private static final Color WALL_TINT = new Color(0.96f, 0.92f, 0.78f, 1f);
    private static final float T = 0.15f;

    private HomeBlock() {
    }

    /** Pozycja startowa gracza w jego pokoju (współrzędne lokalne). */
    public static final float START_X = 2.0f;
    public static final float START_Z = -0.2f;

    private static void seg(Area a, boolean alongX, float fixed, float from, float to, Color tint) {
        if (to - from < 0.05f) {
            return;
        }
        if (alongX) {
            a.solidTex((from + to) / 2f, H / 2f, fixed, to - from, H, T, Textures.get(Textures.Kind.WALLPAPER), 2f, 2f, tint);
        } else {
            a.solidTex(fixed, H / 2f, (from + to) / 2f, T, H, to - from, Textures.get(Textures.Kind.WALLPAPER), 2f, 2f, tint);
        }
    }

    private static void floor(Area a, Textures.Kind k, float x1, float x2, float z1, float z2, float y, Color tint) {
        a.visualTex((x1 + x2) / 2f, y, (z1 + z2) / 2f, x2 - x1, 0.02f, z2 - z1, Textures.get(k), 2f, 2f, tint);
    }

    /** Nadproże: kawałek ściany nad otworem drzwiowym. Bez niego nad każdymi drzwiami była dziura. */
    private static void lintel(Area a, boolean alongX, float fixedWorld, float c1, float c2) {
        float hgt = H - DoorEntity.HEIGHT;
        if (hgt < 0.02f) {
            return;
        }
        float y = DoorEntity.HEIGHT + hgt / 2f;
        float mid = (c1 + c2) / 2f;
        float len = Math.abs(c2 - c1);
        Color tint = WALL_TINT;
        if (alongX) {
            a.solidTex(mid, y, fixedWorld, len, hgt, T, Textures.get(Textures.Kind.WALLPAPER), 2f, 1f, tint);
        } else {
            a.solidTex(fixedWorld, y, mid, T, hgt, len, Textures.get(Textures.Kind.WALLPAPER), 2f, 1f, tint);
        }
    }

    private static void doorAlongZ(Area a, float lx, float lz1, float lz2, int swing) {
        float x = a.wx(lx, 0f);
        float zA = a.wz(lx, lz1);
        float zB = a.wz(lx, lz2);
        a.addDoor(new DoorEntity(a, AreaId.HOME, x, Math.min(zA, zB), Math.abs(zA - zB), false, swing, true, false));
        lintel(a, false, x, zA, zB);
    }

    private static void doorAlongX(Area a, float lz, float lx1, float lx2, int swing) {
        float z = a.wz(0f, lz);
        float xA = a.wx(lx1, lz);
        float xB = a.wx(lx2, lz);
        a.addDoor(new DoorEntity(a, AreaId.HOME, Math.min(xA, xB), z, Math.abs(xA - xB), true, swing, true, false));
        lintel(a, true, z, xA, xB);
    }

    private static void window(Area a, float x, float y, float z) {
        a.visual(x, y, z, 1.3f, 1.3f, 0.03f, 0xF0F0EA);
        a.visual(x, y, z + 0.02f, 1.12f, 1.12f, 0.03f, 0x9FC4E4);
        a.visual(x, y, z + 0.04f, 0.04f, 1.12f, 0.03f, 0xF0F0EA);
    }

    public static void build(Area a, GameContext ctx) {
        Color cream = WALL_TINT;
        Color green = new Color(0.62f, 0.78f, 0.66f, 1f);
        Color wood = new Color(0.8f, 0.6f, 0.4f, 1f);

        // --- klatka schodowa: x ∈ [−11.7, −6], z ∈ [−5.7, 5.7] ---
        floor(a, Textures.Kind.PAVEMENT, -11.7f, -6f, -5.7f, 5.7f, 0.012f, new Color(0.85f, 0.8f, 0.75f, 1f));
        a.visualTex(-8.85f, H, 0f, 5.7f, 0.08f, 11.4f, Textures.get(Textures.Kind.PLASTER), 2f, 2f, Color.WHITE);
        a.visualTex(-8.85f, 1.5f, -5.69f, 5.7f, 3.0f, 0.02f, Textures.get(Textures.Kind.PLASTER), 2f, 2f, green);
        a.collide(-8.85f, 1.5f, -5.69f, 5.7f, 3.0f, 0.02f);
        a.visualTex(-11.69f, 1.5f, 0f, 0.02f, 3.0f, 11.4f, Textures.get(Textures.Kind.PLASTER), 2f, 2f, green);
        a.collide(-11.69f, 1.5f, 0f, 0.02f, 3.0f, 11.4f);
        a.visualTex(-10.2f, 1.5f, 5.69f, 3.0f, 3.0f, 0.02f, Textures.get(Textures.Kind.PLASTER), 2f, 2f, green);
        a.collide(-10.2f, 1.5f, 5.69f, 3.0f, 3.0f, 0.02f);
        a.visualTex(-6.7f, 1.5f, 5.69f, 1.4f, 3.0f, 0.02f, Textures.get(Textures.Kind.PLASTER), 2f, 2f, green);
        a.collide(-6.7f, 1.5f, 5.69f, 1.4f, 3.0f, 0.02f);
        a.visual(-8.85f, 2.9f, 0f, 0.6f, 0.05f, 0.3f, 0xFFF4D0);
        a.visual(-8.85f, 2.9f, -3f, 0.6f, 0.05f, 0.3f, 0xFFF4D0);
        // Schody prowadzą na pierwsze piętro. Każdy stopień jest osobną kolizją,
        // a kontroler postaci potrafi wejść na niski uskok zamiast odbijać się od niego.
        for (int i = 0; i < 12; i++) {
            float rise = (i + 1) * 0.22f;
            float treadZ = -1.0f - i * 0.36f - 0.18f;
            a.solidTex(-10.2f, rise / 2f, treadZ, 3.0f, rise, 0.36f, Textures.Kind.CONCRETE, 1f);
        }
        // Podest na górze biegu łączy ostatni stopień z korytarzem piętra.
        a.solidTex(-7.35f, 2.70f, -4.75f, 2.7f, 0.12f, 1.0f, Textures.Kind.CONCRETE, 1f);
        // Balustrada jest widoczna, ale nie może działać jak pełna ściana przecinająca schody.
        a.visual(-8.6f, 1.0f, -3.4f, 0.06f, 1.0f, 4.7f, 0x303030);
        // skrzynki na listy
        for (int i = 0; i < 6; i++) {
            a.visual(-11.62f, 1.35f, 0.4f + i * 0.45f, 0.1f, 0.3f, 0.4f, 0x8A9096);
        }
        a.addAction(-11.2f, 1.3f, 1.6f, 1.4f, 1.2f, 3.0f,
                c -> Lang.pick("Skrzynki na listy", "Letterboxes"),
                c -> c.toast(Lang.pick("W waszej skrzynce tylko reklamy pizzerii i rachunek za prąd.",
                        "Only pizza flyers and an electricity bill in your letterbox.")));

        // ściana między klatką a mieszkaniem (x = −6), drzwi wejściowe do mieszkania
        seg(a, false, -6f, -5.7f, 0.2f, cream);
        seg(a, false, -6f, 1.2f, 5.7f, cream);
        doorAlongZ(a, -6f, 0.2f, 1.2f, -1);

        // --- mieszkanie: x ∈ [−6, 3.6], z ∈ [−5.7, 2.0] ---
        seg(a, true, 2.0f, -6f, 3.6f, cream);
        seg(a, false, 3.6f, -5.7f, 2.0f, cream);
        a.visualTex(-1.2f, H, -1.85f, 9.6f, 0.08f, 7.7f, Textures.get(Textures.Kind.PLASTER), 2f, 2f, Color.WHITE);
        a.visualTex(-1.2f, 1.5f, -5.69f, 9.6f, 3.0f, 0.02f, Textures.get(Textures.Kind.WALLPAPER), 2f, 2f, cream);
        // Brakowało kolizji tylnej ściany mieszkania: można było wejść w szczelinę
        // pomiędzy wizualną warstwą ściany a zewnętrzną bryłą budynku.
        a.collide(-1.2f, 1.5f, -5.69f, 9.6f, 3.0f, 0.02f);

        // --- piętro nad mieszkaniem ---
        final float upperY = 2.72f;
        a.solidTex(-1.2f, 2.64f, -1.85f, 9.6f, 0.12f, 7.7f, Textures.Kind.WOOD_FLOOR, 2f);
        // Zewnętrzna skorupa piętra oraz korytarz ze światłem na klatce schodowej.
        a.solidTex(-1.2f, upperY + H / 2f, -5.69f, 9.6f, H, 0.02f,
                Textures.get(Textures.Kind.WALLPAPER), 2f, 2f, cream);
        a.solidTex(3.6f, upperY + H / 2f, -1.85f, 0.02f, H, 7.7f,
                Textures.get(Textures.Kind.WALLPAPER), 2f, 2f, cream);
        a.solidTex(-1.2f, upperY + H / 2f, 2.0f, 9.6f, H, 0.02f,
                Textures.get(Textures.Kind.WALLPAPER), 2f, 2f, cream);
        // Ściana oddzielająca klatkę schodową od mieszkań ma otwarte przejście przy podeście.
        a.solidTex(-6.0f, upperY + H / 2f, -1.15f, 0.02f, H, 6.3f,
                Textures.get(Textures.Kind.WALLPAPER), 2f, 2f, cream);
        // Dwa mieszkania rozdziela ściana z przejściem; sąsiedzi mają własne pokoje.
        a.solidTex(-1.15f, upperY + H / 2f, -4.55f, 0.02f, H, 2.3f,
                Textures.get(Textures.Kind.WALLPAPER), 2f, 2f, green);
        a.solidTex(-1.15f, upperY + H / 2f, 0.85f, 0.02f, H, 2.3f,
                Textures.get(Textures.Kind.WALLPAPER), 2f, 2f, green);
        a.visualTex(-1.2f, upperY + H, -1.85f, 9.6f, 0.08f, 7.7f,
                Textures.get(Textures.Kind.PLASTER), 2f, 2f, Color.WHITE);
        a.visual(-3.5f, 0.8f + upperY, -4.1f, 1.4f, 0.8f, 0.75f, 0x7B553E);
        a.visual(-2.2f, 1.35f + upperY, -4.8f, 0.9f, 0.25f, 0.12f, 0x5D4632);
        a.visual(1.0f, 0.75f + upperY, -4.0f, 1.6f, 0.8f, 0.8f, 0x6B5542);
        a.visual(2.4f, 1.3f + upperY, -4.8f, 0.9f, 0.25f, 0.12f, 0x554331);
        a.npcSpotAtHeight("jadwiga", -3.8f, -4.0f, upperY);
        a.npcSpotAtHeight("marian", 1.4f, -4.0f, upperY);

        // --- drugie piętro: kolejny bieg schodów zawraca w obrębie klatki ---
        final float upper2Y = 5.42f;
        final float upperLandingY = 2.76f;
        for (int i = 0; i < 12; i++) {
            float rise = (i + 1) * 0.22f;
            float treadZ = -4.25f + i * 0.36f + 0.18f;
            a.solidTex(-7.35f, upperLandingY + rise / 2f, treadZ,
                    2.7f, rise, 0.36f, Textures.Kind.CONCRETE, 1f);
        }
        a.solidTex(-7.35f, 5.34f, 0.35f, 2.7f, 0.12f, 1.0f,
                Textures.Kind.CONCRETE, 1f);

        // Klatka schodowa ma ściany również na wysokości drugiego biegu schodów.
        a.solidTex(-8.85f, upperY + H / 2f, -5.69f, 5.7f, H, 0.02f,
                Textures.get(Textures.Kind.PLASTER), 2f, 2f, green);
        a.solidTex(-11.69f, upperY + H / 2f, 0f, 0.02f, H, 11.4f,
                Textures.get(Textures.Kind.PLASTER), 2f, 2f, green);
        a.solidTex(-10.2f, upperY + H / 2f, 5.69f, 3.0f, H, 0.02f,
                Textures.get(Textures.Kind.PLASTER), 2f, 2f, green);
        a.solidTex(-6.7f, upperY + H / 2f, 5.69f, 1.4f, H, 0.02f,
                Textures.get(Textures.Kind.PLASTER), 2f, 2f, green);

        // Podłoga i skorupa drugiego piętra. Wejście z klatki jest przy z = 0.35.
        a.solidTex(-1.2f, 5.34f, -1.85f, 9.6f, 0.12f, 7.7f,
                Textures.Kind.WOOD_FLOOR, 2f);
        a.solidTex(-1.2f, upper2Y + H / 2f, -5.69f, 9.6f, H, 0.02f,
                Textures.get(Textures.Kind.WALLPAPER), 2f, 2f, cream);
        a.solidTex(3.6f, upper2Y + H / 2f, -1.85f, 0.02f, H, 7.7f,
                Textures.get(Textures.Kind.WALLPAPER), 2f, 2f, cream);
        a.solidTex(-1.2f, upper2Y + H / 2f, 2.0f, 9.6f, H, 0.02f,
                Textures.get(Textures.Kind.WALLPAPER), 2f, 2f, cream);
        // Drzwi z klatki na tym piętrze: pozostawiamy wolny pas z = -0.3..1.4.
        a.solidTex(-6.0f, upper2Y + H / 2f, -3.0f, 0.02f, H, 5.4f,
                Textures.get(Textures.Kind.WALLPAPER), 2f, 2f, cream);
        a.solidTex(-6.0f, upper2Y + H / 2f, 1.7f, 0.02f, H, 0.6f,
                Textures.get(Textures.Kind.WALLPAPER), 2f, 2f, cream);
        a.solidTex(-1.15f, upper2Y + H / 2f, -4.55f, 0.02f, H, 2.3f,
                Textures.get(Textures.Kind.WALLPAPER), 2f, 2f, green);
        a.solidTex(-1.15f, upper2Y + H / 2f, 0.85f, 0.02f, H, 2.3f,
                Textures.get(Textures.Kind.WALLPAPER), 2f, 2f, green);
        a.visualTex(-1.2f, upper2Y + H, -1.85f, 9.6f, 0.08f, 7.7f,
                Textures.get(Textures.Kind.PLASTER), 2f, 2f, Color.WHITE);
        window(a, -4.0f, upper2Y + 1.6f, -5.64f);
        window(a, 1.6f, upper2Y + 1.6f, -5.64f);
        a.visual(-3.7f, upper2Y + 0.8f, -4.0f, 1.5f, 0.8f, 0.75f, 0x7B553E);
        a.visual(1.2f, upper2Y + 0.75f, -4.0f, 1.4f, 0.75f, 0.7f, 0x6B5542);
        a.npcSpotAtHeight("teresa", -3.8f, -4.0f, upper2Y);
        a.npcSpotAtHeight("wacek", 1.4f, -4.0f, upper2Y);

        // przegroda północ–południe z P1 (z = −2.2) i drzwiami do pokoju gracza
        seg(a, true, -2.2f, -6f, -3.9f, cream);
        seg(a, true, -2.2f, -3.0f, 1.6f, cream);
        seg(a, true, -2.2f, 2.6f, 3.6f, cream);
        doorAlongX(a, -2.2f, 1.6f, 2.6f, 1);
        // kuchnia | pokój dzienny (łuk w przejściu)
        seg(a, false, -1.5f, -5.7f, -4.7f, cream);
        seg(a, false, -1.5f, -3.3f, -2.2f, cream);
        // przedpokój | sypialnia rodziców (drzwi) | pokój gracza
        seg(a, false, -2.6f, -2.2f, -0.9f, cream);
        seg(a, false, -2.6f, 0.1f, 2.0f, cream);
        doorAlongZ(a, -2.6f, -0.9f, 0.1f, 1);
        seg(a, false, 0.5f, -2.2f, 2.0f, cream);
        // łazienka
        seg(a, false, -4.4f, -2.2f, -1.5f, cream);
        seg(a, false, -4.4f, -0.6f, -0.4f, cream);
        seg(a, true, -0.4f, -6f, -4.4f, cream);
        doorAlongZ(a, -4.4f, -1.5f, -0.6f, 1);

        // podłogi
        floor(a, Textures.Kind.LINOLEUM, -6f, -2.6f, -2.2f, 2.0f, 0.012f, new Color(0.9f, 0.8f, 0.7f, 1f));
        floor(a, Textures.Kind.TILES, -6f, -4.4f, -2.2f, -0.4f, 0.016f, Color.WHITE);
        floor(a, Textures.Kind.TILES, -6f, -1.5f, -5.7f, -2.2f, 0.012f, new Color(0.9f, 0.85f, 0.7f, 1f));
        floor(a, Textures.Kind.WOOD_FLOOR, -1.5f, 3.6f, -5.7f, -2.2f, 0.012f, wood);
        floor(a, Textures.Kind.WOOD_FLOOR, -2.6f, 0.5f, -2.2f, 2.0f, 0.012f, new Color(0.7f, 0.55f, 0.4f, 1f));
        floor(a, Textures.Kind.CARPET, 0.5f, 3.6f, -2.2f, 2.0f, 0.012f, new Color(0.55f, 0.6f, 0.7f, 1f));
        floor(a, Textures.Kind.CARPET, -0.1f, 2.7f, -5.2f, -3.0f, 0.02f, new Color(0.9f, 0.8f, 0.6f, 1f));

        // okna na podwórko (ściana tylna)
        window(a, -4.0f, 1.6f, -5.64f);
        window(a, 1.6f, 1.6f, -5.64f);

        // przedpokój
        a.visual(-5.8f, 1.3f, -0.1f, 0.3f, 2.2f, 0.1f, 0x6A4A2A);
        a.visual(-5.6f, 0.15f, 1.7f, 0.8f, 0.3f, 0.3f, 0x4A3A2A);
        a.visual(-5.0f, 1.5f, 1.97f, 0.7f, 1.0f, 0.03f, 0xC8D8E0);

        // łazienka
        a.solidTex(-5.3f, 0.3f, -1.15f, 0.75f, 0.6f, 1.6f, Textures.Kind.TILES, 0.5f);
        a.solid(-4.65f, 0.45f, -0.7f, 0.4f, 0.9f, 0.4f, 0xF0F0F0);
        a.addAction(-5.2f, 0.9f, -1.2f, 1.4f, 1.4f, 1.9f,
                c -> Lang.pick("Weź prysznic (15 min)", "Take a shower (15 min)"),
                c -> {
                    c.advance(15);
                    c.state.mood = Math.min(100f, c.state.mood + 3f);
                    c.state.energy = Math.min(100f, c.state.energy + 2f);
                    c.toast(Lang.pick("Ciepła woda: od razu lepiej.", "Warm water: much better."));
                });

        // kuchnia
        a.solid(-5.4f, 0.9f, -5.3f, 0.65f, 1.8f, 0.65f, 0xE8E8E8);
        a.addAction(-5.3f, 1.0f, -4.9f, 1.3f, 1.9f, 1.2f,
                c -> Lang.pick("Lodówka i szafki (schowek)", "Fridge and cupboards (storage)"),
                c -> c.open(new StoragePanel(c)));
        a.solid(-4.4f, 0.45f, -5.4f, 0.6f, 0.9f, 0.6f, 0xEFEFEF);
        a.solidTex(-3.2f, 0.45f, -5.45f, 1.4f, 0.9f, 0.6f, Textures.Kind.WOOD, 0.6f);
        a.visual(-3.2f, 0.92f, -5.45f, 1.46f, 0.04f, 0.66f, 0x6A6A6A);
        a.visual(-3.2f, 1.85f, -5.55f, 1.4f, 0.7f, 0.35f, 0x8A6A3A);
        a.solidTex(-3.4f, 0.375f, -3.7f, 1.1f, 0.75f, 0.8f, Textures.Kind.WOOD, 0.5f);
        a.solid(-4.2f, 0.25f, -3.7f, 0.4f, 0.5f, 0.4f, 0x7A5A3A);
        a.solid(-2.6f, 0.25f, -3.7f, 0.4f, 0.5f, 0.4f, 0x7A5A3A);
        a.addProp(new ItemStack(ItemType.COLA, 1, 1f), -3.2f, 0.75f, -3.7f);

        // pokój dzienny
        a.solid(3.1f, 0.25f, -3.9f, 0.9f, 0.5f, 2.0f, 0x7A4A3A);
        a.solidTex(1.8f, 1.0f, -5.45f, 2.6f, 2.0f, 0.5f, Textures.Kind.WOOD, 0.8f);
        a.solid(1.8f, 1.3f, -5.1f, 0.7f, 0.5f, 0.45f, 0x1A1A1A);
        a.visual(1.8f, 1.3f, -4.86f, 0.55f, 0.38f, 0.03f, 0x5C7C8C);
        a.solidTex(1.2f, 0.2f, -3.5f, 1.0f, 0.4f, 0.6f, Textures.Kind.WOOD, 0.5f);
        a.solid(0.0f, 0.3f, -2.7f, 0.8f, 0.6f, 0.8f, 0x4A6A4A);
        a.addAction(1.8f, 1.1f, -4.6f, 1.6f, 1.2f, 1.2f,
                c -> Lang.pick("Oglądaj telewizję (1 h)", "Watch TV (1 h)"),
                c -> {
                    c.advance(60);
                    c.state.mood = Math.min(100f, c.state.mood + 8f);
                    c.state.energy = Math.min(100f, c.state.energy + 3f);
                    c.toast(Lang.pick("Chwila odpoczynku przed kineskopem.", "A moment of rest in front of the CRT."));
                });

        // sypialnia rodziców
        a.solid(-1.0f, 0.3f, 0.7f, 1.6f, 0.6f, 2.0f, 0x9A6A4A);
        a.solid(0.2f, 1.0f, -1.9f, 0.6f, 2.0f, 0.5f, 0x6A4A2A);
        a.solid(-2.3f, 1.0f, 1.8f, 0.5f, 2.0f, 0.4f, 0x6A4A2A);

        // pokój gracza
        a.solid(3.15f, 0.25f, -0.6f, 0.9f, 0.5f, 2.0f, 0x3A5A7A);
        a.addAction(3.1f, 0.6f, -0.6f, 1.3f, 0.9f, 2.4f,
                c -> Lang.pick("Spać (do 7:00)", "Sleep (until 7:00)"),
                c -> sleep(c));
        a.solidTex(0.85f, 0.375f, -0.6f, 0.6f, 0.75f, 1.4f, Textures.Kind.WOOD, 0.5f);
        a.addAction(1.0f, 0.9f, -0.6f, 1.2f, 0.7f, 1.9f,
                c -> Lang.pick("Biurko: pisz piosenki", "Desk: write songs"),
                c -> c.open(new SongwriterPanel(c)));
        a.solidTex(2.0f, 0.45f, 1.65f, 1.8f, 0.9f, 0.7f, Textures.Kind.WOOD, 0.6f);
        a.visual(2.0f, 0.94f, 1.65f, 1.0f, 0.04f, 0.5f, 0x6B1E14);
        a.addAction(2.0f, 1.0f, 1.3f, 2.2f, 0.8f, 1.5f,
                c -> Lang.pick("Stół roboczy: gitara", "Workbench: guitar"),
                c -> c.open(new GuitarWorkbenchPanel(c)));
        // kąt ze sprzętem: wzmacniacz, kolumna i deska z kostkami
        a.solid(0.82f, 0.30f, 1.45f, 0.52f, 0.60f, 0.42f, 0x1A1A1E);
        a.visual(0.82f, 0.30f, 1.23f, 0.40f, 0.42f, 0.03f, 0x6A6256);
        a.visual(0.82f, 0.64f, 1.45f, 0.54f, 0.08f, 0.44f, 0x2A2A30);
        a.visual(0.82f, 0.05f, 0.95f, 0.46f, 0.08f, 0.30f, 0x303038);
        for (int i = 0; i < 3; i++) {
            a.visual(0.70f + i * 0.13f, 0.11f, 0.95f, 0.11f, 0.05f, 0.14f, 0xB04A20 + i * 0x203010);
        }
        a.addAction(0.82f, 0.6f, 1.2f, 1.2f, 1.4f, 1.2f,
                c -> {
                    Prop held = c.interaction.getHeld();
                    if (held != null && (held.isCrate() || held.isBag())) {
                        return Lang.pick("Rozpakuj sprzęt", "Unpack the gear");
                    }
                    return Lang.pick("Sprzęt: wzmacniacz, kolumna, kostki", "Rig: amp, cabinet, pedals");
                },
                c -> {
                    Prop held = c.interaction.getHeld();
                    if (held != null && (held.isCrate() || held.isBag())) {
                        unpackGear(c, held);
                    } else {
                        c.open(new AmpPanel(c));
                    }
                });
        a.solid(3.3f, 1.0f, 1.35f, 0.5f, 2.0f, 0.9f, 0x5A4630);
        a.visual(3.5f, 1.7f, -0.6f, 0.05f, 0.7f, 0.5f, 0xC8A040);

        // stolik z magnetofonem — przy zachodniej ścianie pokoju gracza, z dala od drzwi (x 1.6–2.6, z = −2.2)
        a.solidTex(0.85f, 0.37f, 0.65f, 0.5f, 0.74f, 1.0f, Textures.Kind.WOOD, 0.5f);
        a.visual(0.85f, 0.84f, 0.65f, 0.34f, 0.20f, 0.52f, 0x26262C);
        a.visual(0.85f, 0.95f, 0.53f, 0.14f, 0.02f, 0.14f, 0xB8B4A0);
        a.visual(0.85f, 0.95f, 0.77f, 0.14f, 0.02f, 0.14f, 0xB8B4A0);
        a.visual(1.03f, 0.80f, 0.65f, 0.03f, 0.08f, 0.30f, 0xA02020);
        a.addAction(0.85f, 0.9f, 0.65f, 1.3f, 1.1f, 1.4f,
                c -> Lang.pick("Magnetofon: nagrania i zapis do MIDI", "Tape recorder: recordings and MIDI export"),
                c -> c.open(new RecorderPanel(c)));
        a.addProp(new ItemStack(ItemType.WIRE_CLAMPS, 1, 1f), 2.4f, 0.96f, 1.65f);

        // rodzice
        a.npcSpot("mama", -5.0f, -4.2f);
        a.npcSpot("tata", 0.3f, -3.4f);
        a.npcSpotNight("mama", -2.2f, 1.0f);
        a.npcSpotNight("tata", 0.2f, 1.0f);
    }

    /** Rozpakowanie kartonu: sprzęt wjeżdża do pokoju, gitara trafia na stojak. */
    private static void unpackGear(GameContext c, Prop held) {
        int installed = 0;
        if (held.stack.isGear()) {
            installed += install(c, held.stack.gear) ? 1 : 0;
        }
        for (ItemStack s : new java.util.ArrayList<ItemStack>(held.contents)) {
            if (s.isGear()) {
                installed += install(c, s.gear) ? 1 : 0;
            } else if (!c.state.storage.add(s)) {
                c.toast(Lang.pick("Część rzeczy się nie zmieściła.", "Some things did not fit."));
            }
        }
        c.interaction.drop();
        c.area.destroy(held);
        if (installed == 0) {
            c.toast(Lang.pick("Rozpakowane.", "Unpacked."));
        }
    }

    private static boolean install(GameContext c, String gearId) {
        Gear.Def d = Gear.get(gearId);
        if (d == null) {
            return false;
        }
        if (d.kind == Gear.Kind.GUITAR) {
            GuitarState g = new GuitarState();
            g.modelId = d.id;
            for (int i = 0; i < 6; i++) {
                g.installed[i] = true;
                g.wear[i] = 0f;
                g.cents[i] = (c.rng.nextFloat() - 0.5f) * 14f;
                g.stretch[i] = 1f;
                g.windQuality[i] = 1f;
                g.intonation[i] = (c.rng.nextFloat() - 0.5f) * 8f;
            }
            for (int i = 0; i < g.part.length; i++) {
                g.part[i] = 0.82f + d.quality * 0.16f;
            }
            g.relief = 0.14f;
            g.action = 0.47f;
            g.pickupHeight = 0.46f;
            g.dirt = 0f;
            g.crack = 0f;
            g.finishColor = d.bodyColor;
            for (int i = 0; i < 3; i++) {
                g.solder[i] = 0.9f;
            }
            c.state.spare.add(g);
            c.toast(Lang.pick("Nowa gitara stoi na stojaku: ", "A new guitar on the stand: ") + d.name()
                    + Lang.pick(". Weź ją do ręki w kącie ze sprzętem.", ". Pick it up in the gear corner."));
            return true;
        }
        if (!c.state.ownedGear.contains(d.id)) {
            c.state.ownedGear.add(d.id);
        }
        pl.apex.memories.gear.Rig rig = c.state.rig;
        if (d.kind == Gear.Kind.AMP && rig.ampId.isEmpty()) {
            rig.ampId = d.id;
            if (d.combo) {
                rig.cabId = "";
            }
        } else if (d.kind == Gear.Kind.CAB && rig.cabId.isEmpty()) {
            rig.cabId = d.id;
        } else if (d.kind == Gear.Kind.PREAMP && rig.preampId.isEmpty()) {
            rig.preampId = d.id;
        } else if (d.kind == Gear.Kind.PEDAL && !rig.has(d.id)) {
            rig.pedals.add(new pl.apex.memories.gear.Rig.Slot(d.id));
        }
        c.toast(Lang.pick("Sprzęt stoi w pokoju: ", "Gear set up in your room: ") + d.name());
        return true;
    }

    private static void sleep(GameContext c) {
        GameState s = c.state;
        if (s.hour() < 18 && s.hour() >= 7 && s.energy > 60f) {
            c.toast(Lang.pick("Nie jesteś jeszcze zmęczony.", "You are not tired yet."));
            return;
        }
        int minsToSeven = ((7 * 60 - s.minute) + 1440) % 1440;
        if (minsToSeven < 60) {
            minsToSeven += 1440;
        }
        c.advance(minsToSeven);
        s.energy = Math.min(100f, s.energy + minsToSeven * 0.15f);
        s.mood = Math.min(100f, s.mood + 5f);
        SaveManager.save(s, c.player.getPosition().x, c.player.getPosition().z);
        c.toast(Lang.pick("Wyspany. Gra zapisana.", "Rested. Game saved."));
    }
}
