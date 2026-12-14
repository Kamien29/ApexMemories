package pl.apex.memories.guitar;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import pl.apex.memories.audio.Synth;
import pl.apex.memories.game.GameContext;
import pl.apex.memories.localization.Lang;

/** Z tego, jak gitara jest naprawiona i ustawiona, wynika to, jak brzmi (i jak oceni ją publiczność). */
public final class GuitarSound {
    private GuitarSound() {
    }

    public static class Profile {
        public float buzz;     // brzęczenie na progach
        public float hum;      // buczenie 50 Hz
        public float crackle;  // trzaski potencjometrów
        public float noise;    // szum gniazda
        public float thin;     // za cicho (przetworniki za nisko)
        public float hot;      // przetworniki za blisko strun
        public float tuneErr;  // średnie rozstrojenie 0–1
        public float intonErr; // błąd intonacji 0–1
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    public static Profile analyze(GuitarState g) {
        Profile p = new Profile();
        p.buzz = clamp(Math.max(0f, -g.relief - 0.1f) * 1.6f + Math.max(0f, 0.3f - g.action) * 2f
                + (1f - g.part[GuitarState.FRETS]) * 0.35f + g.crack * 0.2f);
        int cold = 0;
        for (float s : g.solder) {
            if (s < 0.5f) {
                cold++;
            }
        }
        p.hum = clamp((1f - g.part[GuitarState.WIRING]) * 0.5f + cold / 3f * 0.35f);
        p.crackle = clamp((1f - g.part[GuitarState.POTS]) * 0.7f + g.dirt * 0.5f);
        p.noise = clamp((1f - g.part[GuitarState.JACK]) * 0.6f + g.dirt * 0.3f + (g.solder[1] < 0.5f ? 0.3f : 0f));
        p.thin = clamp(Math.max(0f, 0.3f - g.pickupHeight) * 2f);
        p.hot = clamp(Math.max(0f, g.pickupHeight - 0.65f) * 2f);
        float t = 0f;
        float in = 0f;
        int n = 0;
        for (int i = 0; i < 6; i++) {
            if (g.installed[i]) {
                t += Math.min(1f, Math.abs(g.cents[i]) / 60f);
                in += Math.min(1f, Math.abs(g.intonation[i]) / 30f);
                n++;
            }
        }
        p.tuneErr = n == 0 ? 1f : t / n;
        p.intonErr = n == 0 ? 1f : in / n;
        return p;
    }

    /** Jak wygodnie się gra (0–1): niska akcja, prosty gryf, dobre progi. */
    public static float playability(GuitarState g) {
        Profile p = analyze(g);
        float v = 1f - Math.max(0f, g.action - 0.6f) * 1.5f - p.buzz * 0.5f - Math.max(0f, g.relief - 0.4f) * 0.8f
                - (6 - g.installedCount()) * 0.08f;
        return clamp(v);
    }

    /** Ocena brzmienia 0–1 używana na koncertach. */
    public static float soundScore(GuitarState g) {
        Profile p = analyze(g);
        float bad = p.buzz * 0.5f + p.hum * 0.35f + p.crackle * 0.25f + p.noise * 0.2f + p.tuneErr * 0.7f
                + p.intonErr * 0.3f + (6 - g.installedCount()) / 6f * 0.6f + p.thin * 0.15f + p.hot * 0.15f;
        return clamp(1f - bad * 0.8f);
    }

    public static List<String> report(GuitarState g) {
        Profile p = analyze(g);
        List<String> out = new ArrayList<String>();
        int missing = 6 - g.installedCount();
        if (missing > 0) {
            out.add(Lang.pick("Brakuje strun: " + missing + ".", "Missing strings: " + missing + "."));
        }
        if (p.tuneErr > 0.35f) {
            out.add(Lang.pick("Gitara jest rozstrojona.", "The guitar is out of tune."));
        }
        if (g.relief < -0.2f) {
            out.add(Lang.pick("Gryf za prosty: struny brzęczą na progach.", "Neck too straight: strings buzz on the frets."));
        } else if (g.relief > 0.45f) {
            out.add(Lang.pick("Gryf za wygięty: akcja wysoka, trudno grać.", "Neck too bowed: high action, hard to play."));
        }
        if (g.action > 0.65f) {
            out.add(Lang.pick("Struny za wysoko nad progami.", "Strings too high above the frets."));
        } else if (g.action < 0.25f) {
            out.add(Lang.pick("Struny za nisko: brzęczą.", "Strings too low: they buzz."));
        }
        if (g.pickupHeight > 0.7f) {
            out.add(Lang.pick("Przetworniki za wysoko: dźwięk „faluje”.", "Pickups too high: the tone warbles."));
        } else if (g.pickupHeight < 0.25f) {
            out.add(Lang.pick("Przetworniki za nisko: gitara gra cicho.", "Pickups too low: the guitar is quiet."));
        }
        if (p.intonErr > 0.4f) {
            out.add(Lang.pick("Intonacja nieczysta: wyżej na gryfie fałszuje.", "Poor intonation: it plays sharp or flat up the neck."));
        }
        if (p.crackle > 0.3f) {
            out.add(Lang.pick("Potencjometry trzeszczą.", "The pots crackle."));
        }
        if (p.noise > 0.3f) {
            out.add(Lang.pick("Gniazdo jack szumi i zakłóca.", "The jack socket is noisy."));
        }
        if (p.hum > 0.3f) {
            out.add(Lang.pick("Buczenie sieci 50 Hz: okablowanie i luty do poprawy.", "50 Hz mains hum: wiring and joints need work."));
        }
        for (int i = 0; i < 3; i++) {
            if (g.solder[i] < 0.5f) {
                String[] pl = {"potencjometrów", "gniazda", "przetworników"};
                String[] en = {"pots", "jack", "pickups"};
                out.add(Lang.pick("Zimny lut przy " + pl[i] + ".", "Cold solder joint at the " + en[i] + "."));
            }
        }
        if (g.crack > 0.2f) {
            out.add(Lang.pick("Pęknięcie korpusu.", "The body is cracked."));
        }
        if (g.part[GuitarState.FRETS] < 0.4f) {
            out.add(Lang.pick("Progi mocno wytarte.", "Frets are badly worn."));
        }
        if (out.isEmpty()) {
            out.add(Lang.pick("Gitara jest w dobrym stanie.", "The guitar is in good shape."));
        }
        return out;
    }

