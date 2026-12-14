package pl.apex.memories.audio;

import pl.apex.memories.audio.dsp.Biquad;

/**
 * Wzmacniacz: przedwzmacniacz lampowy (kilka stopni obcinania z kondensatorami międzystopniowymi),
 * bierna korekcja barwy, końcówka mocy z zapadaniem zasilania i kolumna.
 * Stopnie obcinające liczą się dwukrotnie gęściej, żeby przester nie brudził aliasingiem.
 */
public final class AmpSim {
    public static final int CLEAN = 0;
    public static final int CRUNCH = 1;
    public static final int HIGH_GAIN = 2;

    private float rate = 44100f;
    private int voicing = CRUNCH;
    private int stages = 2;
    private float gain = 0.4f;
    private float bassK = 0.5f;
    private float midK = 0.5f;
    private float trebleK = 0.5f;
    private float presenceK = 0.5f;
    private float master = 0.5f;
    private float preGainScale = 1f;

    private final Biquad input = new Biquad();
    private final Biquad[] inter = {new Biquad(), new Biquad(), new Biquad()};
    private final Biquad[] interLp = {new Biquad(), new Biquad(), new Biquad()};
    private final Biquad bass = new Biquad();
    private final Biquad mid = new Biquad();
    private final Biquad treble = new Biquad();
    private final Biquad presence = new Biquad();
    private final Biquad cabHp = new Biquad();
    private final Biquad cabLp1 = new Biquad();
    private final Biquad cabLp2 = new Biquad();
    private final Biquad cabPeak = new Biquad();
    private final Biquad cabDip = new Biquad();
    private final Biquad dc = new Biquad();
    private final float[] prevIn = new float[3];

    private float sag = 1f;
    private float env;
    private boolean oversample = true;

    // parametry kolumny
    private float cabLow = 90f;
    private float cabHigh = 5000f;
    private float cabPeakF = 2300f;
    private float cabPeakG = 4f;
    private float cabDipF = 780f;
    private float cabDipG = -4f;

    public void prepare(float sampleRate) {
        rate = sampleRate;
        rebuild();
    }

    public void setOversample(boolean v) {
        oversample = v;
    }

    public void setVoicing(int v, float preGain) {
        voicing = v;
        preGainScale = preGain;
        stages = v == HIGH_GAIN ? 3 : v == CRUNCH ? 2 : 1;
        rebuild();
    }

    public void setCab(float low, float high, float peakF, float peakG, float dipF, float dipG) {
        cabLow = low;
        cabHigh = high;
        cabPeakF = peakF;
        cabPeakG = peakG;
        cabDipF = dipF;
        cabDipG = dipG;
        rebuild();
    }

    /** Gałki 0–1. */
    public float masterLevel() {
        return master;
    }

    public void setKnobs(float gain, float bass, float mid, float treble, float presence, float master) {
        this.gain = gain;
        this.bassK = bass;
        this.midK = mid;
        this.trebleK = treble;
        this.presenceK = presence;
        this.master = master;
        rebuild();
    }

    private void rebuild() {
        // im więcej gainu, tym mocniej obcinamy dół przed lampami — inaczej robi się błoto
        input.highpass(rate, voicing == HIGH_GAIN ? 110f : 72f, 0.7f);
        for (int i = 0; i < 3; i++) {
            inter[i].highpass(rate, 60f + i * 55f, 0.7f);
            interLp[i].lowpass(rate, 9000f - i * 1500f, 0.7f);
        }
        this.bass.lowShelf(rate, 150f, -13f + bassK * 26f);
        float midF = voicing == HIGH_GAIN ? 620f : 820f;
        this.mid.peak(rate, midF, 0.8f, -12f + midK * 24f);
        this.treble.highShelf(rate, 2600f, -12f + trebleK * 24f);
        this.presence.peak(rate, 3800f, 0.9f, -4f + presenceK * 12f);
        cabHp.highpass(rate, cabLow, 0.8f);
        cabLp1.lowpass(rate, cabHigh, 0.72f);
        cabLp2.lowpass(rate, cabHigh * 1.25f, 0.72f);
        cabPeak.peak(rate, cabPeakF, 1.1f, cabPeakG);
        cabDip.peak(rate, cabDipF, 1.0f, cabDipG);
        dc.highpass(rate, 28f, 0.7f);
    }

    private static float tube(float x, float bias) {
        // lampa obcina asymetrycznie: górę mocniej niż dół
        float y = x + bias;
        float a = y > 0f ? (float) Math.tanh(y * 0.86f) : (float) Math.tanh(y * 1.22f);
        return a - (float) Math.tanh(bias * 0.86f);
    }

    private float stage(int i, float x, float g, float bias) {
        float in = inter[i].process(x) * g;
        float y;
        if (oversample) {
            float mid2 = (prevIn[i] + in) * 0.5f;
            y = (tube(mid2, bias) + tube(in, bias)) * 0.5f;
        } else {
            y = tube(in, bias);
        }
        prevIn[i] = in;
        return interLp[i].process(y);
    }

    public float process(float x) {
        float pre = input.process(x);
        // krzywa kwadratowa: na dole gałki kanał jest czysty, na górze piec naprawdę pcha
        float g1 = (0.4f + 11f * gain * gain) * preGainScale;
        float y = stage(0, pre, g1, 0.06f);
        if (stages > 1) {
            y = stage(1, y, 1.0f + 6.2f * gain * gain, -0.05f);
        }
        if (stages > 2) {
            y = stage(2, y, 1.0f + 5.6f * gain * gain, 0.08f);
        }
        y = bass.process(y);
        y = mid.process(y);
        y = treble.process(y);
        y = presence.process(y);

        // końcówka mocy: przy mocnym graniu zasilanie siada i dźwięk się „ugina"
        float a = y < 0f ? -y : y;
        env += (a - env) * (a > env ? 0.02f : 0.0009f);
        sag = 1f / (1f + env * 1.5f * master);
        float p = y * (0.3f + master * 3.4f) * sag;
        p = (float) Math.tanh(p * 1.15f);

        float c = cabHp.process(p);
        c = cabDip.process(c);
        c = cabPeak.process(c);
        c = cabLp1.process(c);
        c = cabLp2.process(c);
        return dc.process(c) * 0.9f;
    }
}
