package pl.apex.memories.guitar;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;

/**
 * Zapis nagranego riffu do prawdziwego pliku MIDI (Standard MIDI File, format 0) i do tabulatury
 * tekstowej. To, co zagrałeś na gryfie, da się potem otworzyć w dowolnym programie muzycznym.
 */
public final class MidiExport {
    private static final int TPQ = 480;

    private MidiExport() {
    }

    private static final class Ev {
        final int tick;
        final int status;
        final int d1;
        final int d2;
        final int order;

        Ev(int tick, int status, int d1, int d2, int order) {
            this.tick = tick;
            this.status = status;
            this.d1 = d1;
            this.d2 = d2;
            this.order = order;
        }
    }

    private static void varLen(ByteArrayOutputStream o, int value) {
        int buffer = value & 0x7F;
        while ((value >>= 7) > 0) {
            buffer <<= 8;
            buffer |= 0x80;
            buffer += (value & 0x7F);
        }
        while (true) {
            o.write(buffer & 0xFF);
            if ((buffer & 0x80) != 0) {
                buffer >>= 8;
            } else {
                break;
            }
        }
    }

    private static void be32(ByteArrayOutputStream o, int v) {
        o.write((v >> 24) & 0xFF);
        o.write((v >> 16) & 0xFF);
        o.write((v >> 8) & 0xFF);
        o.write(v & 0xFF);
    }

    private static void be16(ByteArrayOutputStream o, int v) {
        o.write((v >> 8) & 0xFF);
        o.write(v & 0xFF);
    }

    private static void text(ByteArrayOutputStream o, String s) {
        byte[] b = s.getBytes();
        varLen(o, b.length);
        o.write(b, 0, b.length);
    }

    /** Buduje zawartość pliku .mid z riffu. */
    public static byte[] toMidi(Riff riff) {
        int bpm = riff.bpm > 0 ? riff.bpm : 100;
        ArrayList<Ev> events = new ArrayList<Ev>();
        int[] soundingNote = new int[6];
        int[] soundingTick = new int[6];
        for (int i = 0; i < 6; i++) {
            soundingNote[i] = -1;
        }
        int order = 0;
        int lastTick = 0;
        for (Riff.Note n : riff.notes) {
            int tick = Math.round(n.t * bpm * TPQ / 60000f);
            lastTick = Math.max(lastTick, tick);
            int s = Math.max(0, Math.min(5, n.string));
            int note = Fretboard.midi(s, Math.max(0, n.fret));
            if (soundingNote[s] >= 0) {
                events.add(new Ev(Math.max(tick, soundingTick[s] + 1), 0x80, soundingNote[s], 64, order++));
                soundingNote[s] = -1;
            }
            if (n.type == Riff.MUTE) {
                continue;
            }
            int vel = n.type == Riff.PLUCK ? 100 : 72;
            events.add(new Ev(tick, 0x90, note, vel, order++));
            soundingNote[s] = note;
            soundingTick[s] = tick;
        }
        int endTick = lastTick + TPQ;
        for (int s = 0; s < 6; s++) {
            if (soundingNote[s] >= 0) {
                events.add(new Ev(endTick, 0x80, soundingNote[s], 64, order++));
            }
        }
        Collections.sort(events, new Comparator<Ev>() {
            @Override
            public int compare(Ev a, Ev b) {
                if (a.tick != b.tick) {
                    return a.tick - b.tick;
                }
                return a.order - b.order;
            }
        });

        ByteArrayOutputStream track = new ByteArrayOutputStream();
        // nazwa utworu
        varLen(track, 0);
        track.write(0xFF);
        track.write(0x03);
        text(track, riff.name == null || riff.name.isEmpty() ? "Apex riff" : riff.name);
        // tempo
        int usPerQuarter = Math.round(60000000f / bpm);
        varLen(track, 0);
        track.write(0xFF);
        track.write(0x51);
        track.write(0x03);
        track.write((usPerQuarter >> 16) & 0xFF);
        track.write((usPerQuarter >> 8) & 0xFF);
        track.write(usPerQuarter & 0xFF);
        // brzmienie: gitara elektryczna
        varLen(track, 0);
        track.write(0xC0);
        track.write(27);

        int prev = 0;
        for (Ev e : events) {
            varLen(track, Math.max(0, e.tick - prev));
            prev = e.tick;
            track.write(e.status);
            track.write(e.d1 & 0x7F);
            track.write(e.d2 & 0x7F);
        }
        varLen(track, 0);
        track.write(0xFF);
        track.write(0x2F);
        track.write(0x00);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write('M');
        out.write('T');
        out.write('h');
        out.write('d');
        be32(out, 6);
        be16(out, 0);
        be16(out, 1);
        be16(out, TPQ);
        out.write('M');
        out.write('T');
        out.write('r');
        out.write('k');
        byte[] tb = track.toByteArray();
        be32(out, tb.length);
        out.write(tb, 0, tb.length);
        return out.toByteArray();
    }

