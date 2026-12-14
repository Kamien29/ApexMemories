package pl.apex.memories.guitar;

import pl.apex.memories.localization.Lang;

/**
 * Stan gitary elektrycznej: każda część ma własny stan, a regulacje (gryf, mostek, przetworniki,
 * intonacja) są osobnymi wartościami. Wszystko wpływa na dźwięk (patrz GuitarSound).
 */
public class GuitarState {
    public static final String[] NAMES = {"E", "A", "D", "G", "B", "e"};
    public static final float[] BASE_HZ = {82.41f, 110.00f, 146.83f, 196.00f, 246.94f, 329.63f};

    public static final int TUNERS = 0, FRETS = 1, NECK = 2, BRIDGE = 3, PICKUPS = 4,
            POTS = 5, JACK = 6, WIRING = 7, BODY = 8, FINISH = 9;
    private static final String[] PART_PL = {"Klucze", "Progi", "Gryf", "Mostek", "Przetworniki",
            "Potencjometry", "Gniazdo jack", "Okablowanie", "Korpus", "Lakier"};
    private static final String[] PART_EN = {"Tuners", "Frets", "Neck", "Bridge", "Pickups",
            "Pots", "Jack socket", "Wiring", "Body", "Finish"};

    // struny (E A D G B e): na start brakuje tylko B (indeks 4), reszta stara i rozstrojona.
    // TU zmienia się stan startowy gitary: installed = które są założone, wear = zużycie 0–1,
    // cents = rozstrojenie w centach, stretch = czy struna już „siadła", windQuality = jakość nawinięcia.
    /** Który model z katalogu (gear/Gear). */
    public String modelId = "g_stara";
    public boolean[] installed = {true, true, true, true, false, true};
    public float[] wear = {0.8f, 0.75f, 0.7f, 0.85f, 0f, 0.9f};
    public float[] cents = {-140f, 70f, 90f, -110f, 0f, -60f};
    public float[] stretch = {1f, 1f, 1f, 1f, 0f, 1f};
    public float[] windQuality = {1f, 1f, 1f, 1f, 1f, 1f};

    /** Stan części 0–1. */
    public float[] part = {0.7f, 0.5f, 0.8f, 0.6f, 0.7f, 0.45f, 0.4f, 0.5f, 0.85f, 0.5f};
    /** Wygięcie gryfu: ujemne = za prosty (brzęczy), dodatnie = za wygięty (wysoka akcja). Dobrze: 0,0–0,3. */
    public float relief = -0.35f;
    /** Wysokość strun nad progami 0–1. Dobrze: 0,35–0,60. */
    public float action = 0.8f;
    /** Wysokość przetworników 0–1. Dobrze: 0,35–0,60. */
    public float pickupHeight = 0.9f;
    /** Błąd intonacji na XII progu w centach, dla każdej struny. Dobrze: poniżej 6. */
    public float[] intonation = {25f, -18f, 30f, -22f, 15f, -28f};
    /** Brud na stykach 0–1. */
    public float dirt = 0.7f;
    /** Jakość lutów: potencjometry, gniazdo, przetworniki (poniżej 0,5 = zimny lut). */
    public float[] solder = {0.5f, 0.4f, 0.8f};
    public float crack = 0.35f;
    public int finishColor = 0x6B1E14;

    public String partName(int i) {
        return Lang.pick(PART_PL[i], PART_EN[i]);
    }

    public int installedCount() {
        int c = 0;
        for (boolean b : installed) {
            if (b) {
                c++;
            }
        }
        return c;
    }

    /** Częstotliwość struny przy danym progu, z uwzględnieniem rozstrojenia i intonacji. */
    public float freq(int string, int fret) {
        float c = cents[string] + (fret > 0 ? intonation[string] * (fret / 12f) : 0f);
        return (float) (BASE_HZ[string] * Math.pow(2.0, fret / 12.0 + c / 1200.0));
    }

    public float referenceFreq(int string) {
        return BASE_HZ[string];
    }

    /** Raz na dobę: nowe struny „siadają", klucze puszczają, struny się zużywają. */
    public void dailyDrift(java.util.Random r) {
        for (int i = 0; i < 6; i++) {
            if (!installed[i]) {
                continue;
            }
            cents[i] -= (1f - stretch[i]) * 14f;
            cents[i] -= (1f - windQuality[i]) * 10f;
            cents[i] += (float) r.nextGaussian() * (1.2f - part[TUNERS]) * 5f;
            stretch[i] = Math.min(1f, stretch[i] + 0.2f);
            wear[i] = Math.min(1f, wear[i] + 0.004f);
        }
    }
}
