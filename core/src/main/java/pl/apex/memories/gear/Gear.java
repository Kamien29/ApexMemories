package pl.apex.memories.gear;

import java.util.ArrayList;

import pl.apex.memories.audio.AmpSim;
import pl.apex.memories.audio.Pedals;
import pl.apex.memories.localization.Lang;

/**
 * Katalog sprzętu w sklepie muzycznym: gitary, przedwzmacniacze, wzmacniacze, kolumny i kostki.
 * Nazwy są wymyślone, ale charakterystyki odpowiadają temu, co stało na półkach w 2002 roku,
 * i każda liczba naprawdę wchodzi do modelu dźwięku.
 */
public final class Gear {
    public enum Kind {
        GUITAR, PREAMP, AMP, CAB, PEDAL
    }

    public static final class Def {
        public final String id;
        public final Kind kind;
        private final String pl;
        private final String en;
        private final String descPl;
        private final String descEn;
        public final long price;
        public final float weight;
        /** Ogólna klasa sprzętu 0–1: liczy się na koncertach. */
        public final float quality;
        // gitara
        public float brightness = 0.5f;
        public float humbucker;
        public float sustain = 2.6f;
        public int bodyColor = 0x6B1E14;
        // wzmacniacz
        public int voicing = AmpSim.CRUNCH;
        public float preGain = 1f;
        public boolean combo;
        // kolumna
        public float low = 90f;
        public float high = 5000f;
        public float peakF = 2300f;
        public float peakG = 4f;
        public float dipF = 780f;
        public float dipG = -4f;
        // kostka
        public String pedalId = "";

        Def(String id, Kind kind, String pl, String en, String descPl, String descEn,
            long price, float weight, float quality) {
            this.id = id;
            this.kind = kind;
            this.pl = pl;
            this.en = en;
            this.descPl = descPl;
            this.descEn = descEn;
            this.price = price;
            this.weight = weight;
            this.quality = quality;
        }

        public String name() {
            return Lang.pick(pl, en);
        }

        public String description() {
            return Lang.pick(descPl, descEn);
        }

        Def guitar(float brightness, float humbucker, float sustain, int color) {
            this.brightness = brightness;
            this.humbucker = humbucker;
            this.sustain = sustain;
            this.bodyColor = color;
            return this;
        }

        Def amp(int voicing, float preGain, boolean combo) {
            this.voicing = voicing;
            this.preGain = preGain;
            this.combo = combo;
            return this;
        }

        Def cab(float low, float high, float peakF, float peakG, float dipF, float dipG) {
            this.low = low;
            this.high = high;
            this.peakF = peakF;
            this.peakG = peakG;
            this.dipF = dipF;
            this.dipG = dipG;
            return this;
        }

        Def pedal(String pedalId) {
            this.pedalId = pedalId;
            return this;
        }
    }

    public static final ArrayList<Def> ALL = new ArrayList<Def>();

    private static Def add(Def d) {
        ALL.add(d);
        return d;
    }

