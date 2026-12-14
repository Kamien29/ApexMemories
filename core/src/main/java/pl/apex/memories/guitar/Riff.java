package pl.apex.memories.guitar;

import java.util.ArrayList;

/**
 * Twoja własna muzyka: nagrany riff. To zapis tego, co faktycznie zagrałeś na gryfie —
 * każde zdarzenie ma czas w milisekundach, strunę, próg i rodzaj (szarpnięcie, hammer-on, pull-off, wyciszenie).
 */
public class Riff {
    public static final int PLUCK = 0;
    public static final int HAMMER = 1;
    public static final int PULL = 2;
    public static final int MUTE = 3;

    /** Jedno zdarzenie riffu. Pola publiczne, żeby dało się zapisać do JSON. */
    public static class Note {
        public int t;
        public int string;
        public int fret;
        public int type;

        public Note() {
        }

        public Note(int t, int string, int fret, int type) {
            this.t = t;
            this.string = string;
            this.fret = fret;
            this.type = type;
        }
    }

    public String name = "";
    public int bpm = 120;
    public ArrayList<Note> notes = new ArrayList<Note>();
    /** Policzona złożoność 0–100 (różnorodność nut, techniki, tempo). */
    public float complexity;

    public Riff() {
    }

    public int lengthMs() {
        return notes.isEmpty() ? 0 : notes.get(notes.size() - 1).t + 400;
    }

    /** Liczy złożoność: ile różnych nut, ile technik, jak gęsto. */
    public void computeComplexity() {
        if (notes.isEmpty()) {
            complexity = 0f;
            return;
        }
        boolean[] seen = new boolean[128];
        int distinct = 0;
        int techniques = 0;
        for (Note n : notes) {
            int m = Fretboard.midi(n.string, Math.max(0, n.fret));
            if (m >= 0 && m < 128 && !seen[m]) {
                seen[m] = true;
                distinct++;
            }
            if (n.type == HAMMER || n.type == PULL) {
                techniques++;
            }
        }
        float seconds = Math.max(1f, lengthMs() / 1000f);
        float density = notes.size() / seconds;
        complexity = Math.min(100f, distinct * 5.5f + techniques * 2.2f + Math.min(25f, density * 6f) + Math.min(12f, notes.size() * 0.4f));
    }
}
