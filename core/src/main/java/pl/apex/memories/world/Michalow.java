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
    public static final float NORTH = -198f;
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
    /** MOSiR Delfin przy Piastowskiej 17: na północny zachód od Parku Michałów. */
    public static final float POOL_X = 230f;
    public static final float POOL_Z = -166f;
    /** Targowisko osiedlowe przy południowej krawędzi parku. */
    public static final float TARGOWISKO_X = 290f;
    public static final float TARGOWISKO_Z = -54f;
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
        /** Obrót rzutu budynku w stopniach, potrzebny dla skośnych pierzei i długich bloków. */
        public final float yawDeg;

        Block(float x, float z, float w, float d, int storeys, int tint, String number, int entranceSide, boolean detailed) {
            this(x, z, w, d, storeys, tint, number, entranceSide, detailed, 0f);
        }

        Block(float x, float z, float w, float d, int storeys, int tint, String number,
              int entranceSide, boolean detailed, float yawDeg) {
            this.x = x;
            this.z = z;
            this.w = w;
            this.d = d;
            this.storeys = storeys;
            this.tint = tint;
            this.number = number;
            this.entranceSide = entranceSide;
            this.detailed = detailed;
            this.yawDeg = yawDeg;
        }
    }

    public static final ArrayList<Street> STREETS = new ArrayList<Street>();

    /** Rodzaj drogi w zwektoryzowanej siatce Michałowa. */
    public enum RoadType { ARTERIAL, COLLECTOR, LOCAL, FOOTWAY }

    /** Jedna ciągła droga, zachowująca nazwę i kolejność węzłów z planu. */
    public static final class RoadPath {
        public final String name;
        public final float width;
        public final RoadType type;
        public final float[] points;

        RoadPath(String name, float width, RoadType type, float[] points) {
            this.name = name;
            this.width = width;
            this.type = type;
            this.points = points;
        }

        public int nodeCount() { return points.length / 2; }
        public float x(int node) { return points[node * 2]; }
        public float z(int node) { return points[node * 2 + 1]; }
    }

    /** Odcinek jest renderowany w 3D i na minimapie; z tego samego grafu korzystają kolizje dekoracji. */
    public static final class RoadSegment {
        public final String name;
        public final float x1, z1, x2, z2, width;
        public final boolean main;
        public final boolean footway;

        RoadSegment(String name, float x1, float z1, float x2, float z2,
                    float width, boolean main, boolean footway) {
            this.name = name;
            this.x1 = x1; this.z1 = z1; this.x2 = x2; this.z2 = z2;
            this.width = width; this.main = main; this.footway = footway;
        }
    }

    /** Zielone wnętrza kwartałów i niewielkie skwery pomiędzy blokami. */
    public static final class GreenPatch {
        public final float x, z, w, d, yawDeg;
        GreenPatch(float x, float z, float w, float d, float yawDeg) {
            this.x = x; this.z = z; this.w = w; this.d = d; this.yawDeg = yawDeg;
        }
    }

    /** Otwarty parking osiedlowy z wyznaczonymi miejscami. */
    public static final class ParkingLot {
        public final float x, z, w, d, yawDeg;
        public final int spaces;
        ParkingLot(float x, float z, float w, float d, float yawDeg, int spaces) {
            this.x = x; this.z = z; this.w = w; this.d = d; this.yawDeg = yawDeg; this.spaces = spaces;
        }
    }

    /** Główna baza wektorowa: jedna lista ścieżek, wspólna dla świata 3D, minimapy i testów. */
    public static final ArrayList<RoadPath> ROAD_GRID = new ArrayList<RoadPath>();
    /** Spłaszczone krawędzie grafu. */
    public static final ArrayList<RoadSegment> ESTATE_ROADS = new ArrayList<RoadSegment>();
    public static final ArrayList<GreenPatch> GREEN_PATCHES = new ArrayList<GreenPatch>();
    public static final ArrayList<ParkingLot> PARKING_LOTS = new ArrayList<ParkingLot>();
    public static final ArrayList<Block> BLOCKS = new ArrayList<Block>();

    private static final int[] TINTS = {0xF2EADA, 0xE6E2EE, 0xEFE8D4, 0xE2EDE2, 0xF0E2D6, 0xE8E8E0};

    private static void street(String name, boolean horizontal, float pos, float from, float to, float width, boolean main) {
        STREETS.add(new Street(name, horizontal, pos, from, to, width, main));
    }

    private static void block(float x, float z, float w, float d, int storeys, int tint, String number, int side, boolean detailed) {
        BLOCKS.add(new Block(x, z, w, d, storeys, tint, number, side, detailed));
    }

    private static void block(float x, float z, float w, float d, int storeys, int tint,
                              String number, int side, boolean detailed, float yawDeg) {
        BLOCKS.add(new Block(x, z, w, d, storeys, tint, number, side, detailed, yawDeg));
    }

    private static void path(String name, float width, RoadType type, float... points) {
        if (points == null || points.length < 4 || (points.length & 1) != 0) {
            throw new IllegalArgumentException("Road path needs at least two x/z nodes: " + name);
        }
        RoadPath roadPath = new RoadPath(name, width, type, points.clone());
        ROAD_GRID.add(roadPath);
        boolean main = type == RoadType.ARTERIAL || type == RoadType.COLLECTOR;
        boolean footway = type == RoadType.FOOTWAY;
        for (int i = 0; i < points.length - 2; i += 2) {
            ESTATE_ROADS.add(new RoadSegment(name, points[i], points[i + 1],
                    points[i + 2], points[i + 3], width, main, footway));
        }
    }

    private static void green(float x, float z, float w, float d, float yawDeg) {
        GREEN_PATCHES.add(new GreenPatch(x, z, w, d, yawDeg));
    }

    private static void parking(float x, float z, float w, float d, float yawDeg, int spaces) {
        PARKING_LOTS.add(new ParkingLot(x, z, w, d, yawDeg, spaces));
    }

    private static void row(float x0, float z, int count, float w, float d, int storeys, int side, boolean detailed, int seed) {
        for (int i = 0; i < count; i++) {
            block(x0 + i * (w + 11f), z, w, d, storeys, TINTS[(i + seed) % TINTS.length], null, side, detailed);
        }
    }

    static {
        // Siatka z planu osiedla Michałów i dwóch zrzutów użytkownika.
        // Dane są ręcznie zwektoryzowane z planu, nie pobrane jako surowy eksport Overpass.
        // Królowej Jadwigi jest osią centralną; Sobieskiego, Łokietka i Piastowska
        // składają się na półkolisty układ osiedla. Warszawska zamyka zachód, Mieszka I wschód.

        // --- Ulice graniczne i główne osie ---
        path("Warszawska", 14f, RoadType.ARTERIAL,
                -42f, -205f, -43f, -170f, -44f, -135f, -45f, -102f,
                -47f, -72f, -48f, -40f, -48f, -5f, -47f, 35f,
                -49f, 75f, -58f, 112f, -75f, 142f, -102f, 160f);
        path("Piastowska", 9f, RoadType.COLLECTOR,
                50f, -151f, 82f, -159f, 118f, -165f, 154f, -166f,
                190f, -161f, 225f, -153f, 260f, -146f, 296f, -143f,
                330f, -148f);
        path("Królowej Jadwigi", 12f, RoadType.ARTERIAL,
                -48f, -72f, -12f, -72f, 28f, -71f, 70f, -69f,
                112f, -68f, 154f, -68f, 198f, -69f, 240f, -71f,
                282f, -73f, 330f, -76f);
        path("Królewska", 8f, RoadType.COLLECTOR,
                -48f, 0f, -20f, 1f, 12f, 1f, 48f, 0f,
                84f, -2f, 120f, -5f, 154f, -9f, 190f, -15f,
                205f, -30f, 207f, -49f);
        path("Władysława Łokietka", 8f, RoadType.COLLECTOR,
                -8f, -170f, -19f, -149f, -30f, -126f, -39f, -103f,
                -45f, -82f, -48f, -72f, -48f, -39f, -47f, -5f,
                -39f, 30f, -24f, 62f, -4f, 88f, 20f, 105f);
        path("Jana III Sobieskiego", 9f, RoadType.COLLECTOR,
                -24f, 104f, 10f, 96f, 48f, 92f, 88f, 93f,
                126f, 98f, 164f, 105f, 204f, 114f, 246f, 124f,
                286f, 133f, 326f, 140f);
        path("Stanisława Żółkiewskiego", 14f, RoadType.ARTERIAL,
                -110f, 160f, -76f, 165f, -38f, 170f, 2f, 175f,
                44f, 180f, 88f, 184f, 132f, 186f, 178f, 186f,
                224f, 183f, 270f, 177f, 330f, 168f);
        path("Mieszka I", 10f, RoadType.ARTERIAL,
                330f, -164f, 331f, -130f, 333f, -96f, 335f, -60f,
                337f, -24f, 337f, 12f, 335f, 48f, 332f, 84f,
                330f, 120f, 330f, 168f);
        path("Jagiellońska", 8f, RoadType.COLLECTOR,
                180f, 46f, 212f, 48f, 246f, 51f, 282f, 54f, 330f, 52f);
        path("Józefowska", 7f, RoadType.COLLECTOR,
                252f, -148f, 260f, -126f, 268f, -105f, 276f, -85f,
                285f, -65f, 298f, -48f, 318f, -34f, 337f, -24f);

        // --- Łączniki między głównymi ulicami, półkolisty układ północnych kwartałów ---
        path("Łącznik północno-zachodni", 6f, RoadType.LOCAL,
                -8f, -170f, 12f, -155f, 25f, -136f, 28f, -115f);
        path("Pętla przy Piastowskiej I", 5.5f, RoadType.LOCAL,
                28f, -115f, 49f, -107f, 72f, -106f, 91f, -118f,
                92f, -136f, 82f, -151f);
        path("Pętla przy Piastowskiej II", 5.5f, RoadType.LOCAL,
                92f, -136f, 112f, -123f, 135f, -116f, 160f, -120f,
                178f, -137f, 190f, -161f);
        path("Łącznik Łokietka północ", 5.5f, RoadType.LOCAL,
                -19f, -149f, 3f, -132f, 12f, -111f, 8f, -91f,
                -5f, -77f);
        path("Łącznik Łokietka środek", 5.5f, RoadType.LOCAL,
                -39f, -103f, -19f, -94f, 3f, -93f, 22f, -101f,
                36f, -116f);
        path("Łącznik zachodni", 5.5f, RoadType.LOCAL,
                -48f, -72f, -24f, -65f, -4f, -52f, 7f, -34f,
                7f, -15f, -4f, 0f);
        path("Dojazd zachodni I", 5.2f, RoadType.LOCAL,
                -47f, -5f, -27f, -15f, -8f, -24f, 14f, -26f,
                35f, -20f);
        path("Dojazd zachodni II", 5.2f, RoadType.LOCAL,
                -24f, 62f, -8f, 49f, 12f, 38f, 34f, 34f,
                56f, 42f, 70f, 59f);
        path("Dojazd południowo-zachodni", 5.2f, RoadType.LOCAL,
                -4f, 88f, 18f, 73f, 42f, 67f, 65f, 71f,
                82f, 88f, 88f, 93f);

        // --- Główne ulice osiedlowe między długimi blokami ---
        path("Aleja wewnętrzna A", 5.5f, RoadType.LOCAL,
                12f, -34f, 34f, -31f, 58f, -34f, 78f, -47f,
                98f, -53f, 119f, -51f);
        path("Aleja wewnętrzna B", 5.5f, RoadType.LOCAL,
                119f, -51f, 139f, -39f, 160f, -29f, 182f, -32f,
                202f, -45f, 220f, -60f);
        path("Aleja wewnętrzna C", 5.5f, RoadType.LOCAL,
                34f, -31f, 30f, -8f, 44f, 11f, 66f, 19f,
                91f, 18f, 112f, 8f, 130f, -7f);
        path("Aleja wewnętrzna D", 5.5f, RoadType.LOCAL,
                130f, -7f, 148f, 12f, 170f, 25f, 194f, 27f,
                217f, 17f, 232f, -1f);
        path("Łącznik centralny", 5.5f, RoadType.LOCAL,
                78f, -47f, 79f, -21f, 95f, -4f, 112f, 8f);
        path("Łącznik wschodni", 5.5f, RoadType.LOCAL,
                220f, -60f, 243f, -45f, 260f, -25f, 278f, -8f,
                302f, 3f, 330f, 12f);
        path("Dojazd do targowiska", 5.2f, RoadType.LOCAL,
                240f, -71f, 255f, -53f, 275f, -39f, 299f, -35f,
                322f, -43f, 337f, -57f);
        path("Droga przy parku", 5.5f, RoadType.LOCAL,
                225f, -153f, 248f, -135f, 270f, -117f, 283f, -96f,
                290f, -73f, 285f, -52f);
        path("Dojazd do Delfina", 5.5f, RoadType.LOCAL,
                190f, -161f, 212f, -148f, 231f, -128f, 250f, -108f);
        path("Dojazd do szkoły Piastowska", 5.2f, RoadType.LOCAL,
                154f, -166f, 176f, -147f, 198f, -132f, 220f, -127f,
                242f, -133f);
        path("Wschodni łuk osiedla", 6f, RoadType.LOCAL,
                285f, -52f, 305f, -40f, 329f, -25f, 338f, -4f,
                339f, 22f, 330f, 52f, 326f, 87f);
        path("Południowy łącznik", 5.5f, RoadType.LOCAL,
                88f, 93f, 112f, 77f, 140f, 73f, 168f, 82f,
                190f, 98f, 204f, 114f);
        path("Łącznik Sobieskiego", 5.5f, RoadType.LOCAL,
                126f, 98f, 127f, 75f, 144f, 58f, 168f, 52f,
                180f, 46f);
        path("Wewnętrzna pętla południowa", 5.5f, RoadType.LOCAL,
                164f, 105f, 184f, 89f, 211f, 84f, 237f, 91f,
                258f, 107f, 271f, 129f, 286f, 133f);
        path("Dojazd wschodni południe", 5.5f, RoadType.LOCAL,
                237f, 91f, 258f, 74f, 286f, 69f, 313f, 82f,
                330f, 120f);

        // --- Pętle parkingowe i dojazdy do kwartałów z fotografii osiedla ---
        path("Pętla zachodnia A", 5f, RoadType.LOCAL,
                -27f, -15f, -9f, -8f, 10f, -10f, 23f, -24f,
                24f, -43f, 12f, -58f, -5f, -65f);
        path("Pętla zachodnia B", 5f, RoadType.LOCAL,
                35f, -20f, 52f, -9f, 71f, -5f, 89f, -13f,
                98f, -30f, 91f, -47f, 78f, -56f);
        path("Pętla środkowa A", 5f, RoadType.LOCAL,
                112f, 8f, 132f, 0f, 152f, 2f, 166f, 17f,
                162f, 36f, 145f, 49f, 130f, 48f);
        path("Pętla środkowa B", 5f, RoadType.LOCAL,
                170f, 25f, 190f, 14f, 210f, 16f, 225f, 32f,
                222f, 50f, 206f, 62f, 187f, 61f);
        path("Pętla wschodnia A", 5f, RoadType.LOCAL,
                232f, -1f, 252f, 9f, 270f, 24f, 273f, 43f,
                260f, 60f, 241f, 65f);
        path("Pętla wschodnia B", 5f, RoadType.LOCAL,
                302f, 3f, 315f, 19f, 311f, 39f, 296f, 52f,
                278f, 51f);
        path("Pętla północno-wschodnia", 5f, RoadType.LOCAL,
                260f, -146f, 278f, -131f, 299f, -119f,
                319f, -122f, 330f, -148f);

        // --- Ścieżki piesze wzdłuż zieleni, do basenu, parku i targowiska ---
        path("Alejka parkowa północna", 2.2f, RoadType.FOOTWAY,
                230f, -128f, 248f, -113f, 264f, -95f, 278f, -76f);
        path("Alejka parkowa południowa", 2.2f, RoadType.FOOTWAY,
                266f, -117f, 279f, -102f, 292f, -86f, 302f, -69f);
        path("Alejka do targowiska", 2.2f, RoadType.FOOTWAY,
                270f, -63f, 281f, -45f, 292f, -27f);
        path("Alejka centralna A", 2f, RoadType.FOOTWAY,
                48f, -54f, 62f, -38f, 78f, -25f, 94f, -15f);
        path("Alejka centralna B", 2f, RoadType.FOOTWAY,
                145f, -35f, 160f, -18f, 176f, -3f, 190f, 12f);
        path("Alejka południowa A", 2f, RoadType.FOOTWAY,
                90f, 48f, 104f, 62f, 121f, 75f);
        path("Alejka południowa B", 2f, RoadType.FOOTWAY,
                194f, 72f, 214f, 82f, 236f, 94f);
        path("Alejka szkolna Piastowska", 2.2f, RoadType.FOOTWAY,
                180f, -149f, 202f, -136f, 220f, -127f);

        // Ulice centrum Radomia: osobna, przybliżona kontynuacja na południe od Michałowa.
        street("Malczewskiego", false, -154f, 690f, 930f, 10f, true);
        street("Kilińskiego", false, -218f, 700f, 930f, 8f, false);
        street("Wałowa", false, -112f, 735f, 930f, 8f, false);
        street("25 Czerwca", true, 760f, -250f, -30f, 12f, true);
        street("Reja", true, 824f, -246f, -118f, 8f, false);
        street("Rwańska", true, 900f, -236f, -130f, 8f, false);
        street("Rynek", true, 868f, -236f, -132f, 18f, false);

        // Zieleń, parkingi i bloki są rozmieszczone osobno; współrzędne dróg są nadrzędne.
        green(-5f, -34f, 34f, 46f, -7f);
        green(57f, -37f, 28f, 43f, 4f);
        green(104f, -39f, 37f, 35f, 7f);
        green(190f, -35f, 42f, 43f, -8f);
        green(279f, -29f, 35f, 39f, 3f);
        green(4f, 48f, 35f, 35f, -8f);
        green(78f, 49f, 42f, 34f, 6f);
        green(171f, 68f, 42f, 36f, -5f);
        green(267f, 65f, 37f, 43f, 5f);
        green(35f, 119f, 38f, 19f, 3f);
        green(112f, 126f, 32f, 17f, -4f);
        green(205f, 128f, 39f, 18f, 4f);

        parking(-16f, 8f, 15f, 37f, -3f, 9);
        parking(118f, 99f, 16f, 28f, 6f, 8);
        parking(186f, -2f, 15f, 31f, -4f, 8);
        parking(285f, 106f, 15f, 34f, 4f, 9);
        parking(42f, 129f, 17f, 20f, 0f, 6);

        // --- Zabudowa zachowuje lokalizacje budynków i wielkość kwartałów z dotychczasowego modelu ---
        block(60f, 20f, 34f, 12f, 5, TINTS[1], "3", -1, true);
        block(106f, 20f, 30f, 12f, 5, TINTS[2], "5", -1, true);
        block(148f, 20f, 28f, 12f, 4, TINTS[3], "7", -1, true);
        block(174f, 20f, 20f, 12f, 5, TINTS[4], "9", -1, true);
        block(92f, -26f, 30f, 12f, 5, TINTS[0], "4", 1, true);
        block(134f, -26f, 28f, 12f, 4, TINTS[4], "6", 1, true);
        block(92f, -54f, 30f, 12f, 4, TINTS[2], null, 1, true);
        block(250f, -54f, 28f, 12f, 5, TINTS[0], null, 1, false);
        block(26f, -102f, 22f, 14f, 11, TINTS[4], "25", 1, true);
        block(60f, -102f, 22f, 14f, 11, TINTS[1], "27", 1, true);
        block(104f, -104f, 30f, 12f, 5, TINTS[3], null, 1, true);
        block(150f, -104f, 28f, 12f, 4, TINTS[5], null, 1, false);
        block(196f, -104f, 26f, 12f, 5, TINTS[2], null, 1, false);
        block(40f, -126f, 34f, 12f, 4, TINTS[0], null, 1, false);
        block(90f, -126f, 30f, 12f, 5, TINTS[4], null, 1, false);
        block(312f, -96f, 24f, 12f, 5, TINTS[1], null, -1, false);
        block(312f, -126f, 24f, 12f, 4, TINTS[3], null, -1, false);
        block(230f, -30f, 28f, 12f, 5, TINTS[1], null, -1, false);
        block(272f, -30f, 28f, 12f, 4, TINTS[4], null, -1, false);
        block(312f, -30f, 24f, 12f, 5, TINTS[3], null, -1, false);
        block(224f, 26f, 28f, 12f, 5, TINTS[0], null, 1, true);
        block(268f, 26f, 28f, 12f, 4, TINTS[2], null, 1, false);
        block(310f, 26f, 24f, 12f, 5, TINTS[5], null, 1, false);
        block(310f, 76f, 24f, 12f, 4, TINTS[4], null, -1, false);
        block(96f, 76f, 30f, 12f, 4, TINTS[2], null, 1, false);
        block(140f, 76f, 28f, 12f, 5, TINTS[0], null, 1, false);
        block(-5f, -43f, 12f, 34f, 5, TINTS[0], null, 1, true, -6f);
        block(43f, -43f, 12f, 38f, 5, TINTS[4], null, -1, true, 4f);
        block(92f, -43f, 34f, 11f, 5, TINTS[2], null, -1, true, -7f);
        block(166f, -43f, 12f, 39f, 5, TINTS[1], null, 1, true, 5f);
        block(218f, -40f, 12f, 37f, 5, TINTS[3], null, -1, true, -4f);
        block(284f, -34f, 32f, 11f, 4, TINTS[5], null, 1, true, 5f);
        block(26f, 48f, 37f, 11f, 4, TINTS[3], null, -1, true, -5f);
        block(81f, 47f, 12f, 34f, 5, TINTS[1], null, 1, true, 6f);
        block(145f, 53f, 35f, 11f, 5, TINTS[4], null, -1, true, -4f);
        block(204f, 64f, 12f, 38f, 5, TINTS[0], null, 1, true, 5f);
        block(271f, 62f, 12f, 36f, 4, TINTS[2], null, -1, true, -5f);
        block(93f, 126f, 38f, 11f, 4, TINTS[5], null, 1, false, 3f);
        block(165f, 128f, 12f, 29f, 5, TINTS[2], null, -1, true, -4f);
        block(250f, 126f, 36f, 11f, 5, TINTS[1], null, 1, false, 4f);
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
        for (RoadSegment road : ESTATE_ROADS) {
            float dx = road.x2 - road.x1;
            float dz = road.z2 - road.z1;
            float length2 = dx * dx + dz * dz;
            float t = length2 < 0.0001f ? 0f
                    : Math.max(0f, Math.min(1f, ((x - road.x1) * dx + (z - road.z1) * dz) / length2));
            float px = road.x1 + t * dx;
            float pz = road.z1 + t * dz;
            float ex = x - px;
            float ez = z - pz;
            float limit = road.width / 2f + margin;
            if (ex * ex + ez * ez < limit * limit) return true;
        }
        return false;
    }

    /** Czy punkt wpada w bryłę bloku, z uwzględnieniem kąta ustawienia budynku. */
    public static boolean onBlock(float x, float z, float margin) {
        for (Block b : BLOCKS) {
            float rad = b.yawDeg * (float) Math.PI / 180f;
            float dx = x - b.x;
            float dz = z - b.z;
            float localX = dx * (float) Math.cos(rad) - dz * (float) Math.sin(rad);
            float localZ = dx * (float) Math.sin(rad) + dz * (float) Math.cos(rad);
            if (Math.abs(localX) < b.w / 2f + margin && Math.abs(localZ) < b.d / 2f + margin) {
                return true;
            }
        }
        return false;
    }
}
