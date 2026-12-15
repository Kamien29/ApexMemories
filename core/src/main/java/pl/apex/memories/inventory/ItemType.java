package pl.apex.memories.inventory;

import com.badlogic.gdx.graphics.Color;

import pl.apex.memories.localization.Lang;

/**
 * Wszystkie przedmioty gry. Ceny w groszach, ceny orientacyjne dla Polski z 2002 roku.
 * Rozmiary w metrach (używane do wyglądu i pudła kolizyjnego przedmiotu w świecie).
 */
public enum ItemType {
    // jedzenie
    BREAD("Chleb", "Bread", 0.5f, 180, 0.28f, 0.10f, 0.10f, 0xC8964B, Cat.FOOD, 22, null),
    SAUSAGE("Kiełbasa", "Sausage", 0.4f, 550, 0.25f, 0.05f, 0.05f, 0xA33B2B, Cat.FOOD, 28, null),
    SOUP("Zupka chińska", "Instant noodles", 0.1f, 80, 0.12f, 0.04f, 0.12f, 0xE0B030, Cat.FOOD, 18, null),
    PEAS("Puszka groszku", "Tin of peas", 0.4f, 250, 0.08f, 0.11f, 0.08f, 0x3C8F3C, Cat.FOOD, 15, null),
    MILK("Mleko 1 l", "Milk 1 l", 1.0f, 190, 0.07f, 0.20f, 0.07f, 0xF0F0F0, Cat.FOOD, 12, null),
    COLA("Cola 0,5 l", "Cola 0.5 l", 0.55f, 220, 0.07f, 0.20f, 0.07f, 0x8B1A1A, Cat.FOOD, 6, null),
    // narzędzia
    SCREWDRIVERS("Zestaw wkrętaków", "Screwdriver set", 0.4f, 1800, 0.25f, 0.04f, 0.08f, 0xD04020, Cat.TOOL, 0, null),
    ALLEN_KEYS("Klucze imbusowe", "Allen keys", 0.2f, 800, 0.12f, 0.03f, 0.06f, 0x555555, Cat.TOOL, 0, null),
    SOLDER_IRON("Lutownica 40 W", "Soldering iron 40 W", 0.35f, 3200, 0.28f, 0.05f, 0.06f, 0x303030, Cat.TOOL, 0, null),
    SOLDER("Cyna z kalafonią", "Rosin-core solder", 0.1f, 600, 0.10f, 0.03f, 0.10f, 0xB0B0B0, Cat.TOOL, 0, null),
    FRET_FILE("Pilnik do progów", "Fret file", 0.15f, 2500, 0.20f, 0.03f, 0.03f, 0x707070, Cat.TOOL, 0, null),
    SANDPAPER("Papier ścierny", "Sandpaper", 0.05f, 300, 0.23f, 0.01f, 0.28f, 0xB59A5A, Cat.TOOL, 0, null),
    POLISH("Pasta polerska", "Polishing paste", 0.2f, 900, 0.08f, 0.08f, 0.08f, 0xDDDDDD, Cat.TOOL, 0, null),
    WOOD_GLUE("Klej do drewna", "Wood glue", 0.25f, 700, 0.06f, 0.14f, 0.06f, 0xE8D8A0, Cat.TOOL, 0, null),
    SPRAY_PAINT("Farba w sprayu", "Spray paint", 0.4f, 1500, 0.07f, 0.20f, 0.07f, 0x2060C0, Cat.TOOL, 0, null),
    CONTACT_CLEANER("Spray do styków", "Contact cleaner", 0.3f, 1400, 0.06f, 0.18f, 0.06f, 0x30A060, Cat.TOOL, 0, null),
    TUNER_DEVICE("Stroik elektroniczny", "Electronic tuner", 0.1f, 4500, 0.10f, 0.03f, 0.06f, 0x202020, Cat.TOOL, 0, null),
    FEELER_GAUGE("Szczelinomierz", "Feeler gauge", 0.1f, 1600, 0.12f, 0.02f, 0.03f, 0xB0B4B8, Cat.TOOL, 0, null),
    CALIPER("Suwmiarka", "Vernier caliper", 0.2f, 3800, 0.18f, 0.02f, 0.05f, 0xC0C4C8, Cat.TOOL, 0, null),
    WRENCH_SET("Zestaw kluczy", "Wrench set", 3.0f, 8500, 0.40f, 0.08f, 0.25f, 0x607080, Cat.TOOL, 0, null),
    CAR_JACK("Podnośnik", "Car jack", 6.0f, 6000, 0.40f, 0.20f, 0.20f, 0xC03030, Cat.TOOL, 0, null),
    MULTIMETER("Miernik uniwersalny", "Multimeter", 0.3f, 4000, 0.09f, 0.04f, 0.17f, 0xE0C020, Cat.TOOL, 0, null),
    WIRE_CLAMPS("Drut i opaski", "Wire and clamps", 0.2f, 600, 0.15f, 0.05f, 0.10f, 0x888888, Cat.TOOL, 0, null),
    DUCT_TAPE("Taśma izolacyjna", "Insulation tape", 0.1f, 250, 0.07f, 0.03f, 0.07f, 0x111111, Cat.TOOL, 0, null),
    // części do gitary
    STRINGS_SET("Struny .010-.046", "Strings .010-.046", 0.05f, 2400, 0.15f, 0.02f, 0.10f, 0xC0C0A0, Cat.GUITAR, 0, null),
    TUNER_KEYS("Klucze do gitary (komplet)", "Tuning machines (set)", 0.3f, 3500, 0.20f, 0.03f, 0.10f, 0xC0C0C0, Cat.GUITAR, 0, null),
    POT_500K("Potencjometr 500k", "Potentiometer 500k", 0.03f, 500, 0.03f, 0.03f, 0.03f, 0x404040, Cat.GUITAR, 0, null),
    JACK_SOCKET("Gniazdo jack 6,3", "Jack socket", 0.03f, 600, 0.03f, 0.03f, 0.03f, 0x303030, Cat.GUITAR, 0, null),
    SHIELDED_WIRE("Przewód ekranowany", "Shielded wire", 0.1f, 400, 0.10f, 0.03f, 0.10f, 0x222222, Cat.GUITAR, 0, null),
    // części samochodowe (tag = część auta)
    ENGINE_KIT("Zestaw remontowy silnika", "Engine overhaul kit", 8.0f, 28000, 0.40f, 0.20f, 0.30f, 0x7A7A7A, Cat.CAR, 0, "ENGINE"),
    GEARBOX_KIT("Zestaw naprawczy skrzyni", "Gearbox repair kit", 8.0f, 22000, 0.35f, 0.20f, 0.30f, 0x6A6A7A, Cat.CAR, 0, "GEARBOX"),
    CLUTCH_KIT("Sprzęgło (komplet)", "Clutch kit", 6.0f, 19000, 0.30f, 0.12f, 0.30f, 0x8A6A4A, Cat.CAR, 0, "CLUTCH"),
    SHOCKS("Amortyzatory (para)", "Shock absorbers (pair)", 6.0f, 16000, 0.60f, 0.12f, 0.12f, 0x2A5AA0, Cat.CAR, 0, "SUSPENSION"),
    BRAKE_PADS("Klocki hamulcowe", "Brake pads", 2.0f, 5800, 0.25f, 0.06f, 0.15f, 0x555555, Cat.CAR, 0, "BRAKES"),
    WIRING_KIT("Instalacja elektryczna", "Wiring kit", 1.5f, 6500, 0.30f, 0.08f, 0.20f, 0xC05030, Cat.CAR, 0, "ELECTRICAL"),
    ENGINE_OIL("Olej silnikowy 5 l", "Engine oil 5 l", 4.6f, 4200, 0.16f, 0.28f, 0.11f, 0x8A6A20, Cat.CAR, 0, null),
    BATTERY("Akumulator 55 Ah", "Battery 55 Ah", 14.0f, 15000, 0.24f, 0.19f, 0.17f, 0x203060, Cat.CAR, 0, "BATTERY"),
    COOLANT_KIT("Wąż chłodnicy i płyn", "Radiator hose and coolant", 2.5f, 3500, 0.25f, 0.20f, 0.10f, 0x30A0A0, Cat.CAR, 0, "COOLING"),
    FUEL_PUMP("Pompa paliwa", "Fuel pump", 1.2f, 9500, 0.15f, 0.10f, 0.10f, 0x909030, Cat.CAR, 0, "FUEL"),
    EXHAUST("Tłumik", "Muffler", 5.0f, 12000, 0.70f, 0.18f, 0.22f, 0x606060, Cat.CAR, 0, "EXHAUST"),
    BODY_PANEL("Blacha i szpachla", "Sheet metal and filler", 4.0f, 7000, 0.60f, 0.04f, 0.40f, 0x8090A0, Cat.CAR, 0, "BODY"),
    TYRE("Opona", "Tyre", 8.0f, 11000, 0.60f, 0.60f, 0.20f, 0x1A1A1A, Cat.CAR, 0, "TYRES"),
    // drobne części silnika do samodzielnego demontażu i montażu
    AIR_FILTER("Filtr powietrza", "Air filter", 0.3f, 1600, 0.16f, 0.08f, 0.16f, 0x8A8A70, Cat.CAR, 0, "ENGINE_AIR_FILTER"),
    SPARK_PLUGS("Świece zapłonowe (komplet)", "Spark plugs (set)", 0.4f, 2800, 0.18f, 0.08f, 0.14f, 0xB8B8C0, Cat.CAR, 0, "ENGINE_SPARK_PLUGS"),
    CARBURETTOR("Gaźnik", "Carburettor", 1.8f, 12500, 0.26f, 0.18f, 0.22f, 0x9A9A90, Cat.CAR, 0, "ENGINE_CARBURETTOR"),
    TIMING_BELT("Pasek rozrządu", "Timing belt", 0.5f, 4200, 0.24f, 0.04f, 0.24f, 0x28282A, Cat.CAR, 0, "ENGINE_TIMING_BELT"),
    WATER_PUMP("Pompa wody", "Water pump", 1.4f, 7600, 0.22f, 0.18f, 0.20f, 0x8A8A8A, Cat.CAR, 0, "ENGINE_WATER_PUMP"),
    RADIATOR("Chłodnica", "Radiator", 4.8f, 11500, 0.58f, 0.48f, 0.10f, 0x6A7A82, Cat.CAR, 0, "ENGINE_RADIATOR"),
    ALTERNATOR("Alternator", "Alternator", 3.2f, 9800, 0.24f, 0.22f, 0.20f, 0x8A8A80, Cat.CAR, 0, "ENGINE_ALTERNATOR"),
    STARTER_MOTOR("Rozrusznik", "Starter motor", 2.8f, 8900, 0.26f, 0.20f, 0.18f, 0x6A6A70, Cat.CAR, 0, "ENGINE_STARTER"),
    OIL_FILTER("Filtr oleju", "Oil filter", 0.4f, 1200, 0.10f, 0.14f, 0.10f, 0xB0A040, Cat.CAR, 0, "ENGINE_OIL_FILTER"),
    // inne
    BAG("Torba z zakupami", "Shopping bag", 0.2f, 0, 0.30f, 0.30f, 0.18f, 0xE0E0E0, Cat.MISC, 0, null),
    GEAR_CRATE("Karton ze sprzętem", "Gear box", 12f, 0, 0.55f, 0.45f, 0.40f, 0xB08848, Cat.MISC, 0, null),
    DAD_TOOLBOX("Skrzynka z narzędziami taty", "Dad's toolbox", 9f, 0, 0.46f, 0.22f, 0.24f, 0xA03020, Cat.TOOL, 0, null);

