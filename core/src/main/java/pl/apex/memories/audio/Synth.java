package pl.apex.memories.audio;

import java.util.Random;

/** Prosty syntezator: struna szarpana (Karplus-Strong) i ton wzorcowy. Bez plików dźwiękowych. */
public final class Synth {
    public static final int RATE = 22050;

    private Synth() {
    }

    /** Szarpnięta struna o zadanej częstotliwości (ułamkowe opóźnienie → czysta wysokość dźwięku). */
    public static float[] pluck(float freq, float seconds, float damp, Random r) {
        int n = (int) (RATE * seconds);
        float[] x = new float[n + 4];
        float period = RATE / freq - 0.5f;
        int p0 = (int) Math.ceil(period) + 2;
        for (int i = 0; i < p0 && i < x.length; i++) {
            x[i] = r.nextFloat() * 2f - 1f;
        }
        for (int i = p0; i < n; i++) {
            float pos = i - period;
            int i0 = (int) pos;
            float fr = pos - i0;
            float a = x[i0] * (1f - fr) + x[i0 + 1] * fr;
            float pos2 = pos - 1f;
            int j0 = (int) pos2;
            float fr2 = pos2 - j0;
            float b = x[j0] * (1f - fr2) + x[j0 + 1] * fr2;
            x[i] = damp * 0.5f * (a + b);
        }
        float[] out = new float[n];
        System.arraycopy(x, 0, out, 0, n);
        return out;
    }

    /**
     * Szarpnięta struna policzona tym samym modelem co na żywo (GuitarVoice):
     * z miejscem kostki, przetwornikiem i tłumieniem zależnym od zużycia struny.
     */
    public static float[] pluckVoice(float freq, float seconds, float bright, float decay, Random r) {
        GuitarVoice v = new GuitarVoice(RATE, r);
        v.setBrightness(bright);
        v.setDecay(decay);
        v.setPickup(0.18f, 0.6f);
        v.pluck(freq, 0.9f, 0.17f, 0.7f);
        int n = (int) (RATE * seconds);
        float[] out = new float[n];
        for (int i = 0; i < n; i++) {
            out[i] = v.process();
        }
        return out;
    }

    /** Czysty ton wzorcowy (kamerton). */
    public static float[] tone(float freq, float seconds) {
        int n = (int) (RATE * seconds);
        float[] out = new float[n];
        for (int i = 0; i < n; i++) {
            float env = Math.min(1f, Math.min(i / 400f, (n - i) / 2000f));
            out[i] = 0.5f * env * (float) Math.sin(2.0 * Math.PI * freq * i / RATE);
        }
        return out;
    }

    public static void mixInto(float[] dst, float[] src, int offset, float gain) {
        for (int i = 0; i < src.length && i + offset < dst.length; i++) {
            dst[i + offset] += src[i] * gain;
        }
    }

    /** Zamienia próbki na 16-bit z łagodnym ograniczeniem głośności. */
    public static short[] toPcm(float[] f, float gain) {
        short[] pcm = new short[f.length];
        for (int i = 0; i < f.length; i++) {
            float v = (float) Math.tanh(f[i] * gain);
            pcm[i] = (short) (v * 30000f);
        }
        return pcm;
    }
}
