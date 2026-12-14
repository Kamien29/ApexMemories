package pl.apex.memories.audio.dsp;

/** Oscylator sterujący (sinus/trójkąt) do chorusa, tremolo i vibrato. */
public final class Lfo {
    private final float rate;
    private float phase;
    private float freq = 1f;

    public Lfo(float sampleRate) {
        this.rate = sampleRate;
    }

    public Lfo(float sampleRate, float phase0) {
        this.rate = sampleRate;
        this.phase = phase0;
    }

    public void setFreq(float hz) {
        freq = Math.max(0.01f, hz);
    }

    /** −1..1 */
    public float sine() {
        phase += freq / rate;
        if (phase >= 1f) {
            phase -= 1f;
        }
        return (float) Math.sin(2.0 * Math.PI * phase);
    }

    public float triangle() {
        phase += freq / rate;
        if (phase >= 1f) {
            phase -= 1f;
        }
        return phase < 0.5f ? phase * 4f - 1f : 3f - phase * 4f;
    }
}
