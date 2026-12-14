package pl.apex.memories.world;

import java.util.ArrayList;

/**
 * Dane osiedla Michałów w Radomiu — ulice, bloki i punkty orientacyjne odczytane z planu
 * OpenStreetMap i ze zdjęcia lotniczego, które dostałem od gracza.
 *
 * Co jest prawdziwe: nazwy i układ ulic (Królewska z zakrętem na południe, Królowej Jadwigi jako
 * główna oś z parkiem i kościołem, Władysława Łokietka i Warszawska z rondem na zachodzie,
 * Jagiellońska, Jana III Sobieskiego, Stanisława Żółkiewskiego, Mieszka I, Piastowska, Józefowska),
 * położenie Parku Michałów ze stawem, kościoła, obu szkół (PSP nr 3 im. Jana Długosza na południu
 * i PSP nr 30 im. Królowej Jadwigi na północy) oraz to, że przy Królewskiej 1 stoi WIEŻOWIEC,
 * a nie czteropiętrowy blok — widać to na zdjęciu z mapy.
 *
 * [assumed: odległości są mocno ściśnięte — świat ma ok. ok. 620 × 1,1 km po kompresji względem miasta, a nie pełna skala 1:1, a siatka
 * ulic jest wyprostowana do osi świata. Przy skali 1:1 spacer po chleb trwałby kwadrans; przy tej
 * sklep spożywczy jest 50 m od klatki, a Rynek jest osobną, przybliżoną strefą śródmieścia]
 * [assumed: sklepy i lokale są z 2002 r. (Społem, kiosk Ruchu, CPN), a nie te, które stoją tam dziś
 * na planie z 2021 r. — plan dał mi układ ulic i budynków, nie szyldy sprzed dwudziestu lat]
 */
public final class Michalow {
    // --- granice świata ---
    public static final float WEST = -260f;
    public static final float EAST = 362f;
    public static final float NORTH = -162f;
    public static final float SOUTH = 960f;

    // --- osie ulic (gra) ---
    public static final float KROLEWSKA_Z = 0f;
    public static final float KROLEWSKA_BEND_X = 190f;
    public static final float JADWIGI_Z = -72f;
    public static final float PIASTOWSKA_Z = -140f;
    public static final float JAGIELLONSKA_Z = 52f;
    public static final float SOBIESKIEGO_Z = 104f;
    public static final float ZOLKIEWSKIEGO_Z = 150f;
    public static final float LOKIETKA_X = 0f;
    public static final float WARSZAWSKA_X = -42f;
    public static final float MIESZKA_X = 330f;
    public static final float JOZEFOWSKA_X = 236f;
    /** Uliczka dojazdowa za blokami przy Królewskiej (garaże, śmietniki). */
    public static final float DOJAZD_Z = 32f;
    public static final float RONDO_X = -42f;
    public static final float RONDO_Z = 150f;
    /** Park Michałów i kościół — punkty orientacyjne z planu. */
    public static final float PARK_X = 280f;
    public static final float PARK_Z = -106f;
    public static final float KOSCIOL_X = 150f;
    public static final float KOSCIOL_Z = -50f;
    /** Rynek i ratusz: położenie w mapie gry skompresowane względem odległości geograficznej. */
    public static final float MARKET_X = -184f;
    public static final float MARKET_Z = 868f;

    /** Ulica: biegnie wzdłuż X (pozioma) albo wzdłuż Z (pionowa). */
    public static final class Street {
        public final String name;
        public final boolean horizontal;
        public final float pos;
        public final float from;
        public final float to;
        public final float width;
        /** Droga główna: dwa pasy w każdą stronę, inny kolor na mapie. */
        public final boolean main;

        Street(String name, boolean horizontal, float pos, float from, float to, float width, boolean main) {
            this.name = name;
            this.horizontal = horizontal;
            this.pos = pos;
            this.from = from;
            this.to = to;
            this.width = width;
            this.main = main;
        }
    }

    /** Blok mieszkalny jako tło: pozycja środka, wymiary, liczba pięter. */
    public static final class Block {
        public final float x;
        public final float z;
        public final float w;
        public final float d;
        public final int storeys;
        public final int tint;
        public final String number;
        /** Z której strony jest wejście: −1 = od północy (−z), +1 = od południa (+z). */
        public final int entranceSide;
        /** Balkony i detale (tylko przy ulicach, po których się chodzi). */
        public final boolean detailed;

