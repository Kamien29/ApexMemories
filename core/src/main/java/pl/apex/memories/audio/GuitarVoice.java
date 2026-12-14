package pl.apex.memories.audio;

import java.util.Random;

/**
 * Jedna struna: rozszerzony model struny szarpanej (Karplus-Strong) z ułamkowym opóźnieniem,
 * filtrem w pętli (jasność i wytłumienie), miejscem uderzenia kostki i odczytem w miejscu,
 * w którym siedzi przetwornik. Stąd bierze się różnica między kostką przy mostku a nad gryfem,
 * między przetwornikiem mostkowym a szyjkowym i między nową struną a zardzewiałą.
 */
public final class GuitarVoice {
    private static final int LEN = 4096;
    private static final int MASK = LEN - 1;

    private final float[] line = new float[LEN];
    private final Random rnd;
    private final float rate;

    private int w;
    private float delay = 200f;
    private float target = 200f;
    private float glideLeft;
    private float glideStep;
    private float prev;
    private float loopGain = 0.999f;
    private float bright = 0.38f;
    private float pickupPos = 0.18f;
    private float pickupDelay = 12f;
    private float pickupMix = 0.72f;
    private float energy;
    private float muteAmount;
    private boolean active;
    /** Czas wybrzmiewania w sekundach. */
    private float decay = 2.6f;
    /** Dopłata do pętli w czasie podciągania — im szybszy bend, tym więcej energii gubi interpolacja. */
    private float bendSustain = 0.0075f;
    private float bendGain = 1f;

    public GuitarVoice(float sampleRate, Random rnd) {
        this.rate = sampleRate;
        this.rnd = rnd;
    }

    public boolean isActive() {
        return active;
    }

    /** 0 = matowa stara struna, 1 = nowa, jasna. */
    public void setBrightness(float b) {
        bright = 0.52f - 0.26f * Math.max(0f, Math.min(1f, b));
    }

    /** Ile sustainu dokładać przy szybkim bendzie (0 = nic). */
    public void setBendSustain(float v) {
        bendSustain = Math.max(0f, Math.min(0.03f, v));
    }

    public void setDecay(float seconds) {
        decay = Math.max(0.12f, seconds);
        updateGain();
    }

    /** Pozycja przetwornika: 0,5 = nad gryfem (ciepło), 0,10 = przy mostku (ostro). */
    public void setPickup(float pos, float mix) {
        pickupPos = Math.max(0.02f, Math.min(0.5f, pos));
        pickupMix = Math.max(0f, Math.min(0.95f, mix));
        pickupDelay = Math.max(1f, delay * pickupPos);
    }

    private void updateGain() {
        float period = Math.max(2f, delay);
        loopGain = (float) Math.pow(10.0, -3.0 * period / (decay * rate));
        if (loopGain > 0.99995f) {
            loopGain = 0.99995f;
        }
    }

    private void setPeriod(float period) {
        delay = Math.max(4f, Math.min(LEN - 8f, period - bright));
        pickupDelay = Math.max(1f, delay * pickupPos);
        updateGain();
    }

    /**
     * Szarpnięcie. pickPos: 0,5 = nad gryfem, 0,08 = przy mostku; pickHard: 0 = palec, 1 = twarda kostka.
     */
    public void pluck(float freq, float velocity, float pickPos, float pickHard) {
        float period = rate / Math.max(20f, freq);
        setPeriod(period);
        target = delay;
        glideLeft = 0f;
        int n = (int) delay;
        int combo = Math.max(1, Math.round(period * Math.max(0.03f, Math.min(0.5f, pickPos))));
        float lp = 0.75f - 0.55f * Math.max(0f, Math.min(1f, pickHard));
        float[] burst = new float[n + combo + 2];
        float z = 0f;
        for (int i = 0; i < burst.length; i++) {
            float x = rnd.nextFloat() * 2f - 1f;
            z += (x - z) * (1f - lp);
            burst[i] = z;
        }
        float amp = 0.32f + 0.62f * Math.max(0.05f, Math.min(1f, velocity));
        for (int i = 0; i < n; i++) {
            // grzebień: kostka w jednym miejscu kasuje harmoniczne, które tam mają węzeł
            float v = (burst[i + combo] - burst[i]) * amp;
            line[(w - n + i) & MASK] = v;
        }
        prev = 0f;
        energy = 1f;
        active = true;
        muteAmount = 0f;
    }

    /** Hammer-on / pull-off: zmiana wysokości z lekkim pobudzeniem, bez nowego szarpnięcia. */
    public void hammer(float freq, float strength) {
        float period = rate / Math.max(20f, freq);
        glideTo(period, 10f);
        int n = Math.max(4, (int) (delay * 0.3f));
        float amp = 0.06f + 0.20f * Math.max(0.05f, Math.min(1f, strength));
        for (int i = 0; i < n; i++) {
            line[(w - n + i) & MASK] += (rnd.nextFloat() * 2f - 1f) * amp;
        }
        if (!active) {
            active = true;
            energy = Math.max(energy, 0.4f);
        } else {
            energy = Math.max(energy, 0.6f);
        }
        muteAmount = 0f;
    }

    /** Płynna zmiana wysokości (bend, vibrato, slajd). */
    public void glide(float freq, float ms) {
        glideTo(rate / Math.max(20f, freq), ms);
    }

    private void glideTo(float period, float ms) {
        target = Math.max(4f, Math.min(LEN - 8f, period - bright));
        float samples = Math.max(1f, ms * rate / 1000f);
        glideLeft = samples;
        glideStep = (target - delay) / samples;
    }

    /** Wyciszenie dłonią: 0 = puszczone, 1 = pełne. */
    public void mute(float amount) {
        muteAmount = Math.max(0f, Math.min(1f, amount));
    }

    public void kill() {
        active = false;
        bendGain = 1f;
        energy = 0f;
        java.util.Arrays.fill(line, 0f);
    }

    public float process() {
        if (!active) {
            return 0f;
        }
        if (glideLeft > 0f) {
            delay += glideStep;
            glideLeft -= 1f;
            // strój i czas wybrzmiewania nadążają za wysokością w trakcie bendu, a nie dopiero na końcu
            pickupDelay = Math.max(1f, delay * pickupPos);
            updateGain();
            float step = glideStep < 0f ? -glideStep : glideStep;
            bendGain = 1f + bendSustain * step;
            if (bendGain > 1.0004f) {
                bendGain = 1.0004f;
            }
            if (glideLeft <= 0f) {
                delay = target;
                bendGain = 1f;
                updateGain();
            }
        }
        float x = read(delay);
        // filtr w pętli: jednozerowy, opóźnienie fazowe równe dokładnie „bright" — stąd czysty strój
        float y = (1f - bright) * x + bright * prev;
        prev = x;
        float g = loopGain * (1f - 0.62f * muteAmount) * bendGain;
        y *= g;
        line[w] = y;
        w = (w + 1) & MASK;

        float av = y < 0f ? -y : y;
        energy *= 0.99997f;
        if (av > energy) {
            energy = av;
        }
        if (energy < 0.00025f) {
            active = false;
        }
        // przetwornik czyta strunę w swoim miejscu: drugi odczyt i odjęcie = grzebień
        float tap = read(pickupDelay);
        return y - pickupMix * tap;
    }

    private float read(float d) {
        float pos = w - d;
        while (pos < 0f) {
            pos += LEN;
        }
        int i0 = (int) pos;
        float fr = pos - i0;
        return line[i0 & MASK] * (1f - fr) + line[(i0 + 1) & MASK] * fr;
    }
}
