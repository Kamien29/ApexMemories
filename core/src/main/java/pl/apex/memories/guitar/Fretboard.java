package pl.apex.memories.guitar;

import java.util.ArrayList;

import pl.apex.memories.localization.Lang;

/** Wiedza o gryfie: nuty na progach, biblioteka chwytów i rozpoznawanie akordu z tego, co trzymasz. */
public final class Fretboard {
    public static final int FRETS = 15;
    /** Numery MIDI pustych strun: E2 A2 D3 G3 B3 E4. */
    public static final int[] OPEN_MIDI = {40, 45, 50, 55, 59, 64};
    private static final String[] NOTE_PL = {"C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "H"};
    private static final String[] NOTE_EN = {"C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"};

    /** Chwyt: progi na strunach E A D G B e; −1 = struna nie brzmi. */
    public static final class Shape {
        public final String name;
        public final int[] frets;
        /** Od którego progu liczony jest chwyt (0 = pozycja otwarta). */
        public final int base;

        Shape(String name, int[] frets) {
            this.name = name;
            this.frets = frets;
            int min = 99;
            for (int f : frets) {
                if (f > 0 && f < min) {
                    min = f;
                }
            }
            this.base = min == 99 ? 0 : min;
        }
    }

    public static final ArrayList<Shape> SHAPES = new ArrayList<Shape>();

    static {
        add("E", 0, 2, 2, 1, 0, 0);
        add("Em", 0, 2, 2, 0, 0, 0);
        add("E5", 0, 2, 2, -1, -1, -1);
        add("E7", 0, 2, 0, 1, 0, 0);
        add("A", -1, 0, 2, 2, 2, 0);
        add("Am", -1, 0, 2, 2, 1, 0);
        add("A5", -1, 0, 2, 2, -1, -1);
        add("A7", -1, 0, 2, 0, 2, 0);
        add("D", -1, -1, 0, 2, 3, 2);
        add("Dm", -1, -1, 0, 2, 3, 1);
        add("D5", -1, -1, 0, 2, 3, -1);
        add("G", 3, 2, 0, 0, 0, 3);
        add("G5", 3, 5, 5, -1, -1, -1);
        add("C", -1, 3, 2, 0, 1, 0);
        add("C5", -1, 3, 5, 5, -1, -1);
        add("F", -1, -1, 3, 2, 1, 1);
        add("F5", 1, 3, 3, -1, -1, -1);
        add("B5", -1, 2, 4, 4, -1, -1);
        add("Fis-moll", 2, 4, 4, 2, 2, 2);
        add("Cis-moll", -1, 4, 6, 6, 5, 4);
    }

    private Fretboard() {
    }

    private static void add(String name, int... frets) {
        SHAPES.add(new Shape(name, frets));
    }

    public static Shape shape(String name) {
        for (Shape s : SHAPES) {
            if (s.name.equals(name)) {
                return s;
            }
        }
        return null;
    }

    public static int midi(int string, int fret) {
        return OPEN_MIDI[string] + fret;
    }

    public static String noteName(int string, int fret) {
        int m = midi(string, fret);
        String[] names = Lang.isPolish() ? NOTE_PL : NOTE_EN;
        return names[m % 12] + (m / 12 - 1);
    }

    public static String shortNote(int string, int fret) {
        int m = midi(string, fret);
        return (Lang.isPolish() ? NOTE_PL : NOTE_EN)[m % 12];
    }

    /** Czy to, co trzymasz, to ten chwyt (porównanie progów na brzmiących strunach). */
    public static boolean matches(Shape s, int[] pressed) {
        for (int i = 0; i < 6; i++) {
            int want = s.frets[i];
            int have = pressed[i];
            if (want < 0) {
                continue;
            }
            if (want != have) {
                return false;
            }
        }
        return true;
    }

    // --- rozpoznawanie akordu z samych dźwięków (działa też dla barré) ---

    private static final int[][] TEMPLATES = {
            {0, 7},
            {0, 4, 7},
            {0, 3, 7},
            {0, 5, 7},
            {0, 2, 7},
            {0, 4, 7, 10},
            {0, 3, 7, 10},
            {0, 4, 7, 11},
            {0, 4, 7, 9},
            {0, 3, 7, 9},
            {0, 3, 6},
            {0, 4, 8},
            {0, 2, 4, 7},
            {0, 2, 4, 7, 10},
    };
    private static final String[] SUFFIX = {
            "5", "", "m", "sus4", "sus2", "7", "m7", "maj7", "6", "m6", "dim", "aug", "add9", "9",
    };

    /**
     * Nazwa akordu policzona z dźwięków, które faktycznie brzmią — a nie z porównania z listą chwytów.
     * Dzięki temu rozpoznaje się każdy barré w dowolnym miejscu gryfu (kształt E na III progu to G),
     * akordy z przewrotem (nazwa z basem po ukośniku) i wszystko, co sam ułożysz.
     */
    public static String detect(int[] pressed, boolean[] sounding) {
        boolean[] pc = new boolean[12];
        int distinct = 0;
        int bass = 999;
        int voices = 0;
        int minFret = 99;
        int barreCount = 0;
        for (int s = 0; s < 6; s++) {
            if (sounding != null && !sounding[s]) {
                continue;
            }
            int f = pressed[s] < 0 ? 0 : pressed[s];
            int m = midi(s, f);
            if (!pc[m % 12]) {
                pc[m % 12] = true;
                distinct++;
            }
            if (m < bass) {
                bass = m;
            }
            voices++;
            if (f > 0 && f < minFret) {
                minFret = f;
            }
        }
        if (voices < 2 || distinct < 2) {
            return "";
        }
        for (int s = 0; s < 6; s++) {
            if ((sounding == null || sounding[s]) && pressed[s] == minFret) {
                barreCount++;
            }
        }
        int bestRoot = -1;
        int bestTpl = -1;
        int bestScore = Integer.MIN_VALUE;
        for (int root = 0; root < 12; root++) {
            if (!pc[root]) {
                continue;
            }
            for (int t = 0; t < TEMPLATES.length; t++) {
                int[] tpl = TEMPLATES[t];
                int matched = 0;
                for (int iv : tpl) {
                    if (pc[(root + iv) % 12]) {
                        matched++;
                    }
                }
                if (matched < tpl.length) {
                    continue;
                }
                int extra = distinct - matched;
                int score = matched * 4 - extra * 5 - tpl.length;
                if (bass % 12 == root) {
                    score += 3;
                }
                if (score > bestScore) {
                    bestScore = score;
                    bestRoot = root;
                    bestTpl = t;
                }
            }
        }
        if (bestRoot < 0) {
            return "";
        }
        String[] names = Lang.isPolish() ? NOTE_PL : NOTE_EN;
        String name = names[bestRoot] + SUFFIX[bestTpl];
        if (bass % 12 != bestRoot) {
            name += "/" + names[bass % 12];
        }
        if (barreCount >= 3 && minFret > 0 && minFret < 99) {
            name += " " + Lang.pick("barré ", "barre ") + roman(minFret);
        }
        return name;
    }

    public static String detect(int[] pressed) {
        return detect(pressed, null);
    }

    private static String roman(int n) {
        String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII",
                "XIII", "XIV", "XV"};
        return n >= 0 && n < r.length ? r[n] : String.valueOf(n);
    }

    /** Rozpiętość palców w chwycie (do oceny trudności). */
    public static int stretch(int[] frets) {
        int min = 99;
        int max = 0;
        for (int f : frets) {
            if (f > 0) {
                min = Math.min(min, f);
                max = Math.max(max, f);
            }
        }
        return max == 0 ? 0 : max - min;
    }
}