        Block(float x, float z, float w, float d, int storeys, int tint, String number, int entranceSide, boolean detailed) {
            this.x = x;
            this.z = z;
            this.w = w;
            this.d = d;
            this.storeys = storeys;
            this.tint = tint;
            this.number = number;
            this.entranceSide = entranceSide;
            this.detailed = detailed;
        }
    }

    public static final ArrayList<Street> STREETS = new ArrayList<Street>();
    public static final ArrayList<Block> BLOCKS = new ArrayList<Block>();

    private static final int[] TINTS = {0xF2EADA, 0xE6E2EE, 0xEFE8D4, 0xE2EDE2, 0xF0E2D6, 0xE8E8E0};

    private static void street(String name, boolean horizontal, float pos, float from, float to, float width, boolean main) {
        STREETS.add(new Street(name, horizontal, pos, from, to, width, main));
    }

    private static void block(float x, float z, float w, float d, int storeys, int tint, String number, int side, boolean detailed) {
        BLOCKS.add(new Block(x, z, w, d, storeys, tint, number, side, detailed));
    }

    private static void row(float x0, float z, int count, float w, float d, int storeys, int side, boolean detailed, int seed) {
        for (int i = 0; i < count; i++) {
            block(x0 + i * (w + 11f), z, w, d, storeys, TINTS[(i + seed) % TINTS.length], null, side, detailed);
        }
    }

