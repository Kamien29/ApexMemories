package pl.apex.memories.world;

import java.util.Random;

import com.badlogic.gdx.graphics.Color;

import pl.apex.memories.band.Booking;
import pl.apex.memories.band.ConcertPanel;
import pl.apex.memories.band.RehearsalPanel;
import pl.apex.memories.economy.JobPanel;
import pl.apex.memories.economy.Money;
import pl.apex.memories.economy.OrdersPanel;
import pl.apex.memories.economy.PawnPanel;
import pl.apex.memories.economy.Shopping;
import pl.apex.memories.game.GameContext;
import pl.apex.memories.guitar.GuitarWorkbenchPanel;
import pl.apex.memories.inventory.ItemStack;
import pl.apex.memories.inventory.ItemType;
import pl.apex.memories.localization.Lang;

/**
 * Zawartość wnętrz (sklepy, warsztaty, złomowisko, klub, bar, sala prób, hurtownia). Ściany zewnętrzne,
 * drzwi i dach budują się razem z budynkiem; tu jest podłoga, sufit, okładziny, meble i towar.
 * Współrzędne lokalne: początek w środku wnętrza, +z w stronę drzwi.
 */
public final class InteriorAreas {
    private static final ItemType[] FOOD = {ItemType.BREAD, ItemType.SAUSAGE, ItemType.SOUP, ItemType.PEAS, ItemType.MILK, ItemType.COLA};
    private static final ItemType[] MUSIC = {ItemType.STRINGS_SET, ItemType.TUNER_KEYS, ItemType.TUNER_DEVICE, ItemType.POLISH, ItemType.CONTACT_CLEANER};
    private static final ItemType[] ELEC = {ItemType.SOLDER_IRON, ItemType.SOLDER, ItemType.POT_500K, ItemType.JACK_SOCKET,
            ItemType.SHIELDED_WIRE, ItemType.MULTIMETER, ItemType.DUCT_TAPE, ItemType.CONTACT_CLEANER};
    private static final ItemType[] HARDWARE = {ItemType.SCREWDRIVERS, ItemType.ALLEN_KEYS, ItemType.FRET_FILE, ItemType.SANDPAPER,
            ItemType.WOOD_GLUE, ItemType.SPRAY_PAINT, ItemType.WRENCH_SET, ItemType.CAR_JACK, ItemType.WIRE_CLAMPS, ItemType.DUCT_TAPE,
            ItemType.FEELER_GAUGE, ItemType.CALIPER};
    private static final ItemType[] AUTO = {ItemType.BRAKE_PADS, ItemType.COOLANT_KIT, ItemType.WIRING_KIT,
            ItemType.BODY_PANEL, ItemType.ENGINE_OIL, ItemType.DUCT_TAPE, ItemType.AIR_FILTER,
            ItemType.SPARK_PLUGS, ItemType.CARBURETTOR, ItemType.TIMING_BELT, ItemType.WATER_PUMP,
            ItemType.RADIATOR, ItemType.ALTERNATOR, ItemType.STARTER_MOTOR, ItemType.OIL_FILTER,
            ItemType.FUEL_PUMP, ItemType.BATTERY};

    private InteriorAreas() {
    }

    public static float ceilingHeight(AreaId id) {
        switch (id) {
            case CLUB: return 4.5f;
            case WAREHOUSE: return 5.5f;
            case REHEARSAL: return 3.4f;
            case GARAGE: case WORKSHOP: return 4.0f;
            default: return 3.2f;
        }
    }