    static {
        // --- gitary ---
        add(new Def("g_stara", Kind.GUITAR, "Stara gitara po wujku", "Uncle's old guitar",
                "Sklejka, jeden przetwornik, pamięta lata siedemdziesiąte. Twoja pierwsza.",
                "Plywood, one pickup, remembers the seventies. Your first one.",
                0, 3.4f, 0.22f)).guitar(0.42f, 0f, 2.1f, 0x6B1E14);
        add(new Def("g_opal", Kind.GUITAR, "Opal Classic", "Opal Classic",
                "Tania kopia stratocastera z lipy. Trzy single, jasna, cienka, ale gra.",
                "A cheap lime-bodied strat copy. Three single coils, bright and thin, but it plays.",
                45000, 3.6f, 0.45f)).guitar(0.72f, 0f, 2.4f, 0xC8C0B0);
        add(new Def("g_kometa", Kind.GUITAR, "Kometa S-500", "Kometa S-500",
                "Porządny średniak: lepsze klucze, mostek trzyma strój, single z alnico.",
                "A solid middle shelf: better tuners, a bridge that holds tune, alnico singles.",
                98000, 3.7f, 0.60f)).guitar(0.78f, 0.1f, 2.8f, 0x2A4A8A);
        add(new Def("g_wilk", Kind.GUITAR, "Wilk Superstrat", "Wilk Superstrat",
                "Cienki gryf, humbucker przy mostku, mostek tremolo. Do szybkiego grania.",
                "Thin neck, bridge humbucker, tremolo. Made for fast playing.",
                165000, 3.9f, 0.73f)).guitar(0.68f, 0.7f, 3.2f, 0x1E1E22);
        add(new Def("g_grom", Kind.GUITAR, "Grom Twin", "Grom Twin",
                "Mahoń, dwa humbuckery, ciężka i gruba. Pod przester jak znalazł.",
                "Mahogany, two humbuckers, heavy and thick. Made for distortion.",
                240000, 4.4f, 0.83f)).guitar(0.52f, 1f, 3.8f, 0x5A2A18);
        add(new Def("g_tur", Kind.GUITAR, "Tur Custom", "Tur Custom",
                "Robiona ręcznie, klonowy top, przetworniki nawijane na zamówienie.",
                "Hand-built, maple top, custom-wound pickups.",
                420000, 4.2f, 0.93f)).guitar(0.62f, 0.85f, 4.4f, 0x7A2030);

        // --- przedwzmacniacze ---
        add(new Def("p_tubus", Kind.PREAMP, "Tubus V1 (lampowy)", "Tubus V1 (valve)",
                "Jedna lampa przed wzmacniaczem: więcej ciepła i ścisku, mniej ostrych krawędzi.",
                "One valve in front of the amp: more warmth and compression, fewer sharp edges.",
                130000, 4.8f, 0.7f));
        add(new Def("p_rack9", Kind.PREAMP, "Rack 9 (do szafy)", "Rack 9 (rack unit)",
                "Przedwzmacniacz do szafy rackowej: dużo gainu, wycięty środek, metalowa barwa.",
                "A rack preamp: lots of gain, scooped mids, a metal voicing.",
                220000, 6.2f, 0.8f));

        // --- wzmacniacze ---
        add(new Def("a_lider15", Kind.AMP, "Lider 15 (combo)", "Lider 15 (combo)",
                "Mały combo do ćwiczenia. Czysty brzmi ładnie, przy większym gainie charczy.",
                "A small practice combo. Clean sounds nice, higher gain just rasps.",
                42000, 11.5f, 0.35f)).amp(AmpSim.CLEAN, 0.8f, true);
        add(new Def("a_bies30", Kind.AMP, "Bies 30 (combo)", "Bies 30 (combo)",
                "Trzydzieści watów z brudem w środku zakresu. Na próbę w domu kultury wystarczy.",
                "Thirty watts with dirt in the midrange. Enough for the rehearsal room.",
                115000, 18f, 0.58f)).amp(AmpSim.CRUNCH, 1f, true);
        add(new Def("a_zubr50", Kind.AMP, "Żubr 50 (głowa)", "Żubr 50 (head)",
                "Głowa w brytyjskim stylu: szorstki crunch, który sam się otwiera przy mocniejszym uderzeniu.",
                "A British-voiced head: a rough crunch that opens up when you dig in.",
                260000, 14.5f, 0.78f)).amp(AmpSim.CRUNCH, 1.6f, false);
        add(new Def("a_rys100", Kind.AMP, "Ryś 100 (głowa)", "Ryś 100 (head)",
                "Sto watów i trzy stopnie przedwzmacniacza. Tego nie da się ściszyć.",
                "A hundred watts and three preamp stages. There is no quiet setting.",
                490000, 16f, 0.9f)).amp(AmpSim.HIGH_GAIN, 2.2f, false);

        // --- kolumny ---
        add(new Def("c_112", Kind.CAB, "Kolumna 1×12 (otwarta)", "1x12 cabinet (open back)",
                "Otwarty tył: luźny dół, dużo powietrza, mało mocy.",
                "Open back: loose low end, plenty of air, not much push.",
                70000, 16f, 0.5f)).cab(110f, 5600f, 2500f, 3.5f, 900f, -3f);
        add(new Def("c_212", Kind.CAB, "Kolumna 2×12", "2x12 cabinet",
                "Dwa głośniki, zamknięta skrzynia. Równa i uniwersalna.",
                "Two speakers, closed box. Even and versatile.",
                140000, 24f, 0.68f)).cab(95f, 5200f, 2300f, 4f, 800f, -4f);
        add(new Def("c_412", Kind.CAB, "Kolumna 4×12", "4x12 cabinet",
                "Cztery dwunastki. Dół jak ściana, góra przycięta. Nie wniesiesz jej sam na czwarte piętro.",
                "Four twelves. A wall of low end, the top rolled off. You will not carry it upstairs alone.",
                230000, 36f, 0.85f)).cab(85f, 4600f, 2100f, 5f, 700f, -5f);

        // --- kostki ---
        add(new Def("fx_drive", Kind.PEDAL, "Kostka GOLD DRIVE", "GOLD DRIVE pedal",
                "Miękki przester: obcina dół przed lampami i podbija środek. Pod solówki i brudny czysty.",
                "A soft overdrive: cuts the low end before the valves and pushes the mids.",
                32000, 0.6f, 0.6f)).pedal(Pedals.GOLD_DRIVE);
        add(new Def("fx_metal", Kind.PEDAL, "Kostka METAL BOX", "METAL BOX pedal",
                "Dystorsja z parametrycznym środkiem — ten sam pomysł co w zielonej kostce metalowej z epoki.",
                "A distortion with a parametric mid control — the same idea as the famous green metal box.",
                29000, 0.7f, 0.6f)).pedal(Pedals.METAL_ZONE);
        add(new Def("fx_chorus", Kind.PEDAL, "Kostka CHORUS", "CHORUS pedal",
                "Rozdwaja dźwięk i lekko go rozstraja. Czysty arpeggio od razu brzmi szerzej.",
                "Doubles the note and detunes it slightly. Clean arpeggios instantly sound wider.",
                26000, 0.6f, 0.55f)).pedal(Pedals.CHORUS);
        add(new Def("fx_delay", Kind.PEDAL, "Kostka DELAY", "DELAY pedal",
                "Powtórki, które gasną i ciemnieją jak na taśmie.",
                "Repeats that fade and darken like tape.",
                42000, 0.7f, 0.65f)).pedal(Pedals.DELAY);
        add(new Def("fx_reverb", Kind.PEDAL, "Kostka POGŁOS", "REVERB pedal",
                "Sala dokładana do suchego sygnału.",
                "A room added to the dry signal.",
                38000, 0.7f, 0.6f)).pedal(Pedals.REVERB);
        add(new Def("fx_gate", Kind.PEDAL, "Bramka szumów", "Noise gate",
                "Przy wysokim gainie to ona robi ciszę między nutami.",
                "At high gain this is what makes the silence between notes.",
                23000, 0.5f, 0.5f)).pedal(Pedals.GATE);
    }

    private Gear() {
    }

    public static Def get(String id) {
        if (id == null) {
            return null;
        }
        for (Def d : ALL) {
            if (d.id.equals(id)) {
                return d;
            }
        }
        return null;
    }

    public static String nameOf(String id) {
        Def d = get(id);
        return d == null ? "" : d.name();
    }

    public static ArrayList<Def> of(Kind k) {
        ArrayList<Def> out = new ArrayList<Def>();
        for (Def d : ALL) {
            if (d.kind == k) {
                out.add(d);
            }
        }
        return out;
    }
}
