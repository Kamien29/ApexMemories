package pl.apex.memories.npc;

import java.util.ArrayList;

import pl.apex.memories.band.Genre;
import pl.apex.memories.npc.NpcDef.Role;
import pl.apex.memories.world.AreaId;

/** Lista wszystkich postaci świata (wymyślonych; podobieństwo do osób rzeczywistych jest przypadkowe). */
public final class NpcRegistry {
    public static final ArrayList<NpcDef> ALL = new ArrayList<NpcDef>();

    static {
        ALL.add(new NpcDef("mama", "Mama (Krystyna)", Role.MOTHER, "mama", "mum", 0xC07090)
                .traits(0.3f, 1f, 0.2f, 0.8f).taste(Genre.ROCK)
                .shift(0, 24, AreaId.HOME, NpcDef.ALL_DAYS));
        ALL.add(new NpcDef("tata", "Tata (Andrzej)", Role.FATHER, "tata, pracuje na zmiany", "dad, works shifts", 0x5A6A8A)
                .traits(0.5f, 0.9f, 0.4f, 0.5f).taste(Genre.HARD, Genre.ROCK)
                .shift(15, 24, AreaId.HOME, NpcDef.ALL_DAYS).shift(0, 7, AreaId.HOME, NpcDef.ALL_DAYS));
        ALL.add(new NpcDef("zdzislaw", "Zdzisław Kowalczyk", Role.MECHANIC, "mechanik", "mechanic", 0x3355AA)
                .traits(0.5f, 0.9f, 0.4f, 0.5f).skill(0f).taste(Genre.HARD, Genre.ROCK)
                .shift(8, 17, AreaId.GARAGE, NpcDef.MON_SAT).shift(18, 22, AreaId.BAR, NpcDef.ALL_DAYS));
        ALL.add(new NpcDef("heniek", "Henryk „Heniek” Wiśniewski", Role.WELDER, "spawacz", "welder", 0x8A5A2A)
                .traits(0.6f, 0.8f, 0.5f, 0.6f).taste(Genre.METAL, Genre.HARD)
                .shift(7, 16, AreaId.WORKSHOP, NpcDef.MON_SAT).shift(17, 21, AreaId.BAR, 1 | 4 | 16));
        ALL.add(new NpcDef("wladek", "Władysław Nowak", Role.CARPENTER, "stolarz", "carpenter", 0x6A8A3A)
                .traits(0.2f, 0.9f, 0.2f, 0.4f).taste(Genre.ROCK)
                .shift(7, 16, AreaId.WORKSHOP, NpcDef.MON_SAT));
        ALL.add(new NpcDef("stefan", "Stefan Maj", Role.LUTHIER, "lutnik", "luthier", 0x883355)
                .traits(0.2f, 0.95f, 0.3f, 0.5f).taste(Genre.ALT, Genre.GRUNGE, Genre.EXPERIMENTAL)
                .shift(10, 17, AreaId.LUTHIER, 2 | 4 | 8 | 16 | 32));
        ALL.add(new NpcDef("halina", "Halina Zielińska", Role.SHOPKEEPER, "sprzedawczyni", "shop assistant", 0xCC6688)
                .traits(0.2f, 0.95f, 0.2f, 0.9f).taste(Genre.ROCK)
                .shift(6, 22, AreaId.SHOP_FOOD, NpcDef.ALL_DAYS));
        ALL.add(new NpcDef("janusz", "Janusz Rosa", Role.CLUB_OWNER, "właściciel klubu", "club owner", 0x222233)
                .traits(0.5f, 0.7f, 0.7f, 0.8f).taste(Genre.ROCK, Genre.PUNK, Genre.HARD)
                .shift(17, 24, AreaId.CLUB, NpcDef.ALL_DAYS));
        ALL.add(new NpcDef("ryszard", "Ryszard Gąsior", Role.JUNK, "właściciel złomowiska", "scrapyard owner", 0x7A6A4A)
                .traits(0.4f, 0.7f, 0.3f, 0.5f).taste(Genre.HARD)
                .shift(8, 16, AreaId.JUNKYARD, NpcDef.MON_SAT));
        ALL.add(new NpcDef("kuba", "Kuba Borys", Role.BASS, "magazynier, basista", "warehouse worker, bassist", 0x228844)
                .traits(0.3f, 0.6f, 0.3f, 0.7f).skill(35f).taste(Genre.PUNK, Genre.GRUNGE, Genre.ROCK)
                .shift(7, 15, AreaId.WAREHOUSE, NpcDef.MON_FRI).shift(19, 23, AreaId.BAR, NpcDef.ALL_DAYS));
        ALL.add(new NpcDef("maciek", "Maciek „Młot” Lis", Role.DRUMS, "sprzedawca, perkusista", "shop assistant, drummer", 0xAA3322)
                .traits(0.7f, 0.5f, 0.6f, 0.6f).skill(45f).taste(Genre.METAL, Genre.HARD, Genre.PUNK)
                .shift(10, 18, AreaId.SHOP_MUSIC, NpcDef.MON_SAT).shift(18, 22, AreaId.REHEARSAL, 1 | 4 | 16));
        ALL.add(new NpcDef("ola", "Ola Krawczyk", Role.VOCALS, "kelnerka, wokalistka", "waitress, vocalist", 0x9944BB)
                .traits(0.5f, 0.7f, 0.7f, 0.8f).skill(40f).taste(Genre.ALT, Genre.GRUNGE, Genre.ROCK)
                .shift(8, 14, AreaId.SHOP_ELEC, NpcDef.MON_FRI).shift(17, 23, AreaId.BAR, NpcDef.ALL_DAYS));
        ALL.add(new NpcDef("jadwiga", "Jadwiga Kaczmarek", Role.NEIGHBOR, "sąsiadka z piętra", "upstairs neighbour", 0x8A6488)
                .traits(0.25f, 0.9f, 0.25f, 0.85f).taste(Genre.ROCK)
                .shift(0, 24, AreaId.HOME, NpcDef.ALL_DAYS));
        ALL.add(new NpcDef("marian", "Marian Kaczmarek", Role.NEIGHBOR, "sąsiad z piętra", "upstairs neighbour", 0x657A58)
                .traits(0.45f, 0.85f, 0.35f, 0.6f).taste(Genre.HARD, Genre.ROCK)
                .shift(0, 24, AreaId.HOME, NpcDef.ALL_DAYS));
        ALL.add(new NpcDef("teresa", "Teresa Wójcik", Role.NEIGHBOR, "sąsiadka z wyższego piętra", "upstairs neighbour", 0x9A6B83)
                .traits(0.3f, 0.92f, 0.2f, 0.9f).taste(Genre.ROCK, Genre.ALT)
                .shift(0, 24, AreaId.HOME, NpcDef.ALL_DAYS));
        ALL.add(new NpcDef("wacek", "Wacław „Wacek” Wójcik", Role.NEIGHBOR, "sąsiad z wyższego piętra", "upstairs neighbour", 0x6B785F)
                .traits(0.55f, 0.78f, 0.42f, 0.55f).taste(Genre.HARD, Genre.GRUNGE)
                .shift(0, 24, AreaId.HOME, NpcDef.ALL_DAYS));
    }

    private NpcRegistry() {
    }

    public static NpcDef get(String id) {
        for (NpcDef d : ALL) {
            if (d.id.equals(id)) {
                return d;
            }
        }
        return null;
    }

    public static int indexOf(String id) {
        for (int i = 0; i < ALL.size(); i++) {
            if (ALL.get(i).id.equals(id)) {
                return i;
            }
        }
        return -1;
    }

    public static void fill(ArrayList<NpcState> states) {
        states.clear();
        for (NpcDef d : ALL) {
            NpcState s = new NpcState(d.id, d.startSkill, ALL.size());
            s.relation = d.role == Role.SHOPKEEPER ? 5f : (d.role == Role.MOTHER || d.role == Role.FATHER) ? 40f : 0f;
            states.add(s);
        }
    }
}