    /** Wypełnia wnętrze budynku (area ma już ustawiony początek układu i otwartą grupę). */
    public static void fill(Area a, AreaId id, float w, float d, float doorLx, GameContext ctx) {
        shell(a, id, w, d, doorLx);
        switch (id) {
            case SHOP_FOOD:
                shop(a, FOOD, w, d, "halina");
                break;
            case SHOP_MUSIC:
                shop(a, MUSIC, w, d, "maciek");
                gearCounter(a, w, d);
                break;
            case SHOP_ELEC:
                shop(a, ELEC, w, d, "ola");
                break;
            case SHOP_HARDWARE:
                shop(a, HARDWARE, w, d, null);
                break;
            case SHOP_AUTO:
                shop(a, AUTO, w, d, null);
                autoOrders(a, w, d);
                break;
            case KIOSK:
                shop(a, new ItemType[]{ItemType.COLA, ItemType.SOUP, ItemType.BREAD, ItemType.SAUSAGE}, w, d, null);
                break;
            case PAWN:
                pawn(a, d);
                break;
            case JUNKYARD:
                junkyard(a, ctx, w, d);
                break;
            case GARAGE:
                garage(a);
                break;
            case WORKSHOP:
                workshop(a);
                break;
            case LUTHIER:
                luthier(a, d);
                break;
            case CLUB:
                club(a);
                break;
            case BAR:
                bar(a);
                break;
            case REHEARSAL:
                rehearsal(a);
                break;
            case WAREHOUSE:
                warehouse(a);
                break;
            default:
                break;
        }
    }

    private static void shell(Area a, AreaId id, float w, float d, float doorLx) {
        Textures.Kind floor;
        Color tint = Color.WHITE;
        Color lining;
        switch (id) {
            case CLUB:
                floor = Textures.Kind.WOOD_FLOOR;
                tint = new Color(0.45f, 0.4f, 0.45f, 1f);
                lining = new Color(0.35f, 0.3f, 0.42f, 1f);
                break;
            case BAR:
                floor = Textures.Kind.WOOD_FLOOR;
                tint = new Color(0.8f, 0.7f, 0.6f, 1f);
                lining = new Color(0.75f, 0.55f, 0.45f, 1f);
                break;
            case REHEARSAL:
                floor = Textures.Kind.CARPET;
                lining = new Color(0.55f, 0.55f, 0.6f, 1f);
                break;
            case LUTHIER:
                floor = Textures.Kind.WOOD_FLOOR;
                lining = new Color(0.9f, 0.85f, 0.7f, 1f);
                break;
            case GARAGE:
            case WORKSHOP:
            case WAREHOUSE:
                floor = Textures.Kind.CONCRETE;
                lining = new Color(0.7f, 0.72f, 0.7f, 1f);
                break;
            case JUNKYARD:
                floor = Textures.Kind.DIRT;
                lining = Color.WHITE;
                break;
            default:
                floor = Textures.Kind.LINOLEUM;
                lining = new Color(0.95f, 0.92f, 0.82f, 1f);
                break;
        }
        a.visualTex(0f, 0.012f, 0f, w, 0.02f, d, Textures.get(floor), 2f, 2f, tint);
        if (id.outdoor) {
            return;
        }
        float h = ceilingHeight(id);
        a.visualTex(0f, h, 0f, w, 0.08f, d, Textures.get(Textures.Kind.PLASTER), 2f, 2f, new Color(0.95f, 0.95f, 0.92f, 1f));
        for (int i = -1; i <= 1; i += 2) {
            a.visual(i * w / 4f, h - 0.06f, 0f, 1.4f, 0.04f, 0.2f, 0xFFF8E0);
        }
        a.visualTex(0f, h / 2f, -d / 2f + 0.01f, w, h, 0.02f, Textures.get(Textures.Kind.PLASTER), 2f, 2f, lining);
        a.visualTex(-w / 2f + 0.01f, h / 2f, 0f, 0.02f, h, d, Textures.get(Textures.Kind.PLASTER), 2f, 2f, lining);
        a.visualTex(w / 2f - 0.01f, h / 2f, 0f, 0.02f, h, d, Textures.get(Textures.Kind.PLASTER), 2f, 2f, lining);
        float left = doorLx - 0.6f + w / 2f;
        float right = w / 2f - (doorLx + 0.6f);
        if (left > 0.1f) {
            a.visualTex(-w / 2f + left / 2f, h / 2f, d / 2f - 0.01f, left, h, 0.02f, Textures.get(Textures.Kind.PLASTER), 2f, 2f, lining);
        }
        if (right > 0.1f) {
            a.visualTex(w / 2f - right / 2f, h / 2f, d / 2f - 0.01f, right, h, 0.02f, Textures.get(Textures.Kind.PLASTER), 2f, 2f, lining);
        }
    }

    // --- sklepy ---