    public enum Cat { FOOD, TOOL, GUITAR, CAR, MISC }

    public final String pl;
    public final String en;
    public final float weight;
    public final int price;
    public final float w;
    public final float h;
    public final float d;
    public final int rgb;
    public final Cat cat;
    public final int food;
    public final String tag;

    ItemType(String pl, String en, float weight, int price, float w, float h, float d,
             int rgb, Cat cat, int food, String tag) {
        this.pl = pl;
        this.en = en;
        this.weight = weight;
        this.price = price;
        this.w = w;
        this.h = h;
        this.d = d;
        this.rgb = rgb;
        this.cat = cat;
        this.food = food;
        this.tag = tag;
    }

    public String label() {
        return Lang.pick(pl, en);
    }

    public Color color() {
        return new Color((rgb << 8) | 0xff);
    }

    /** Zużywa się stopniowo (jakość = ile zostało). */
    public boolean isConsumable() {
        switch (this) {
            case SOLDER:
            case SPRAY_PAINT:
            case CONTACT_CLEANER:
            case POLISH:
            case WOOD_GLUE:
            case SANDPAPER:
            case STRINGS_SET:
                return true;
            default:
                return false;
        }
    }

    public static ItemType forTag(String tag) {
        for (ItemType t : values()) {
            if (tag.equals(t.tag)) {
                return t;
            }
        }
        return null;
    }
}
