package pl.apex.memories.audio.dsp;

/** Linia opóźniająca z odczytem ułamkowym — pod chorus, delay i model struny. */
public final class DelayLine {
    private final float[] buf;
    private final int mask;
    private int w;

    /** Rozmiar zaokrągla się w górę do potęgi dwójki. */
    public DelayLine(int minSize) {
        int n = 2;
        while (n < minSize) {
            n <<= 1;
        }
        buf = new float[n];
        mask = n - 1;
    }

    public int size() {
        return buf.length;
    }

    public void clear() {
        java.util.Arrays.fill(buf, 0f);
        w = 0;
    }

    public void write(float v) {
        buf[w] = v;
        w = (w + 1) & mask;
    }

    /** Odczyt sprzed d próbek (ułamkowo, interpolacja liniowa). */
    public float read(float d) {
        float pos = w - d;
        while (pos < 0f) {
            pos += buf.length;
        }
        int i0 = (int) pos;
        float fr = pos - i0;
        int i1 = (i0 + 1) & mask;
        return buf[i0 & mask] * (1f - fr) + buf[i1] * fr;
    }
}
