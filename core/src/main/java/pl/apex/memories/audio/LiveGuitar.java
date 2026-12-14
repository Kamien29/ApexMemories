package pl.apex.memories.audio;

import java.util.ArrayList;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.AudioDevice;
import com.badlogic.gdx.utils.Disposable;

import pl.apex.memories.audio.dsp.Biquad;
import pl.apex.memories.gear.Gear;
import pl.apex.memories.gear.Rig;
import pl.apex.memories.guitar.GuitarState;

/**
 * Żywa gitara: sześć strun brzmi naprawdę jednocześnie, a sygnał idzie całym torem —
 * struna, przetwornik, potencjometry, kabel, kostki z podłogi, przedwzmacniacz, wzmacniacz i kolumna.
 * Wszystko liczy się w osobnym wątku przy 44,1 kHz; wątek gry tylko wrzuca zdarzenia do kolejki.
 */
public class LiveGuitar implements Disposable {
    public static final int STRINGS = 6;
    public static final float RATE = 44100f;
    private static final int BUF = 512;

    private static final int OP_PLUCK = 0;
    private static final int OP_GLIDE = 1;
    private static final int OP_HAMMER = 2;
    private static final int OP_MUTE = 3;
    private static final int OP_MUTE_ALL = 4;
    private static final int OP_PALM = 5;
    private static final int OP_PEDAL = 6;
    private static final int OP_KNOB = 7;

    private static final class Cmd {
        int op;
        int s;
        float a;
        float b;
        int delay;
        String id;
    }

    private final AudioDevice device;
    private final Thread thread;
    private final ConcurrentLinkedQueue<Cmd> queue = new ConcurrentLinkedQueue<Cmd>();
    private final ArrayList<Cmd> pending = new ArrayList<Cmd>();
    private final GuitarVoice[] voices = new GuitarVoice[STRINGS];
    private final Random rnd = new Random();

    private final Biquad body1 = new Biquad();
    private final Biquad body2 = new Biquad();
    private final Biquad tonePot = new Biquad();
    private final Biquad cable = new Biquad();
    private final Biquad unplugged = new Biquad();
    private final Biquad preMid = new Biquad();
    private final AmpSim amp = new AmpSim();

    /** Łańcuch kostek — podmieniany w całości, więc wątek dźwięku zawsze widzi spójną listę. */
    private volatile Pedal[] chain = new Pedal[0];
    private volatile boolean hasAmp;
    private volatile float preampGain;
    private volatile float guitarLevel = 1f;
    private volatile float hum;
    private volatile float noise;
    private volatile float buzz;
    private volatile float volume = 1f;
    private volatile float extraDrive;
    private volatile boolean running = true;
    private boolean palm;
    private float humPhase;

    public LiveGuitar() {
        for (int i = 0; i < STRINGS; i++) {
            voices[i] = new GuitarVoice(RATE, rnd);
        }
        body1.peak(RATE, 230f, 1.2f, 3f);
        body2.peak(RATE, 1150f, 1.0f, -2.5f);
        tonePot.lowpass(RATE, 7000f, 0.7f);
        cable.lowpass(RATE, 11000f, 0.7f);
        unplugged.lowpass(RATE, 2600f, 0.7f);
        preMid.peak(RATE, 700f, 0.9f, 0f);
        amp.prepare(RATE);
        amp.setVoicing(AmpSim.CRUNCH, 1f);
        device = Gdx.audio.newAudioDevice((int) RATE, true);
        thread = new Thread(new Runnable() {
            @Override
            public void run() {
                loop();
            }
        }, "apex-live-guitar");
        thread.setDaemon(true);
        thread.setPriority(Thread.MAX_PRIORITY);
        thread.start();
    }

    // --- ustawianie toru ---

