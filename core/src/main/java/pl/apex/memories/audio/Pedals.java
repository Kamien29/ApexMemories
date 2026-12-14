package pl.apex.memories.audio;

import pl.apex.memories.audio.dsp.Biquad;
import pl.apex.memories.audio.dsp.DelayLine;
import pl.apex.memories.audio.dsp.Lfo;
import pl.apex.memories.localization.Lang;

/**
 * Kostki z podłogi: przester, dystorsja z wycięciem środka, chorus, delay, pogłos i bramka szumów.
 * Nie są to nazwy z katalogu żadnej firmy, tylko to samo, co one robią z sygnałem.
 */
public final class Pedals {
    public static final String GOLD_DRIVE = "golddrive";
    public static final String METAL_ZONE = "metalzone";
    public static final String CHORUS = "chorus";
    public static final String DELAY = "delay";
    public static final String REVERB = "reverb";
    public static final String GATE = "gate";

    private Pedals() {
    }

    public static Pedal create(String id) {
        if (GOLD_DRIVE.equals(id)) {
            return new GoldDrive();
        }
        if (METAL_ZONE.equals(id)) {
            return new MetalZone();
        }
        if (CHORUS.equals(id)) {
            return new Chorus();
        }
        if (DELAY.equals(id)) {
            return new Delay();
        }
        if (REVERB.equals(id)) {
            return new Reverb();
        }
        if (GATE.equals(id)) {
            return new Gate();
        }
        return null;
    }

    public static String labelOf(String id) {
        Pedal p = create(id);
        return p == null ? id : p.label();
    }

    /** Przester o złotym, miękkim charakterze: obcina dół przed dystorsją i podbija środek. */
    public static final class GoldDrive extends Pedal {
        private final Biquad pre = new Biquad();
        private final Biquad mid = new Biquad();
        private final Biquad tone = new Biquad();
        private final Biquad dc = new Biquad();

        public GoldDrive() {
            super(GOLD_DRIVE, 3, 0.45f, 0.55f, 0.6f);
        }

        @Override
        public String label() {
            return "GOLD DRIVE";
        }

        @Override
        public String[] knobNames() {
            return new String[]{Lang.pick("przester", "drive"), Lang.pick("barwa", "tone"), Lang.pick("poziom", "level")};
        }

        @Override
        public void prepare(float sampleRate) {
            super.prepare(sampleRate);
            pre.highpass(rate, 700f, 0.7f);
            mid.peak(rate, 740f, 0.8f, 7f);
            dc.highpass(rate, 35f, 0.7f);
            tone.lowpass(rate, 1800f + knob(1) * 5200f, 0.6f);
        }

        @Override
        public void setKnob(int i, float v) {
            super.setKnob(i, v);
            if (i == 1) {
                tone.lowpass(rate, 1800f + knob(1) * 5200f, 0.6f);
            }
        }

        @Override
        public float process(float x) {
            float g = 1.6f + knob(0) * 26f;
            float clean = x;
            float y = pre.process(x) * g;
            y = diode(y, 0.18f);
            y = mid.process(y);
            y = tone.process(y);
            y = dc.process(y);
            // trochę czystego sygnału pod spodem — tak działa ten typ przesteru
            return (y * 0.75f + clean * 0.4f) * (0.25f + knob(2) * 1.1f);
        }
    }

    /** Dystorsja metalowa: dwa stopnie obcinania i parametryczne wycięcie środka. */
    public static final class MetalZone extends Pedal {
        private final Biquad pre = new Biquad();
        private final Biquad scoop = new Biquad();
        private final Biquad bass = new Biquad();
        private final Biquad treble = new Biquad();
        private final Biquad post = new Biquad();
        private final Biquad dc = new Biquad();
        private float z;

        public MetalZone() {
            super(METAL_ZONE, 6, 0.7f, 0.6f, 0.55f, 0.3f, 0.45f, 0.5f);
        }

        @Override
        public String label() {
            return "METAL ZONE";
        }

        @Override
        public String[] knobNames() {
            return new String[]{Lang.pick("dystorsja", "distortion"), Lang.pick("bas", "bass"),
                    Lang.pick("góra", "treble"), Lang.pick("środek", "mid"),
                    Lang.pick("środek: częstotliwość", "mid freq"), Lang.pick("poziom", "level")};
        }

        @Override
        public void prepare(float sampleRate) {
            super.prepare(sampleRate);
            pre.highpass(rate, 160f, 0.7f);
            post.lowpass(rate, 6200f, 0.7f);
            dc.highpass(rate, 60f, 0.7f);
            updateEq();
        }

        private void updateEq() {
            bass.lowShelf(rate, 180f, -14f + knob(1) * 26f);
            treble.highShelf(rate, 3200f, -14f + knob(2) * 26f);
            float f = 220f + knob(4) * 1900f;
            float g = -18f + knob(3) * 32f;
            scoop.peak(rate, f, 1.1f, g);
        }

        @Override
        public void setKnob(int i, float v) {
            super.setKnob(i, v);
            updateEq();
        }

        @Override
        public float process(float x) {
            float g = 20f + knob(0) * 180f;
            float y = pre.process(x) * g;
            y = diode(y, 0.25f);
            z += (y - z) * 0.45f;
            y = softClip(z * 2.4f);
            y = bass.process(y);
            y = scoop.process(y);
            y = treble.process(y);
            y = post.process(y);
            y = dc.process(y);
            return y * (0.12f + knob(5) * 0.5f);
        }
    }

