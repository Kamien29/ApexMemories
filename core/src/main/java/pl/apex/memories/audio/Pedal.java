package pl.apex.memories.audio;

/** Kostka efektów: gałki 0–1, włącznik i jedna próbka na raz. */
public abstract class Pedal {
    public final String id;
    public boolean on;
    public final float[] knobs;

    protected float rate = 44100f;

    protected Pedal(String id, int knobCount, float... defaults) {
        this.id = id;
        this.knobs = new float[knobCount];
        for (int i = 0; i < knobCount; i++) {
            this.knobs[i] = i < defaults.length ? defaults[i] : 0.5f;
        }
    }

    /** Nazwy gałek, w języku gracza. */
    public abstract String[] knobNames();

    /** Nazwa na obudowie. */
    public abstract String label();

    public void prepare(float sampleRate) {
        this.rate = sampleRate;
    }

    public abstract float process(float x);

    public float knob(int i) {
        return i < knobs.length ? knobs[i] : 0.5f;
    }

    public void setKnob(int i, float v) {
        if (i >= 0 && i < knobs.length) {
            knobs[i] = Math.max(0f, Math.min(1f, v));
        }
    }

    protected static float softClip(float x) {
        return (float) Math.tanh(x);
    }

    /** Dioda: obcina asymetrycznie, jak w prawdziwym przesterze. */
    protected static float diode(float x, float bias) {
        float y = (float) Math.tanh(x + bias) - (float) Math.tanh(bias);
        return y;
    }
}
