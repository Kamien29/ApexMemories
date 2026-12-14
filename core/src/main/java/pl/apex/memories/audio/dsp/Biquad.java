package pl.apex.memories.audio.dsp;

/**
 * Filtr biquad (wzory RBJ). Z takich klocków składa się barwa: korekcja wzmacniacza,
 * charakterystyka kolumny, podbicie środka w przesterze, obcięcie dołu przed dystorsją.
 */
public final class Biquad {
    private float b0 = 1f;
    private float b1;
    private float b2;
    private float a1;
    private float a2;
    private float z1;
    private float z2;

    public void reset() {
        z1 = 0f;
        z2 = 0f;
    }

    private void set(double b0, double b1, double b2, double a0, double a1, double a2) {
        this.b0 = (float) (b0 / a0);
        this.b1 = (float) (b1 / a0);
        this.b2 = (float) (b2 / a0);
        this.a1 = (float) (a1 / a0);
        this.a2 = (float) (a2 / a0);
    }

    public void lowpass(float rate, float freq, float q) {
        double w = 2.0 * Math.PI * clampFreq(freq, rate) / rate;
        double cs = Math.cos(w);
        double al = Math.sin(w) / (2.0 * Math.max(0.05, q));
        set((1 - cs) / 2, 1 - cs, (1 - cs) / 2, 1 + al, -2 * cs, 1 - al);
    }

    public void highpass(float rate, float freq, float q) {
        double w = 2.0 * Math.PI * clampFreq(freq, rate) / rate;
        double cs = Math.cos(w);
        double al = Math.sin(w) / (2.0 * Math.max(0.05, q));
        set((1 + cs) / 2, -(1 + cs), (1 + cs) / 2, 1 + al, -2 * cs, 1 - al);
    }

    public void peak(float rate, float freq, float q, float gainDb) {
        double a = Math.pow(10.0, gainDb / 40.0);
        double w = 2.0 * Math.PI * clampFreq(freq, rate) / rate;
        double cs = Math.cos(w);
        double al = Math.sin(w) / (2.0 * Math.max(0.05, q));
        set(1 + al * a, -2 * cs, 1 - al * a, 1 + al / a, -2 * cs, 1 - al / a);
    }

    public void lowShelf(float rate, float freq, float gainDb) {
        double a = Math.pow(10.0, gainDb / 40.0);
        double w = 2.0 * Math.PI * clampFreq(freq, rate) / rate;
        double cs = Math.cos(w);
        double sn = Math.sin(w);
        double beta = Math.sqrt(a) / 0.9;
        set(a * ((a + 1) - (a - 1) * cs + beta * sn),
                2 * a * ((a - 1) - (a + 1) * cs),
                a * ((a + 1) - (a - 1) * cs - beta * sn),
                (a + 1) + (a - 1) * cs + beta * sn,
                -2 * ((a - 1) + (a + 1) * cs),
                (a + 1) + (a - 1) * cs - beta * sn);
    }

    public void highShelf(float rate, float freq, float gainDb) {
        double a = Math.pow(10.0, gainDb / 40.0);
        double w = 2.0 * Math.PI * clampFreq(freq, rate) / rate;
        double cs = Math.cos(w);
        double sn = Math.sin(w);
        double beta = Math.sqrt(a) / 0.9;
        set(a * ((a + 1) + (a - 1) * cs + beta * sn),
                -2 * a * ((a - 1) + (a + 1) * cs),
                a * ((a + 1) + (a - 1) * cs - beta * sn),
                (a + 1) - (a - 1) * cs + beta * sn,
                2 * ((a - 1) - (a + 1) * cs),
                (a + 1) - (a - 1) * cs - beta * sn);
    }

    private static float clampFreq(float f, float rate) {
        float max = rate * 0.47f;
        return Math.max(20f, Math.min(max, f));
    }

    /** Forma bezpośrednia II transponowana — stabilna i tania. */
    public float process(float x) {
        float y = b0 * x + z1;
        z1 = b1 * x - a1 * y + z2;
        z2 = b2 * x - a2 * y;
        return y;
    }
}
