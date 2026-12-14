package pl.apex.memories.guitar.play;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;

import pl.apex.memories.audio.LiveGuitar;
import pl.apex.memories.guitar.Fretboard;
import pl.apex.memories.guitar.GuitarSound;
import pl.apex.memories.guitar.GuitarState;
import pl.apex.memories.guitar.Riff;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.ui.Ui;

/**
 * Gryf na ekranie — trzymasz telefon jak gryf gitary: lewy kciuk dociska progi, prawy szarpie struny
 * w pasku z prawej. Struny leżą poziomo (u góry cienka e, u dołu grube E), progi pionowo, zerowy po lewej.
 *
 * Co da się zagrać NAPRAWDĘ, bo liczy się każdy palec osobno:
 * - pojedyncze nuty i całe akordy (brzdąknięcie przeciągnięciem po strunach),
 * - hammer-on: dociśnięcie wyższego progu na brzmiącej strunie (bez szarpnięcia),
 * - pull-off: puszczenie palca, gdy struna jeszcze brzmi,
 * - slajd: przesunięcie palca w bok po gryfie,
 * - bend i vibrato: przesuwanie palca w górę/dół (struna podciąga się do dwóch półtonów),
 * - wyciszenie dłonią (palm mute) i wyciszenie struny dotknięciem paska z lewej.
 */
public class FretboardActor extends Actor {
    /** Zdarzenia do nagrywania riffu i do minigier. */
    public interface Listener {
        void onNote(int string, int fret, int type);
    }

    private static final int MAX_POINTERS = 10;
    /** Ile wysokości struny trzeba przejechać palcem, żeby to było barré, a nie podciąganie. */
    private static final float BARRE_ROWS = 1.15f;

    private static final class Touch {
        boolean active;
        boolean strum;
        int string;
        int fret;
        /** Zakres strun dociśniętych tym palcem — jeden palec może leżeć w poprzek kilku strun (barré). */
        int sLo;
        int sHi;
        float startY;
        float bend;
    }

    private final Ui ui;
    private final GuitarState g;
    private LiveGuitar live;
    private Listener listener;

    private final boolean[][] held = new boolean[6][Fretboard.FRETS + 2];
    private final int[] sounding = new int[6];
    private final float[] ring = new float[6];
    private final float[] bend = new float[6];
    private final Touch[] touches = new Touch[MAX_POINTERS];

    private int firstFret;
    private int visFrets = 6;
    /** Ile strun widać naraz (3–6) i od której. Mniej strun = szerzej między nimi, więc palce się mieszczą. */
    private int visStrings = 6;
    private int firstString;
    private boolean palmMute;
    private boolean leftHanded;
    private float time;
    private float bendScale = 1.1f;
    private final float[] bendStress = new float[6];
    private int brokenString = -1;
    private String lastChord = "";
    private String lastNote = "";
    /** Podświetlany chwyt (minigra „nauka chwytów”). */
    private int[] hintFrets;