    /** Tabulatura tekstowa — to samo nagranie, ale czytelne dla człowieka. */
    public static String toTab(Riff riff) {
        StringBuilder sb = new StringBuilder();
        sb.append(riff.name).append("   ").append(riff.bpm).append(" BPM   ")
                .append(String.format("%.1f s", riff.lengthMs() / 1000f)).append("\n\n");
        StringBuilder[] lines = new StringBuilder[6];
        for (int i = 0; i < 6; i++) {
            lines[i] = new StringBuilder(GuitarState.NAMES[5 - i] + "|");
        }
        int step = Math.max(60, Math.round(60000f / Math.max(40, riff.bpm) / 4f));
        int end = riff.lengthMs();
        for (int t = 0; t <= end; t += step) {
            String[] cell = {"-", "-", "-", "-", "-", "-"};
            for (Riff.Note n : riff.notes) {
                if (n.t >= t && n.t < t + step && n.string >= 0 && n.string < 6) {
                    String v = String.valueOf(Math.max(0, n.fret));
                    if (n.type == Riff.HAMMER) {
                        v = "h" + v;
                    } else if (n.type == Riff.PULL) {
                        v = "p" + v;
                    }
                    cell[5 - n.string] = v;
                }
            }
            int width = 1;
            for (String c : cell) {
                width = Math.max(width, c.length());
            }
            for (int i = 0; i < 6; i++) {
                lines[i].append(cell[i]);
                for (int k = cell[i].length(); k < width; k++) {
                    lines[i].append('-');
                }
                lines[i].append('-');
            }
        }
        for (int i = 0; i < 6; i++) {
            sb.append(lines[i]).append("|\n");
        }
        sb.append("\nh = hammer-on, p = pull-off\n");
        return sb.toString();
    }

    /** Zapisuje .mid i .txt; zwraca ścieżkę, pod którą faktycznie wylądowały. */
    public static String save(Riff riff) {
        String safe = riff.name == null ? "riff" : riff.name.replaceAll("[^A-Za-z0-9ąćęłńóśźżĄĆĘŁŃÓŚŹŻ _-]", "");
        if (safe.trim().isEmpty()) {
            safe = "riff";
        }
        byte[] midi = toMidi(riff);
        String tab = toTab(riff);
        FileHandle dir = null;
        try {
            if (Gdx.files.isExternalStorageAvailable()) {
                FileHandle ext = Gdx.files.external("ApexWspomnienia");
                ext.mkdirs();
                if (ext.exists()) {
                    dir = ext;
                }
            }
        } catch (Exception ignored) {
            dir = null;
        }
        if (dir == null) {
            dir = Gdx.files.local("nagrania");
            dir.mkdirs();
        }
        FileHandle mid = dir.child(safe + ".mid");
        mid.writeBytes(midi, false);
        dir.child(safe + ".txt").writeString(tab, false, "UTF-8");
        return mid.path();
    }
}