    /** Buduje tor z aktualnego zestawu i stanu gitary. Wywoływane z wątku gry. */
    public void configure(Rig rig, Gear.Def guitarDef, GuitarState g) {
        float bright = guitarDef == null ? 0.45f : guitarDef.brightness;
        float hb = guitarDef == null ? 0f : guitarDef.humbucker;
        float sustain = guitarDef == null ? 2.4f : guitarDef.sustain;
        // stan gitary: zużyte struny gasną szybciej i są matowe, wysokość przetwornika to poziom sygnału
        float pickupPos = 0.46f - 0.36f * Math.max(0f, Math.min(1f, rig.pickup));
        for (int i = 0; i < STRINGS; i++) {
            float wear = g == null ? 0.2f : g.wear[i];
            voices[i].setBrightness(bright * (1f - 0.55f * wear));
            voices[i].setDecay(sustain * (1f - 0.35f * wear) * (0.6f + 0.4f * (g == null ? 1f : g.part[GuitarState.BRIDGE])));
            voices[i].setPickup(pickupPos, 0.55f + 0.25f * (1f - hb));
            // nowa struna trzyma bend lepiej niż zużyta
            voices[i].setBendSustain(0.006f + 0.006f * (1f - wear));
        }
        body1.peak(RATE, 200f + 120f * hb, 1.2f, 2.5f + 2f * hb);
        body2.peak(RATE, 1400f - 400f * hb, 1.0f, -2f - 2f * hb);
        tonePot.lowpass(RATE, 2600f + 7000f * (0.35f + 0.65f * bright), 0.7f);

        float pickupHeight = g == null ? 0.45f : g.pickupHeight;
        guitarLevel = (0.6f + 1.7f * Math.max(0.05f, Math.min(1f, pickupHeight))) * (0.8f + 0.7f * hb) * rig.volume;

        Gear.Def ampDef = Gear.get(rig.ampId);
        hasAmp = ampDef != null;
        if (ampDef != null) {
            Gear.Def cabDef = Gear.get(rig.cabId);
            amp.setVoicing(ampDef.voicing, ampDef.preGain);
            if (cabDef != null) {
                amp.setCab(cabDef.low, cabDef.high, cabDef.peakF, cabDef.peakG, cabDef.dipF, cabDef.dipG);
            } else if (ampDef.combo) {
                amp.setCab(120f, 5200f, 2600f, 3f, 950f, -3f);
            } else {
                amp.setCab(140f, 4000f, 2000f, 1f, 800f, -2f);
            }
            amp.setKnobs(Math.min(1f, rig.gain + extraDrive * 0.4f), rig.bass, rig.mid, rig.treble, rig.presence, rig.master);
            amp.setOversample(rig.oversample);
        }
        Gear.Def preDef = Gear.get(rig.preampId);
        if (preDef == null) {
            preampGain = 0f;
            preMid.peak(RATE, 700f, 0.9f, 0f);
        } else if ("p_rack9".equals(preDef.id)) {
            preampGain = 6.5f;
            preMid.peak(RATE, 650f, 1.1f, -9f);
        } else {
            preampGain = 2.4f;
            preMid.peak(RATE, 760f, 0.9f, 4f);
        }

        ArrayList<Pedal> list = new ArrayList<Pedal>();
        for (Rig.Slot s : rig.pedals) {
            Gear.Def d = Gear.get(s.id);
            if (d == null || d.pedalId.isEmpty()) {
                continue;
            }
            Pedal p = Pedals.create(d.pedalId);
            if (p == null) {
                continue;
            }
            p.prepare(RATE);
            if (s.knobs != null && s.knobs.length == p.knobs.length) {
                for (int i = 0; i < s.knobs.length; i++) {
                    p.setKnob(i, s.knobs[i]);
                }
            } else {
                s.knobs = new float[p.knobs.length];
                System.arraycopy(p.knobs, 0, s.knobs, 0, p.knobs.length);
            }
            p.on = s.on;
            list.add(p);
        }
        chain = list.toArray(new Pedal[0]);
    }

    public void setPedalOn(String pedalId, boolean on) {
        push(OP_PEDAL, 0, on ? 1f : 0f, 0f, 0, pedalId);
    }

    public void setPedalKnob(String pedalId, int index, float value) {
        push(OP_KNOB, index, value, 0f, 0, pedalId);
    }

    // --- sterowanie grą ---

    private void push(int op, int s, float a, float b, int delay, String id) {
        Cmd c = new Cmd();
        c.op = op;
        c.s = s;
        c.a = a;
        c.b = b;
        c.delay = delay;
        c.id = id;
        queue.add(c);
    }

    public void pluck(int string, float freq, float velocity) {
        push(OP_PLUCK, string, freq, velocity, 0, null);
    }

    public void pluckDelayed(int string, float freq, float velocity, float ms) {
        push(OP_PLUCK, string, freq, velocity, (int) (ms * RATE / 1000f), null);
    }

    public void glide(int string, float freq, float glideMs) {
        push(OP_GLIDE, string, freq, glideMs, 0, null);
    }

    public void hammer(int string, float freq, float strength) {
        push(OP_HAMMER, string, freq, strength, 0, null);
    }

    public void mute(int string) {
        push(OP_MUTE, string, 1f, 0f, 0, null);
    }

    public void muteAll() {
        push(OP_MUTE_ALL, 0, 1f, 0f, 0, null);
    }