    public FretboardActor(Ui ui, GuitarState g, LiveGuitar live) {
        this.ui = ui;
        this.g = g;
        this.live = live;
        for (int i = 0; i < MAX_POINTERS; i++) {
            touches[i] = new Touch();
        }
        for (int i = 0; i < 6; i++) {
            sounding[i] = -1;
        }
        addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                if (pointer >= MAX_POINTERS) {
                    return false;
                }
                press(pointer, x, y);
                return true;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int pointer) {
                if (pointer < MAX_POINTERS) {
                    drag(pointer, x, y);
                }
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                if (pointer < MAX_POINTERS) {
                    release(pointer);
                }
            }
        });
    }

    public void setLive(LiveGuitar l) {
        this.live = l;
        for (int s = 0; s < 6; s++) {
            sounding[s] = -1;
            ring[s] = 0f;
            bend[s] = 0f;
        }
    }

    public void setListener(Listener l) {
        this.listener = l;
    }

    public void setHint(int[] frets) {
        this.hintFrets = frets;
    }

    public void setLeftHanded(boolean v) {
        leftHanded = v;
    }

    public boolean isLeftHanded() {
        return leftHanded;
    }

    public void setPalmMute(boolean v) {
        palmMute = v;
        live.setPalmMute(v);
    }

    public boolean isPalmMute() {
        return palmMute;
    }

    public int getFirstFret() {
        return firstFret;
    }

    public void shift(int by) {
        firstFret = MathUtils.clamp(firstFret + by, 0, Fretboard.FRETS - visFrets);
    }

    public void setVisibleFrets(int n) {
        visFrets = MathUtils.clamp(n, 4, 9);
        firstFret = MathUtils.clamp(firstFret, 0, Fretboard.FRETS - visFrets);
    }

    public int getVisibleFrets() {
        return visFrets;
    }

    public String chordName() {
        return lastChord;
    }

    public String noteName() {
        return lastNote;
    }

    /** Aktualnie trzymany układ progów (−1 = struna nie dociśnięta). */
    public int[] pressedFrets() {
        int[] out = new int[6];
        for (int s = 0; s < 6; s++) {
            out[s] = topFret(s);
        }
        return out;
    }

    // --- geometria ---

    private float strumWidth() {
        return getWidth() * 0.17f;
    }

    private float muteWidth() {
        return getWidth() * 0.05f;
    }

    private float neckX() {
        return leftHanded ? strumWidth() : muteWidth();
    }

    private float neckWidth() {
        return getWidth() - strumWidth() - muteWidth();
    }

    /**
     * Ile pikseli odpowiada dwóm półtonom podciągnięcia. Liczone od wysokości ekranu, nie od odstępu
     * strun — inaczej zmiana okienka strun zmieniałaby czułość bendu pod palcem.
     */
    private float bendPixels() {
        return ui.u * 0.85f * bendScale;
    }

    public float getBendScale() {
        return bendScale;
    }

    /** Czułość podciągania: 0,6 = krótki ruch na dwa półtony, 2,0 = długi i precyzyjny. */
    public void setBendScale(float v) {
        bendScale = MathUtils.clamp(v, 0.6f, 2.2f);
    }

    private float rowHeight() {
        return getHeight() / visStrings;
    }

    /** Pozycja Y środka struny (0 = grube E na dole); struny poza okienkiem wypadają za ekran. */
    private float stringY(int s) {
        return rowHeight() * (s - firstString + 0.5f);
    }

    private int stringAt(float y) {
        int i = firstString + (int) (y / rowHeight());
        return MathUtils.clamp(i, firstString, firstString + visStrings - 1);
    }

    private int lastVisibleString() {
        return Math.min(5, firstString + visStrings - 1);
    }

    public int getVisibleStrings() {
        return visStrings;
    }

    public int getFirstString() {
        return firstString;
    }

    /** 3–6 strun naraz. Przy 3 odstęp jest dwa razy większy niż przy 6 — tam mieszczą się palce. */
    public void setVisibleStrings(int n) {
        visStrings = MathUtils.clamp(n, 3, 6);
        firstString = MathUtils.clamp(firstString, 0, 6 - visStrings);
    }

    public void shiftStrings(int by) {
        firstString = MathUtils.clamp(firstString + by, 0, 6 - visStrings);
    }

    private int fretAt(float x) {
        float rel = (x - neckX()) / neckWidth();
        if (leftHanded) {
            rel = 1f - rel;
        }
        int idx = (int) (rel * visFrets);
        return MathUtils.clamp(firstFret + idx + 1, 1, Fretboard.FRETS);
    }

    private float fretCellX(int fret) {
        int idx = fret - firstFret - 1;
        float cell = neckWidth() / visFrets;
        return leftHanded ? neckX() + neckWidth() - (idx + 1) * cell : neckX() + idx * cell;
    }

    private boolean inStrum(float x) {
        return leftHanded ? x < strumWidth() : x > getWidth() - strumWidth();
    }

    private boolean inMute(float x) {
        return leftHanded ? x > getWidth() - muteWidth() : x < muteWidth();
    }

    // --- gra ---

    private int topFret(int s) {
        for (int f = Fretboard.FRETS; f >= 1; f--) {
            if (held[s][f]) {
                return f;
            }
        }
        return -1;
    }

    private float freqOf(int s, int fret, float bendSemis) {
        float base = g.freq(s, Math.max(0, fret));
        return bendSemis == 0f ? base : base * (float) Math.pow(2.0, bendSemis / 12.0);
    }

    private void press(int pointer, float x, float y) {
        Touch t = touches[pointer];
        t.active = true;
        t.bend = 0f;
        t.startY = y;
        int s = stringAt(y);
        t.string = s;
        if (inMute(x)) {
            t.strum = false;
            t.fret = -1;
            live.mute(s);
            sounding[s] = -1;
            ring[s] = 0f;
            note(s, 0, Riff.MUTE);
            return;
        }
        if (inStrum(x)) {
            t.strum = true;
            t.fret = -1;
            strike(s, 0.85f, Riff.PLUCK);
            return;
        }
        t.strum = false;
        int fret = fretAt(x);
        t.fret = fret;
        t.sLo = s;
        t.sHi = s;
        fingerDown(s, fret);
        updateNames();
    }

    /** Dociśnięcie jednej struny: na brzmiącej strunie to hammer-on, na cichej — ciche puknięcie. */
    private void fingerDown(int s, int fret) {
        int before = topFret(s);
        held[s][fret] = true;
        int after = topFret(s);
        if (after == before) {
            return;
        }
        if (ring[s] > 0.08f) {
            sounding[s] = after;
            live.hammer(s, freqOf(s, after, bend[s]), 0.55f);
            note(s, after, Riff.HAMMER);
        } else if (fret == after) {
            sounding[s] = after;
            live.hammer(s, freqOf(s, after, bend[s]), 0.22f);
            ring[s] = 0.45f;
            note(s, after, Riff.HAMMER);
        }
    }

    private void fingerUp(int s, int fret) {
        int before = topFret(s);
        held[s][fret] = false;
        int after = topFret(s);
        if (after != before && ring[s] > 0.08f) {
            sounding[s] = after;
            live.hammer(s, freqOf(s, after, 0f), 0.42f);
            note(s, after, Riff.PULL);
        }
    }

    /** Palec położony w poprzek gryfu dociska wszystkie struny po drodze — tak się łapie barré. */
    private void extendBarre(Touch t, int s) {
        int lo = Math.min(t.sLo, s);
        int hi = Math.max(t.sHi, s);
        for (int i = lo; i <= hi; i++) {
            if (!held[i][t.fret]) {
                fingerDown(i, t.fret);
            }
        }
        t.sLo = lo;
        t.sHi = hi;
        t.string = s;
    }

    private void releaseRange(Touch t) {
        for (int i = t.sLo; i <= t.sHi; i++) {
            fingerUp(i, t.fret);
        }
    }

    private void drag(int pointer, float x, float y) {
        Touch t = touches[pointer];
        if (!t.active) {
            return;
        }
        int s = stringAt(y);
        if (t.strum) {
            if (s != t.string) {
                // przeciągnięcie po strunach = brzdąknięcie akordu
                int step = s > t.string ? 1 : -1;
                for (int i = t.string + step; ; i += step) {
                    strike(i, 0.8f, Riff.PLUCK);
                    if (i == s) {
                        break;
                    }
                }
                t.string = s;
            }
            return;
        }
        if (t.fret < 0) {
            return;
        }
        int fret = fretAt(x);
        if (fret != t.fret) {
            // slajd: cały palec (także barré) przesuwa się na inny próg
            boolean up = fret > t.fret;
            int lo = t.sLo;
            int hi = t.sHi;
            for (int i = lo; i <= hi; i++) {
                held[i][t.fret] = false;
                held[i][fret] = true;
            }
            t.fret = fret;
            for (int i = lo; i <= hi; i++) {
                if (topFret(i) == fret && ring[i] > 0.05f) {
                    sounding[i] = fret;
                    live.glide(i, freqOf(i, fret, bend[i]), 60f);
                    note(i, fret, up ? Riff.HAMMER : Riff.PULL);
                }
            }
            updateNames();
        } else if (Math.abs(y - t.startY) > rowHeight() * BARRE_ROWS && stringAt(y) != t.string) {
            // palec wyraźnie wyjechał poza swoją strunę, wciąż na tym samym progu = barré.
            // Drobne drgania palca i podciąganie zostają w obrębie struny i niczego nie dociskają.
            extendBarre(t, s);
            updateNames();
        }
        // bend i vibrato: palec w górę/dół — tylko dla pojedynczej struny
        float dy = y - t.startY;
        float semis = t.sHi > t.sLo ? 0f : MathUtils.clamp(-dy / bendPixels(), -0.7f, 2.5f);
        if (Math.abs(semis - t.bend) > 0.004f) {
            t.bend = semis;
            for (int i = t.sLo; i <= t.sHi; i++) {
                if (topFret(i) == t.fret) {
                    bend[i] = semis;
                    if (sounding[i] >= 0) {
                        live.glide(i, freqOf(i, sounding[i], semis), 13f);
                    }
                }
            }
        }
    }

    private void release(int pointer) {
        Touch t = touches[pointer];
        if (!t.active) {
            return;
        }
        t.active = false;
        if (t.strum || t.fret < 0) {
            return;
        }
        for (int i = t.sLo; i <= t.sHi; i++) {
            if (bend[i] != 0f) {
                bend[i] = 0f;
                if (sounding[i] >= 0) {
                    live.glide(i, freqOf(i, sounding[i], 0f), 90f);
                }
            }
        }
        releaseRange(t);
        updateNames();
    }

    /** Szarpnięcie struny z aktualnie dociśniętym progiem. */
    public void strike(int s, float velocity, int type) {
        if (s < 0 || s > 5) {
            return;
        }
        if (!g.installed[s]) {
            return;
        }
        int fret = topFret(s);
        sounding[s] = fret;
        ring[s] = 1f;
        live.pluck(s, freqOf(s, fret, bend[s]), velocity * (0.6f + 0.4f * (1f - g.wear[s])));
        note(s, Math.max(0, fret), type);
        updateNames();
    }

    /** Kładzie palec w poprzek całego progu — barré bez celowania w sześć punktów naraz. */
    public void barre(int fret) {
        if (fret < 1 || fret > Fretboard.FRETS) {
            return;
        }
        boolean already = true;
        for (int s = 0; s < 6; s++) {
            if (!held[s][fret]) {
                already = false;
            }
        }
        for (int s = 0; s < 6; s++) {
            if (already) {
                fingerUp(s, fret);
            } else if (!held[s][fret]) {
                fingerDown(s, fret);
            }
        }
        updateNames();
    }

    public boolean isBarred(int fret) {
        for (int s = 0; s < 6; s++) {
            if (!held[s][fret]) {
                return false;
            }
        }
        return true;
    }

    /** Brzdąknięcie całego akordu od grubych strun w dół (jak ręką). */
    public void strumAll(boolean down, float velocity) {
        int[] order = new int[6];
        for (int i = 0; i < 6; i++) {
            order[i] = down ? i : 5 - i;
        }
        for (int i = 0; i < 6; i++) {
            int s = order[i];
            if (!g.installed[s]) {
                continue;
            }
            int fret = topFret(s);
            sounding[s] = fret;
            ring[s] = 1f;
            live.pluckDelayed(s, freqOf(s, fret, bend[s]), velocity, i * 22f);
            note(s, Math.max(0, fret), Riff.PLUCK);
        }
        updateNames();
    }

    private void note(int s, int fret, int type) {
        if (listener != null) {
            listener.onNote(s, fret, type);
        }
    }

    private void updateNames() {
        int[] p = pressedFrets();
        String c = Fretboard.detect(p, g.installed);
        lastChord = c == null ? "" : c;
        int last = -1;
        int lastS = -1;
        for (int s = 0; s < 6; s++) {
            if (sounding[s] >= 0 && ring[s] > 0.2f) {
                last = sounding[s];
                lastS = s;
            }
        }
        lastNote = lastS < 0 ? "" : Fretboard.noteName(lastS, last);
    }

    /** Barwa wzmacniacza bierze się ze stanu gitary: szumy, buczenie, brzęczenie progów. */
    public void applyTone(float drive) {
        GuitarSound.Profile pr = GuitarSound.analyze(g);
        live.setTone(drive, pr.hum, pr.noise, pr.buzz);
    }

    /** Struna urwana przez zbyt mocny bend (−1 = żadna). Odczyt kasuje zgłoszenie. */
    public int consumeBrokenString() {
        int b = brokenString;
        brokenString = -1;
        return b;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        time += delta;
        // mocne podciąganie przeciąga strunę przez siodełko: strój ucieka, a zmęczona struna pęka
        for (int s = 0; s < 6; s++) {
            float b = bend[s] < 0f ? -bend[s] : bend[s];
            if (!g.installed[s] || b < 1.2f) {
                bendStress[s] *= 1f - Math.min(1f, delta * 0.6f);
                continue;
            }
            float load = (b - 1.2f) * delta * (0.45f + 0.9f * g.wear[s]);
            bendStress[s] += load;
            g.cents[s] -= load * 26f;
            if (bendStress[s] > 1.6f && g.wear[s] > 0.55f) {
                g.installed[s] = false;
                bendStress[s] = 0f;
                bend[s] = 0f;
                sounding[s] = -1;
                ring[s] = 0f;
                live.mute(s);
                brokenString = s;
            }
        }
        for (int s = 0; s < 6; s++) {
            if (ring[s] > 0f) {
                ring[s] -= delta * (palmMute ? 2.6f : 0.42f);
                if (ring[s] <= 0f) {
                    ring[s] = 0f;
                    sounding[s] = -1;
                }
            }
        }
    }

    // --- rysowanie ---

    private void rect(Batch b, float x, float y, float w, float h, float r, float gg, float bb, float a) {
        b.setColor(r, gg, bb, a);
        b.draw(ui.white, x, y, w, h);
    }

    @Override
    public void draw(Batch b, float parentAlpha) {
        float x0 = getX();
        float y0 = getY();
        float w = getWidth();
        float h = getHeight();
        float nx = x0 + neckX();
        float nw = neckWidth();
        float rh = rowHeight();
        float cell = nw / visFrets;

        // drewno gryfu (ciemny palisander) i boki
        rect(b, x0, y0, w, h, 0.10f, 0.08f, 0.07f, 1f);
        rect(b, nx, y0, nw, h, 0.26f, 0.15f, 0.09f, 1f);
        rect(b, nx, y0 + h - 6f, nw, 6f, 0.16f, 0.09f, 0.05f, 1f);
        rect(b, nx, y0, nw, 6f, 0.16f, 0.09f, 0.05f, 1f);

        // progi
        for (int i = 0; i <= visFrets; i++) {
            float fx = leftHanded ? nx + nw - i * cell : nx + i * cell;
            boolean nut = firstFret == 0 && i == 0;
            float fw = nut ? 10f : 4f;
            rect(b, fx - fw / 2f, y0, fw, h, nut ? 0.92f : 0.75f, nut ? 0.90f : 0.76f, nut ? 0.82f : 0.78f, 1f);
        }
        // znaczniki pozycji (perłowe kropki)
        for (int f = firstFret + 1; f <= firstFret + visFrets; f++) {
            int m = f % 12;
            if (m == 3 || m == 5 || m == 7 || m == 9) {
                float cx = fretCellX(f) + cell / 2f;
                rect(b, x0 + cx - 7f, y0 + h / 2f - 7f, 14f, 14f, 0.85f, 0.85f, 0.80f, 0.55f);
            } else if (m == 0) {
                float cx = fretCellX(f) + cell / 2f;
                rect(b, x0 + cx - 7f, y0 + h * 0.30f - 7f, 14f, 14f, 0.85f, 0.85f, 0.80f, 0.55f);
                rect(b, x0 + cx - 7f, y0 + h * 0.70f - 7f, 14f, 14f, 0.85f, 0.85f, 0.80f, 0.55f);
            }
        }

        // podpowiedź chwytu (minigra)
        if (hintFrets != null) {
            for (int s = firstString; s <= lastVisibleString(); s++) {
                int f = hintFrets[s];
                if (f > 0 && f > firstFret && f <= firstFret + visFrets) {
                    float cx = x0 + fretCellX(f) + cell / 2f;
                    float cy = y0 + stringY(s);
                    rect(b, cx - 19f, cy - 19f, 38f, 38f, 0.2f, 0.8f, 0.3f, 0.35f);
                } else if (f == 0) {
                    rect(b, x0 + 2f, y0 + stringY(s) - 10f, muteWidth() - 4f, 20f, 0.2f, 0.8f, 0.3f, 0.3f);
                }
            }
        }

        // struny — grubsze dla basów, drżą po szarpnięciu
        for (int s = firstString; s <= lastVisibleString(); s++) {
            float sy = y0 + stringY(s);
            float thick = 1.6f + (5 - s) * 0.9f;
            if (!g.installed[s]) {
                rect(b, nx, sy - 1f, nw, 2f, 0.35f, 0.3f, 0.28f, 0.5f);
                continue;
            }
            float amp = ring[s] * (rh * 0.18f);
            float bright = 0.62f + 0.30f * ring[s];
            if (amp < 0.6f) {
                rect(b, nx, sy - thick / 2f, nw, thick, bright, bright * 0.97f, bright * 0.86f, 1f);
            } else {
                int segs = 22;
                float sw = nw / segs;
                for (int i = 0; i < segs; i++) {
                    float t = (i + 0.5f) / segs;
                    float env = MathUtils.sin(t * MathUtils.PI);
                    float off = MathUtils.sin(time * 42f + t * 7f) * amp * env;
                    rect(b, nx + i * sw, sy + off - thick / 2f, sw + 1f, thick, bright, bright * 0.97f, bright * 0.86f, 1f);
                }
            }
        }

        // dociśnięte palce
        for (int s = firstString; s <= lastVisibleString(); s++) {
            for (int f = firstFret + 1; f <= firstFret + visFrets; f++) {
                if (held[s][f]) {
                    float cx = x0 + fretCellX(f) + cell / 2f;
                    float cy = y0 + stringY(s);
                    boolean top = topFret(s) == f;
                    rect(b, cx - 17f, cy - 17f, 34f, 34f, top ? 0.95f : 0.55f, top ? 0.78f : 0.5f, top ? 0.2f : 0.45f, 0.9f);
                }
            }
        }

        // pasek szarpania i pasek wyciszania
        float sx = leftHanded ? x0 : x0 + w - strumWidth();
        rect(b, sx, y0, strumWidth(), h, 0.14f, 0.12f, 0.16f, 1f);
        for (int s = firstString; s <= lastVisibleString(); s++) {
            float sy = y0 + stringY(s);
            rect(b, sx + 4f, sy - 2f, strumWidth() - 8f, 4f, 0.7f, 0.68f, 0.6f, 0.8f);
        }
        float mx = leftHanded ? x0 + w - muteWidth() : x0;
        rect(b, mx, y0, muteWidth(), h, palmMute ? 0.5f : 0.22f, 0.18f, 0.18f, 1f);

        // napisy: numery progów, nazwy strun, nuta i akord
        b.setColor(Color.WHITE);
        for (int f = firstFret + 1; f <= firstFret + visFrets; f++) {
            float cx = x0 + fretCellX(f) + cell / 2f;
            ui.font.setColor(0.85f, 0.82f, 0.7f, 1f);
            ui.font.draw(b, String.valueOf(f), cx - 8f, y0 + 20f);
        }
        for (int s = firstString; s <= lastVisibleString(); s++) {
            ui.font.setColor(g.installed[s] ? 0.8f : 0.45f, 0.8f, 0.75f, 1f);
            ui.font.draw(b, GuitarState.NAMES[s], sx + strumWidth() * 0.32f, y0 + stringY(s) + 10f);
        }
        if (!lastChord.isEmpty() || !lastNote.isEmpty()) {
            ui.font.setColor(1f, 0.92f, 0.4f, 1f);
            String s = lastChord.isEmpty() ? lastNote : lastChord;
            ui.font.draw(b, s, nx + nw * 0.5f - s.length() * 5f, y0 + h - 8f);
        }
        if (palmMute) {
            ui.font.setColor(1f, 0.6f, 0.6f, 1f);
            ui.font.draw(b, Lang.pick("tłumienie", "palm mute"), nx + nw * 0.5f, y0 + h - 10f);
        }
        ui.font.setColor(Color.WHITE);
        b.setColor(Color.WHITE);
    }
}