    private static void shelves(Area a, ItemType[] stock, float w, float d) {
        int columns = (stock.length + 2) / 3;
        float length = columns * 0.6f + 0.2f;
        float startX = -w / 2f + 1.0f;
        float shelfZ = -d / 2f + 0.5f;
        float cx = startX - 0.1f + length / 2f;
        for (int level = 0; level < 3; level++) {
            a.solidTex(cx, 0.5f + level * 0.5f, shelfZ, length, 0.04f, 0.5f, Textures.Kind.WOOD, 0.5f);
        }
        a.solid(cx, 0.95f, -d / 2f + 0.2f, length, 1.9f, 0.06f, 0x5A4228);
        a.solid(startX - 0.1f, 0.95f, shelfZ, 0.04f, 1.9f, 0.5f, 0x5A4228);
        a.solid(startX - 0.1f + length, 0.95f, shelfZ, 0.04f, 1.9f, 0.5f, 0x5A4228);
        for (int i = 0; i < stock.length; i++) {
            ItemType t = stock[i];
            int level = i % 3;
            int col = i / 3;
            float x = startX + col * 0.6f + 0.25f;
            float base = 0.52f + level * 0.5f;
            if (t.weight >= 3f) {
                a.addSale(t, 1f, t.price, x, base, shelfZ);
            } else {
                a.addSale(t, 1f, t.price, x, base, shelfZ - 0.1f);
                a.addSale(t, 1f, t.price, x, base, shelfZ + 0.1f);
            }
        }
        // druga, wolnostojąca półka na środku (dekoracja, żeby sklep nie był pusty)
        a.solidTex(1.0f, 0.5f, -d / 2f + 2.2f, 2.2f, 0.04f, 0.5f, Textures.Kind.WOOD, 0.5f);
        a.solid(1.0f, 0.5f, -d / 2f + 2.2f, 2.2f, 1.0f, 0.04f, 0x5A4228);
    }

    private static void basketStand(Area a, float x, float z) {
        a.solid(x, 0.4f, z, 0.6f, 0.8f, 0.5f, 0xC03030);
        a.addAction(x, 0.9f, z, 1.2f, 1.4f, 1.1f,
                c -> c.shopping.hasBasket ? null : Lang.pick("Weź koszyk", "Take a basket"),
                c -> {
                    c.shopping.hasBasket = true;
                    c.toast(Lang.pick("Masz koszyk. Weź towar do ręki i naciśnij „Do koszyka”.",
                            "You have a basket. Take an item and press \"To basket\"."));
                });
    }

    private static void checkoutDesk(Area a, float ax, float ay, float az, float bx, float by, float bz) {
        final float wxBag = a.wx(bx, bz);
        final float wzBag = a.wz(bx, bz);
        final float yBag = by;
        a.addAction(ax, ay, az, 2.8f, 1.2f, 1.4f,
                c -> {
                    Prop h = c.interaction.getHeld();
                    if (h != null && h.forSale) {
                        return Lang.pick("Połóż na ladzie: ", "Put on the counter: ") + h.label() + " "
                                + Money.fmt(Math.round(h.priceGr * Shopping.discount(c)));
                    }
                    if (!c.shopping.isEmpty()) {
                        return Lang.pick("Zapłać ", "Pay ") + Money.fmt(c.shopping.total());
                    }
                    return Lang.pick("Kasa (koszyk pusty)", "Checkout (basket empty)");
                },
                c -> {
                    Prop h = c.interaction.getHeld();
                    if (h != null && h.forSale) {
                        c.shopping.placeOnCounter(c, h);
                    } else if (!c.shopping.isEmpty()) {
                        c.shopping.checkout(c, wxBag, yBag, wzBag);
                    }
                });
    }

    private static void shop(Area a, ItemType[] stock, float w, float d, String clerk) {
        shelves(a, stock, w, d);
        float cx = w / 2f - 2.0f;
        float cz = d / 2f - 2.2f;
        a.solidTex(cx, 0.5f, cz, 2.4f, 1.0f, 0.7f, Textures.Kind.WOOD, 0.6f);
        a.visual(cx, 1.01f, cz, 2.46f, 0.04f, 0.76f, 0x2A2A2E);
        checkoutDesk(a, cx, 1.1f, cz - 0.8f, cx, 1.04f, cz);
        basketStand(a, -w / 2f + 1.0f, d / 2f - 1.2f);
        if (clerk != null) {
            a.npcSpot(clerk, cx, cz + 0.9f);
        }
    }