    public void setPalmMute(boolean on) {
        push(OP_PALM, 0, on ? 1f : 0f, 0f, 0, null);
    }

    /** Wady sprzętu i dodatkowy przester z panelu gry. */
    public void setTone(float drive, float hum, float noise, float buzz) {
        this.extraDrive = drive;
        this.hum = hum;
        this.noise = noise;
        this.buzz = buzz;
    }

    public void setVolume(float v) {
        volume = v;
    }

    // --- synteza ---

    private void apply(Cmd c) {
        GuitarVoice v = c.s >= 0 && c.s < STRINGS ? voices[c.s] : null;
        switch (c.op) {
            case OP_PLUCK:
                if (v != null && c.a > 20f) {
                    v.pluck(c.a, c.b, 0.17f, 0.75f);
                    if (palm) {
                        v.mute(0.85f);
                    }
                }
                break;
            case OP_GLIDE:
                if (v != null && c.a > 20f) {
                    v.glide(c.a, c.b);
                }
                break;
            case OP_HAMMER:
                if (v != null && c.a > 20f) {
                    v.hammer(c.a, c.b);
                    if (palm) {
                        v.mute(0.85f);
                    }
                }
                break;
            case OP_MUTE:
                if (v != null) {
                    v.mute(1f);
                }
                break;
            case OP_MUTE_ALL:
                for (GuitarVoice x : voices) {
                    x.mute(1f);
                }
                break;
            case OP_PALM:
                palm = c.a > 0.5f;
                for (GuitarVoice x : voices) {
                    x.mute(palm ? 0.85f : 0f);
                }
                break;
            case OP_PEDAL: {
                Pedal[] ch = chain;
                for (Pedal p : ch) {
                    if (p.id.equals(c.id)) {
                        p.on = c.a > 0.5f;
                    }
                }
                break;
            }
            case OP_KNOB: {
                Pedal[] ch = chain;
                for (Pedal p : ch) {
                    if (p.id.equals(c.id)) {
                        p.setKnob(c.s, c.a);
                    }
                }
                break;
            }
            default:
                break;
        }
    }

    private void loop() {
        short[] out = new short[BUF];
        try {
            while (running) {
                Cmd c;
                while ((c = queue.poll()) != null) {
                    if (c.delay > 0) {
                        pending.add(c);
                    } else {
                        apply(c);
                    }
                }
                for (int i = pending.size() - 1; i >= 0; i--) {
                    Cmd p = pending.get(i);
                    p.delay -= BUF;
                    if (p.delay <= 0) {
                        apply(p);
                        pending.remove(i);
                    }
                }
                Pedal[] ch = chain;
                float lvl = guitarLevel;
                float hm = hum;
                float ns = noise;
                float bz = buzz;
                float vol = volume;
                boolean plugged = hasAmp;
                float preG = preampGain;

                for (int n = 0; n < BUF; n++) {
                    float s = 0f;
                    for (int i = 0; i < STRINGS; i++) {
                        if (voices[i].isActive()) {
                            s += voices[i].process();
                        }
                    }
                    s *= lvl;
                    s = body1.process(s);
                    s = body2.process(s);
                    s = tonePot.process(s);
                    if (bz > 0f && s != 0f) {
                        s += bz * 0.04f * (rnd.nextFloat() * 2f - 1f) * (s > 0f ? 1f : -1f);
                    }
                    humPhase += 50f / RATE;
                    if (humPhase > 1f) {
                        humPhase -= 1f;
                    }
                    s += hm * 0.035f * (float) Math.sin(2.0 * Math.PI * humPhase);
                    s += ns * 0.012f * (rnd.nextFloat() * 2f - 1f);
                    s = cable.process(s);

                    for (int i = 0; i < ch.length; i++) {
                        if (ch[i].on) {
                            s = ch[i].process(s);
                        }
                    }
                    if (preG > 0f) {
                        s = (float) Math.tanh(s * preG) * 0.8f;
                        s = preMid.process(s);
                    }
                    float y = plugged ? amp.process(s) : unplugged.process(s) * 0.22f;
                    y *= vol * 1.25f;
                    if (y > 1f) {
                        y = 1f;
                    } else if (y < -1f) {
                        y = -1f;
                    }
                    out[n] = (short) (y * 30000f);
                }
                device.writeSamples(out, 0, BUF);
            }
        } catch (Exception ignored) {
            // zamykanie urządzenia
        }
    }

    @Override
    public void dispose() {
        running = false;
        thread.interrupt();
        try {
            thread.join(200);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
        device.dispose();
    }
}