    private static float[] renderString(GuitarState g, float freq, float wear, Profile p, Random r) {
        float[] s = Synth.pluckVoice(freq, 2.0f, 0.7f - 0.4f * wear, 2.4f * (0.6f + 0.4f * g.part[GuitarState.BRIDGE]), r);
        float amp = 1f - p.thin * 0.6f;
        float pop = 0f;
        for (int k = 0; k < s.length; k++) {
            float v = s[k] * amp;
            if (p.buzz > 0f) {
                v = (float) Math.tanh(v * (1f + p.buzz * 5f)) + p.buzz * 0.06f * (r.nextFloat() * 2f - 1f);
            }
            float t = k / (float) Synth.RATE;
            v += p.hum * (0.12f * (float) Math.sin(2 * Math.PI * 50 * t) + 0.06f * (float) Math.sin(2 * Math.PI * 150 * t));
            v += p.noise * 0.05f * (r.nextFloat() * 2f - 1f);
            if (r.nextFloat() < p.crackle * 0.0004f) {
                pop = (r.nextBoolean() ? 1f : -1f) * 0.6f;
            }
            v += pop;
            pop *= 0.97f;
            s[k] = v;
        }
        return s;
    }

    public static void playString(GameContext ctx, int string) {
        GuitarState g = ctx.state.guitar;
        if (!g.installed[string]) {
            ctx.toast(Lang.pick("Tej struny nie ma na gitarze.", "That string is not on the guitar."));
            return;
        }
        float[] s = renderString(g, g.freq(string, 0), g.wear[string], analyze(g), ctx.rng);
        ctx.audio.play(Synth.toPcm(s, 1.3f));
    }

    public static void playReference(GameContext ctx, int string) {
        ctx.audio.play(Synth.toPcm(Synth.tone(GuitarState.BASE_HZ[string], 1.2f), 1.2f));
    }

    private static int[] shape(String chord) {
        // progi na strunach E A D G B e; -1 = struna wyciszona
        if ("Em".equals(chord)) return new int[]{0, 2, 2, 0, 0, 0};
        if ("Am".equals(chord)) return new int[]{-1, 0, 2, 2, 1, 0};
        if ("C".equals(chord)) return new int[]{-1, 3, 2, 0, 1, 0};
        if ("D".equals(chord)) return new int[]{-1, -1, 0, 2, 3, 2};
        if ("G".equals(chord)) return new int[]{3, 2, 0, 0, 0, 3};
        if ("E".equals(chord)) return new int[]{0, 2, 2, 1, 0, 0};
        if ("A".equals(chord)) return new int[]{-1, 0, 2, 2, 2, 0};
        if ("Dm".equals(chord)) return new int[]{-1, -1, 0, 2, 3, 1};
        if ("F".equals(chord)) return new int[]{-1, -1, 3, 2, 1, 1};
        if ("E5".equals(chord)) return new int[]{0, 2, 2, -1, -1, -1};
        if ("A5".equals(chord)) return new int[]{-1, 0, 2, 2, -1, -1};
        if ("D5".equals(chord)) return new int[]{-1, -1, 0, 2, 3, -1};
        if ("G5".equals(chord)) return new int[]{3, 5, 5, -1, -1, -1};
        if ("C5".equals(chord)) return new int[]{-1, 3, 5, 5, -1, -1};
        return new int[]{0, 2, 2, 0, 0, 0};
    }

    /** Gra przebieg akordów, np. "Em C G D", w tempie bpm, na aktualnie ustawionej gitarze. */
    public static void playProgression(GameContext ctx, String progression, int bpm) {
        GuitarState g = ctx.state.guitar;
        Profile p = analyze(g);
        String[] chords = progression.split(" ");
        float chordSec = Math.max(0.6f, Math.min(1.6f, 120f / bpm));
        int per = (int) (chordSec * Synth.RATE);
        float[] mix = new float[per * chords.length + Synth.RATE];
        for (int c = 0; c < chords.length; c++) {
            int[] sh = shape(chords[c]);
            int strum = 0;
            for (int s = 0; s < 6; s++) {
                if (sh[s] < 0 || !g.installed[s]) {
                    continue;
                }
                float[] str = Synth.pluckVoice(g.freq(s, sh[s]), 1.4f,
                        0.72f - 0.45f * g.wear[s], 2.2f, ctx.rng);
                Synth.mixInto(mix, str, c * per + strum * 700, 0.35f);
                strum++;
            }
        }
        if (p.buzz > 0f || p.hum > 0f || p.noise > 0f) {
            for (int k = 0; k < mix.length; k++) {
                float t = k / (float) Synth.RATE;
                mix[k] += p.hum * 0.08f * (float) Math.sin(2 * Math.PI * 50 * t) + p.noise * 0.04f * (ctx.rng.nextFloat() * 2f - 1f);
                if (p.buzz > 0f) {
                    mix[k] = (float) Math.tanh(mix[k] * (1f + p.buzz * 3f));
                }
            }
        }
        ctx.audio.play(Synth.toPcm(mix, 1.0f));
    }
}