    /** Chorus: dwa modulowane opóźnienia, lekko rozstrojone względem siebie. */
    public static final class Chorus extends Pedal {
        private DelayLine line;
        private Lfo lfo1;
        private Lfo lfo2;
        private final Biquad hp = new Biquad();

        public Chorus() {
            super(CHORUS, 3, 0.35f, 0.5f, 0.45f);
        }

        @Override
        public String label() {
            return "CHORUS";
        }

        @Override
        public String[] knobNames() {
            return new String[]{Lang.pick("tempo", "rate"), Lang.pick("głębokość", "depth"), Lang.pick("miks", "mix")};
        }

        @Override
        public void prepare(float sampleRate) {
            super.prepare(sampleRate);
            line = new DelayLine((int) (rate * 0.05f));
            lfo1 = new Lfo(rate);
            lfo2 = new Lfo(rate, 0.33f);
            hp.highpass(rate, 120f, 0.7f);
        }

        @Override
        public float process(float x) {
            lfo1.setFreq(0.15f + knob(0) * 3.2f);
            lfo2.setFreq(0.15f + knob(0) * 3.2f * 1.17f);
            float base = rate * 0.012f;
            float depth = rate * 0.0012f * (0.2f + knob(1) * 1.6f);
            line.write(hp.process(x));
            float a = line.read(base + depth * (1f + lfo1.sine()));
            float b = line.read(base * 1.4f + depth * (1f + lfo2.triangle()));
            float wet = (a + b) * 0.5f;
            float m = knob(2);
            return x * (1f - m * 0.5f) + wet * m;
        }
    }

    /** Delay z taśmowym charakterem: powtórki gasną i ciemnieją. */
    public static final class Delay extends Pedal {
        private DelayLine line;
        private final Biquad damp = new Biquad();
        private float fb;

        public Delay() {
            super(DELAY, 3, 0.42f, 0.35f, 0.3f);
        }

        @Override
        public String label() {
            return "DELAY";
        }

        @Override
        public String[] knobNames() {
            return new String[]{Lang.pick("czas", "time"), Lang.pick("powtórki", "feedback"), Lang.pick("miks", "mix")};
        }

        @Override
        public void prepare(float sampleRate) {
            super.prepare(sampleRate);
            line = new DelayLine((int) (rate * 1.2f));
            damp.lowpass(rate, 3400f, 0.7f);
        }

        @Override
        public float process(float x) {
            float t = rate * (0.06f + knob(0) * 0.68f);
            float wet = line.read(t);
            fb = damp.process(wet) * (knob(1) * 0.86f);
            line.write(x + fb);
            return x + wet * knob(2) * 1.1f;
        }
    }

    /** Pogłos: trzy grzebienie i dwa filtry wszechprzepustowe (Schroeder). */
    public static final class Reverb extends Pedal {
        private final DelayLine[] comb = new DelayLine[3];
        private final float[] combT = new float[3];
        private final float[] combF = new float[3];
        private final DelayLine[] ap = new DelayLine[2];
        private final float[] apT = new float[2];
        private final Biquad[] damp = {new Biquad(), new Biquad(), new Biquad()};

        public Reverb() {
            super(REVERB, 2, 0.4f, 0.25f);
        }

        @Override
        public String label() {
            return Lang.pick("POGŁOS", "REVERB");
        }

        @Override
        public String[] knobNames() {
            return new String[]{Lang.pick("czas", "decay"), Lang.pick("miks", "mix")};
        }

        @Override
        public void prepare(float sampleRate) {
            super.prepare(sampleRate);
            float[] ms = {29.7f, 37.1f, 41.1f};
            for (int i = 0; i < 3; i++) {
                comb[i] = new DelayLine((int) (rate * 0.06f));
                combT[i] = rate * ms[i] / 1000f;
            }
            float[] apMs = {5.0f, 1.7f};
            for (int i = 0; i < 2; i++) {
                ap[i] = new DelayLine((int) (rate * 0.02f));
                apT[i] = rate * apMs[i] / 1000f;
            }
            for (Biquad b : damp) {
                b.lowpass(rate, 4200f, 0.7f);
            }
        }

        @Override
        public float process(float x) {
            float g = 0.62f + knob(0) * 0.33f;
            float sum = 0f;
            for (int i = 0; i < 3; i++) {
                float v = comb[i].read(combT[i]);
                combF[i] = damp[i].process(v) * g;
                comb[i].write(x * 0.3f + combF[i]);
                sum += v;
            }
            float y = sum / 3f;
            for (int i = 0; i < 2; i++) {
                float d = ap[i].read(apT[i]);
                float in = y + d * -0.5f;
                ap[i].write(in);
                y = d + in * 0.5f;
            }
            return x + y * knob(1) * 1.4f;
        }
    }

    /** Bramka szumów: bez niej wysoki gain szumi między nutami. */
    public static final class Gate extends Pedal {
        private float env;
        private float gain = 1f;

        public Gate() {
            super(GATE, 1, 0.3f);
        }

        @Override
        public String label() {
            return Lang.pick("BRAMKA", "GATE");
        }

        @Override
        public String[] knobNames() {
            return new String[]{Lang.pick("próg", "threshold")};
        }

        @Override
        public float process(float x) {
            float a = x < 0f ? -x : x;
            env += (a - env) * (a > env ? 0.25f : 0.0012f);
            float th = 0.0015f + knob(0) * 0.05f;
            float want = env > th ? 1f : 0f;
            gain += (want - gain) * (want > gain ? 0.08f : 0.004f);
            return x * gain;
        }
    }
}