    static {
        // --- ulice (nazwy i układ z planu OSM, odległości ściśnięte) ---
        street("Warszawska", false, WARSZAWSKA_X, NORTH, SOUTH, 14f, true);
        street("Władysława Łokietka", false, LOKIETKA_X, -120f, 110f, 8f, false);
        street("Królewska", true, KROLEWSKA_Z, LOKIETKA_X, KROLEWSKA_BEND_X, 8f, false);
        street("Królewska", false, KROLEWSKA_BEND_X, KROLEWSKA_Z, SOBIESKIEGO_Z, 8f, false);
        street("Królowej Jadwigi", true, JADWIGI_Z, WARSZAWSKA_X, MIESZKA_X, 10f, true);
        street("Piastowska", true, PIASTOWSKA_Z, 60f, MIESZKA_X, 8f, false);
        street("Jagiellońska", true, JAGIELLONSKA_Z, KROLEWSKA_BEND_X, 302f, 8f, false);
        street("Jana III Sobieskiego", true, SOBIESKIEGO_Z, 80f, MIESZKA_X, 8f, false);
        street("Stanisława Żółkiewskiego", true, ZOLKIEWSKIEGO_Z, WEST, EAST, 14f, true);
        street("Mieszka I", false, MIESZKA_X, NORTH, SOUTH, 10f, true);
        street("Józefowska", false, JOZEFOWSKA_X, NORTH, JADWIGI_Z, 8f, false);
        street("dojazdowa", true, DOJAZD_Z, 12f, 180f, 6f, false);
        street("dojazdowa", true, -38f, 12f, 130f, 6f, false);
        street("dojazdowa", true, -115f, 12f, 120f, 6f, false);
        street("dojazdowa", false, 112f, JADWIGI_Z, KROLEWSKA_Z, 6f, false);

        // Podejście do śródmieścia: siatka dróg jest uproszczona, ale Rynek ma osobny
        // węzeł przestrzenny oparty o rzeczywiste położenie względem Michałowa.
        street("Malczewskiego", false, -154f, 690f, 930f, 10f, true);
        street("Kilińskiego", false, -218f, 700f, 930f, 8f, false);
        street("Wałowa", false, -112f, 735f, 930f, 8f, false);
        street("25 Czerwca", true, 760f, -250f, -30f, 12f, true);
        street("Reja", true, 824f, -246f, -118f, 8f, false);
        street("Rwańska", true, 900f, -236f, -130f, 8f, false);
        street("Rynek", true, 868f, -236f, -132f, 18f, false);

        // --- Królewska, strona południowa (nieparzyste; pod 1 stoi wieżowiec gracza) ---
        block(60f, 20f, 34f, 12f, 5, TINTS[1], "3", -1, true);
        block(106f, 20f, 30f, 12f, 5, TINTS[2], "5", -1, true);
        block(148f, 20f, 28f, 12f, 4, TINTS[3], "7", -1, true);
        block(174f, 20f, 20f, 12f, 5, TINTS[4], "9", -1, true);
        block(42f, 50f, 36f, 12f, 5, TINTS[0], null, -1, true);
        block(94f, 50f, 32f, 12f, 4, TINTS[5], null, -1, false);
        block(146f, 50f, 30f, 12f, 5, TINTS[2], null, -1, false);
        // --- Królewska, strona północna (parzyste) ---
        block(44f, -26f, 34f, 12f, 5, TINTS[3], "2", 1, true);
        block(92f, -26f, 30f, 12f, 5, TINTS[0], "4", 1, true);
        block(134f, -26f, 28f, 12f, 4, TINTS[4], "6", 1, true);
        block(176f, -26f, 24f, 12f, 5, TINTS[1], "8", 1, true);
        block(40f, -54f, 36f, 12f, 5, TINTS[5], null, 1, true);
        block(92f, -54f, 30f, 12f, 4, TINTS[2], null, 1, true);
        block(250f, -54f, 28f, 12f, 5, TINTS[0], null, 1, false);
        // --- wieżowce przy Królowej Jadwigi (25 i 27 z planu) ---
        block(26f, -102f, 22f, 14f, 11, TINTS[4], "25", 1, true);
        block(60f, -102f, 22f, 14f, 11, TINTS[1], "27", 1, true);
        // --- na północ od Królowej Jadwigi ---
        block(104f, -104f, 30f, 12f, 5, TINTS[3], null, 1, true);
        block(150f, -104f, 28f, 12f, 4, TINTS[5], null, 1, false);
        block(196f, -104f, 26f, 12f, 5, TINTS[2], null, 1, false);
        block(40f, -126f, 34f, 12f, 4, TINTS[0], null, 1, false);
        block(90f, -126f, 30f, 12f, 5, TINTS[4], null, 1, false);
        block(312f, -96f, 24f, 12f, 5, TINTS[1], null, -1, false);
        block(312f, -126f, 24f, 12f, 4, TINTS[3], null, -1, false);
        // --- wschodnia ćwiartka ---
        block(230f, -30f, 28f, 12f, 5, TINTS[1], null, -1, false);
        block(272f, -30f, 28f, 12f, 4, TINTS[4], null, -1, false);
        block(312f, -30f, 24f, 12f, 5, TINTS[3], null, -1, false);
        block(224f, 26f, 28f, 12f, 5, TINTS[0], null, 1, true);
        block(268f, 26f, 28f, 12f, 4, TINTS[2], null, 1, false);
        block(310f, 26f, 24f, 12f, 5, TINTS[5], null, 1, false);
        block(310f, 76f, 24f, 12f, 4, TINTS[4], null, -1, false);
        // --- przy Jana III Sobieskiego ---
        block(96f, 76f, 30f, 12f, 4, TINTS[2], null, 1, false);
        block(140f, 76f, 28f, 12f, 5, TINTS[0], null, 1, false);
        // --- pas między Sobieskiego a Żółkiewskiego ---
        row(96f, 118f, 3, 28f, 12f, 4, -1, false, 0);
        row(230f, 118f, 2, 26f, 12f, 5, -1, false, 2);
    }

    private Michalow() {
    }

    /** Czy punkt leży na jezdni albo w jej pobliżu (żeby nie sadzić tam drzew). */
    public static boolean onStreet(float x, float z, float margin) {
        for (Street s : STREETS) {
            if (s.horizontal) {
                if (x > Math.min(s.from, s.to) - margin && x < Math.max(s.from, s.to) + margin
                        && Math.abs(z - s.pos) < s.width / 2f + margin) {
                    return true;
                }
            } else {
                if (z > Math.min(s.from, s.to) - margin && z < Math.max(s.from, s.to) + margin
                        && Math.abs(x - s.pos) < s.width / 2f + margin) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Czy punkt wpada w blok mieszkalny. */
    public static boolean onBlock(float x, float z, float margin) {
        for (Block b : BLOCKS) {
            if (Math.abs(x - b.x) < b.w / 2f + margin && Math.abs(z - b.z) < b.d / 2f + margin) {
                return true;
            }
        }
        return false;
    }
}