    /** Druga lada w Rock-Polu: sprzęt na zamówienie, pakowany do kartonu. */
    private static void gearCounter(Area a, float w, float d) {
        float cx = -w / 2f + 2.0f;
        float cz = d / 2f - 2.4f;
        a.solidTex(cx, 0.5f, cz, 2.4f, 1.0f, 0.7f, Textures.Kind.WOOD, 0.6f);
        a.visual(cx, 1.01f, cz, 2.46f, 0.04f, 0.76f, 0x2A2A2E);
        final float[] counter = {a.wx(cx, cz), 1.04f, a.wz(cx, cz)};
        a.addAction(cx, 1.1f, cz - 0.9f, 2.6f, 1.2f, 1.4f,
                c -> Lang.pick("Lada: gitary, wzmacniacze, kolumny, kostki", "Counter: guitars, amps, cabinets, pedals"),
                c -> c.open(new pl.apex.memories.gear.GearShopPanel(c, counter)));
        // gitary na ścianie i kolumny pod nią
        for (int k = 0; k < 5; k++) {
            a.visual(-w / 2f + 1.2f + k * 1.1f, 1.75f, -d / 2f + 0.12f, 0.36f, 1.05f, 0.08f, 0x8A4A20 + k * 0x151515);
            a.visual(-w / 2f + 1.2f + k * 1.1f, 2.45f, -d / 2f + 0.12f, 0.12f, 0.5f, 0.07f, 0x3A2A1A);
        }
        a.solid(w / 2f - 1.2f, 0.45f, -d / 2f + 1.0f, 0.7f, 0.9f, 0.5f, 0x202024);
        a.solid(w / 2f - 1.2f, 1.25f, -d / 2f + 1.0f, 0.75f, 0.7f, 0.55f, 0x2A2A30);
    }

    private static void autoOrders(Area a, float w, float d) {
        float cz = d / 2f - 2.2f;
        a.solidTex(-1.0f, 0.5f, cz, 2.0f, 1.0f, 0.7f, Textures.Kind.WOOD, 0.6f);
        final float[] bag = {a.wx(-1.0f, cz), 1.04f, a.wz(-1.0f, cz)};
        a.addAction(-1.0f, 1.1f, cz - 0.9f, 2.4f, 1.2f, 1.3f,
                c -> Lang.pick("Zamówienia i odbiór części", "Part orders and pick-up"),
                c -> c.open(new OrdersPanel(c, bag)));
    }

    private static void pawn(Area a, float d) {
        a.solidTex(0f, 0.5f, -d / 2f + 2.0f, 4.0f, 1.0f, 0.8f, Textures.Kind.WOOD, 0.6f);
        a.visual(0f, 1.01f, -d / 2f + 2.0f, 4.06f, 0.04f, 0.86f, 0x2A2A2E);
        a.addAction(0f, 1.1f, -d / 2f + 2.9f, 4.4f, 1.2f, 1.4f,
                c -> Lang.pick("Lombard: sprzedaj swoje rzeczy", "Pawn shop: sell your things"),
                c -> c.open(new PawnPanel(c)));
        for (int i = 0; i < 4; i++) {
            a.visual(-3.0f + i * 0.9f, 1.6f, -d / 2f + 0.1f, 0.35f, 1.0f, 0.06f, 0x6A4A2A + i * 0x0A0A0A);
        }
        a.solid(3.5f, 0.9f, -d / 2f + 0.6f, 1.6f, 1.8f, 0.6f, 0x5A5A60);
    }

    // --- złomowisko ---

    private static void junkyard(Area a, GameContext ctx, float w, float d) {
        a.npcSpot("ryszard", 8f, -3.6f);
        a.solidTex(8f, 1.25f, -6f, 4f, 2.5f, 3f, Textures.Kind.METAL, 1f);
        a.solid(8f, 0.5f, -4.0f, 2.6f, 1.0f, 0.6f, 0x5A4630);
        checkoutDesk(a, 8f, 1.1f, -3.0f, 8f, 1.04f, -4.0f);
        basketStand(a, -w / 2f + 1.5f, d / 2f - 1.5f);

        Random r = new Random(ctx.state.day * 31L + 7L);
        ItemType[] parts = {ItemType.ENGINE_KIT, ItemType.GEARBOX_KIT, ItemType.CLUTCH_KIT, ItemType.SHOCKS,
                ItemType.BRAKE_PADS, ItemType.WIRING_KIT, ItemType.BATTERY, ItemType.COOLANT_KIT,
                ItemType.FUEL_PUMP, ItemType.EXHAUST, ItemType.BODY_PANEL, ItemType.TYRE};
        for (int i = 0; i < parts.length; i++) {
            float px = -7f + (i % 4) * 2.6f;
            float pz = -3f + (i / 4) * 2.2f;
            a.solidTex(px, 0.15f, pz, 1.6f, 0.3f, 1.2f, Textures.Kind.WOOD, 0.5f);
            ItemType t = parts[i];
            float q = 0.15f + r.nextFloat() * 0.4f;
            a.addSale(t, q, Math.round(t.price * (0.10f + 0.25f * q)), px, 0.3f, pz);
        }
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            float hx = -8f + i * 6f;
            float hz = 6f;
            a.solid(hx, 0.6f, hz, 2.6f, 1.2f, 2.0f, 0x7A5A4A);
            a.visual(hx, 1.3f, hz, 1.4f, 0.5f, 1.2f, 0x4A5A6A);
            a.addAction(hx, 0.8f, hz, 4.2f, 1.6f, 3.6f,
                    c -> Lang.pick("Przeszukaj stertę złomu (30 min)", "Search the scrap heap (30 min)"),
                    c -> scavenge(c, idx));
        }
        a.solid(7f, 0.7f, 5f, 4.2f, 1.4f, 1.7f, 0x5A6A7A);
        a.solid(-9f, 0.7f, -6f, 4.2f, 1.4f, 1.7f, 0x7A5A3A);
    }

    private static void scavenge(GameContext c, int pile) {
        String flag = "scrap:" + c.state.day + ":" + pile;
        if (c.state.flag(flag)) {
            c.toast(Lang.pick("Tę stertę już dziś przeszukałeś.", "You already searched this heap today."));
            return;
        }
        c.state.setFlag(flag);
        c.advance(30);
        c.state.energy = Math.max(0f, c.state.energy - 5f);
        float roll = c.rng.nextFloat();
        if (roll < 0.35f) {
            c.toast(Lang.pick("Nic przydatnego, tylko rdza.", "Nothing useful, just rust."));
        } else if (roll < 0.7f) {
            c.state.inventory.add(ItemType.WIRE_CLAMPS, 1, 1f);
            c.toast(Lang.pick("Znalazłeś drut i opaski.", "You found wire and clamps."));
        } else {
            ItemType[] parts = {ItemType.BRAKE_PADS, ItemType.COOLANT_KIT, ItemType.WIRING_KIT, ItemType.BODY_PANEL,
                    ItemType.EXHAUST, ItemType.BATTERY, ItemType.SHOCKS, ItemType.TYRE};
            ItemType t = parts[c.rng.nextInt(parts.length)];
            float q = 0.1f + c.rng.nextFloat() * 0.25f;
            if (c.state.inventory.add(t, 1, q)) {
                c.toast(Lang.pick("Wygrzebałeś: ", "You dug out: ") + new ItemStack(t, 1, q).label());
            } else {
                c.toast(Lang.pick("Znalazłeś część, ale nie uniesiesz jej w plecaku.", "You found a part but cannot carry it."));
            }
        }
    }

    // --- warsztaty ---

    private static void garage(Area a) {
        a.npcSpot("zdzislaw", 2.5f, -2.5f);
        a.workshop("zdzislaw", ItemType.WRENCH_SET, ItemType.CAR_JACK, ItemType.MULTIMETER, ItemType.SCREWDRIVERS, ItemType.ALLEN_KEYS);
        a.solid(-3f, 0.1f, -1f, 2.2f, 0.2f, 4.0f, 0x3A3A44);
        a.solid(-3f, 0.5f, -3.2f, 2.2f, 1.0f, 0.5f, 0x3A3A44);
        a.solid(-5.2f, 0.55f, -3.5f, 1.0f, 1.1f, 0.6f, 0xB03030);
        a.solid(4.8f, 0.5f, 0f, 0.8f, 1.0f, 3.0f, 0x5A5A5A);
        a.visual(0f, 3.2f, 0f, 1.6f, 0.05f, 0.3f, 0xF0F0E0);
    }

    private static void workshop(Area a) {
        a.npcSpot("heniek", -3f, -2.8f);
        a.npcSpot("wladek", 3f, -2.8f);
        a.workshop("heniek", ItemType.WRENCH_SET, ItemType.CAR_JACK, ItemType.SANDPAPER, ItemType.WOOD_GLUE,
                ItemType.SCREWDRIVERS, ItemType.ALLEN_KEYS);
        a.solid(-3f, 0.45f, -3.6f, 3.0f, 0.9f, 1.0f, 0x6A6A74);
        a.visual(-3f, 0.95f, -3.6f, 1.2f, 0.06f, 0.8f, 0xC0602A);
        a.solidTex(3f, 0.45f, -3.6f, 3.0f, 0.9f, 1.0f, Textures.Kind.WOOD, 0.6f);
        a.visual(3f, 0.93f, -3.6f, 2.4f, 0.04f, 0.8f, 0xD0B080);
        a.solid(-6f, 0.7f, 0f, 0.8f, 1.4f, 2.0f, 0x808080);
        a.solid(6f, 0.7f, 0f, 0.8f, 1.4f, 2.0f, 0x6A5030);
    }

    private static void luthier(Area a, float d) {
        a.npcSpot("stefan", 1.6f, -1.6f);
        a.workshop("stefan", ItemType.SOLDER_IRON, ItemType.SOLDER, ItemType.FRET_FILE, ItemType.SANDPAPER, ItemType.POLISH,
                ItemType.WOOD_GLUE, ItemType.SCREWDRIVERS, ItemType.ALLEN_KEYS, ItemType.CONTACT_CLEANER,
                ItemType.TUNER_DEVICE, ItemType.SPRAY_PAINT);
        a.solidTex(-1.5f, 0.45f, -1.8f, 3.0f, 0.9f, 1.0f, Textures.Kind.WOOD, 0.6f);
        a.visual(-1.5f, 0.94f, -1.8f, 2.4f, 0.04f, 0.7f, 0x3A5A2A);
        a.addAction(-1.5f, 1.0f, -1.2f, 3.4f, 1.0f, 1.8f,
                c -> Lang.pick("Pracuj przy gitarze w warsztacie", "Work on the guitar at the bench"),
                c -> {
                    if (c.hasTool(ItemType.SOLDER_IRON)) {
                        c.open(new GuitarWorkbenchPanel(c));
                    } else {
                        c.toast(Lang.pick("Stefan musi najpierw pozwolić ci korzystać z warsztatu.",
                                "Stefan must first let you use his workshop."));
                    }
                });
        for (int i = 0; i < 4; i++) {
            a.visual(-2.2f + i * 1.0f, 1.7f, -d / 2f + 0.06f, 0.35f, 1.0f, 0.06f, 0x8A4A20 + i * 0x101010);
        }
    }

    // --- muzyka i praca ---

    private static void club(Area a) {
        a.npcSpot("janusz", 5.5f, -1.0f);
        a.solidTex(0f, 0.25f, -3.5f, 8f, 0.5f, 3f, Textures.Kind.WOOD, 0.6f);
        a.solid(-4.2f, 0.9f, -3.9f, 1.0f, 1.8f, 0.8f, 0x181818);
        a.solid(4.2f, 0.9f, -3.9f, 1.0f, 1.8f, 0.8f, 0x181818);
        a.solidTex(5.5f, 0.55f, 2.0f, 0.7f, 1.1f, 4.0f, Textures.Kind.WOOD, 0.6f);
        a.visual(0f, 2.8f, -3.5f, 6f, 0.2f, 0.2f, 0x9A2A4A);
        a.addAction(0f, 1.0f, -1.6f, 6f, 2f, 1.6f,
                c -> {
                    Booking b = c.state.band.bookingOn(c.state.day);
                    int h = c.state.hour();
                    if (b == null) {
                        return Lang.pick("Scena (nie masz dziś koncertu)", "Stage (no gig booked today)");
                    }
                    return h >= 19 && h < 23 ? Lang.pick("Wejdź na scenę i zagraj koncert", "Step on stage and play the gig")
                            : Lang.pick("Koncert dziś o 19:00–23:00", "Gig tonight, 19:00–23:00");
                },
                c -> {
                    Booking b = c.state.band.bookingOn(c.state.day);
                    int h = c.state.hour();
                    if (b != null && h >= 19 && h < 23) {
                        c.open(new ConcertPanel(c, b));
                    } else {
                        c.toast(Lang.pick("Nie masz teraz zaplanowanego koncertu.", "You have no gig scheduled right now."));
                    }
                });
    }

    private static void bar(Area a) {
        a.npcSpot("ola", 0f, -3.5f);
        a.npcSpot("zdzislaw", -2.5f, 1.4f);
        a.npcSpot("heniek", 2.5f, 1.4f);
        a.npcSpot("kuba", 2.5f, -0.4f);
        a.solidTex(0f, 0.55f, -2.8f, 5f, 1.1f, 0.7f, Textures.Kind.WOOD, 0.6f);
        a.solidTex(-2.5f, 0.4f, 0.5f, 1.2f, 0.8f, 1.2f, Textures.Kind.WOOD, 0.6f);
        a.solidTex(2.5f, 0.4f, 0.5f, 1.2f, 0.8f, 1.2f, Textures.Kind.WOOD, 0.6f);
        a.addAction(-1.2f, 1.2f, -2.1f, 1.8f, 1.2f, 1.2f,
                c -> Lang.pick("Kup piwo ", "Buy a beer ") + Money.fmt(240),
                c -> {
                    if (c.pay(240)) {
                        c.advance(15);
                        c.state.mood = Math.min(100f, c.state.mood + 4f);
                        c.state.energy = Math.max(0f, c.state.energy - 2f);
                        c.toast(Lang.pick("Zimne piwo. Nastrój lepszy.", "A cold beer. Mood improved."));
                    }
                });
        a.addAction(1.2f, 1.2f, -2.1f, 1.8f, 1.2f, 1.2f,
                c -> Lang.pick("Kup zapiekankę ", "Buy a toasted baguette ") + Money.fmt(400),
                c -> {
                    if (c.pay(400)) {
                        c.advance(10);
                        c.state.hunger = Math.min(100f, c.state.hunger + 35f);
                        c.toast(Lang.pick("Zapiekanka zjedzona.", "Baguette eaten."));
                    }
                });
    }

    private static void rehearsal(Area a) {
        a.npcSpot("maciek", -2.6f, 0.6f);
        a.solid(-2.0f, 0.5f, -1.8f, 1.6f, 1.0f, 1.2f, 0x8A2A2A);
        a.visual(-2.0f, 1.1f, -1.8f, 1.2f, 0.1f, 0.9f, 0xD0C060);
        a.solid(2.8f, 0.4f, -2.0f, 0.7f, 0.8f, 0.5f, 0x202020);
        a.solid(2.8f, 0.4f, 0.0f, 0.7f, 0.8f, 0.5f, 0x202020);
        a.addAction(0f, 1.0f, -0.4f, 3.4f, 1.8f, 2.4f,
                c -> Lang.pick("Zorganizuj próbę zespołu (10 zł/h)", "Run a band rehearsal (10 zł/h)"),
                c -> c.open(new RehearsalPanel(c)));
    }

    private static void warehouse(Area a) {
        a.npcSpot("kuba", -3.0f, -1.0f);
        for (int i = 0; i < 3; i++) {
            a.solidTex(-5f + i * 5f, 1.1f, -4.8f, 3.6f, 2.2f, 1.0f, Textures.Kind.WOOD, 0.8f);
        }
        a.solidTex(-2f, 0.4f, 1f, 1.2f, 0.8f, 1.2f, Textures.Kind.WOOD, 0.6f);
        a.solidTex(3f, 0.4f, 2f, 1.2f, 0.8f, 1.2f, Textures.Kind.WOOD, 0.6f);
        a.solid(6.5f, 0.6f, -1.5f, 2.0f, 1.2f, 3.0f, 0x606878);
        a.addAction(5.0f, 1.0f, 3.0f, 2.8f, 2f, 1.8f,
                c -> Lang.pick("Zgłoś się do pracy w magazynie", "Report for work at the warehouse"),
                c -> c.open(new JobPanel(c)));
    }
}
