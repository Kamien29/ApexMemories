package pl.apex.memories.save;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonWriter;

import pl.apex.memories.game.GameState;
import pl.apex.memories.npc.NpcRegistry;
import pl.apex.memories.npc.NpcState;
import pl.apex.memories.skills.Skill;

/** Zapis i odczyt stanu gry (JSON w pamięci aplikacji). Przed nadpisaniem robi kopię zapasową. */
public final class SaveManager {
    private static final String FILE = "apex-save.json";
    private static final String BACKUP = "apex-save.bak";

    private SaveManager() {
    }

    private static Json json() {
        Json j = new Json();
        j.setOutputType(JsonWriter.OutputType.json);
        j.setIgnoreUnknownFields(true);
        return j;
    }

    public static boolean exists() {
        return Gdx.files.local(FILE).exists();
    }

    public static boolean save(GameState s, float x, float z) {
        s.savedX = x;
        s.savedZ = z;
        s.hasPosition = true;
        return save(s);
    }

    public static boolean save(GameState s) {
        try {
            FileHandle f = Gdx.files.local(FILE);
            if (f.exists()) {
                f.copyTo(Gdx.files.local(BACKUP));
            }
            f.writeString(json().prettyPrint(s), false, "UTF-8");
            return true;
        } catch (Exception e) {
            Gdx.app.error("Apex", "Zapis nieudany", e);
            return false;
        }
    }

    /** Wczytuje zapis; przy błędzie próbuje kopii zapasowej; zwraca null, gdy nic nie ma. */
    public static GameState load() {
        GameState s = read(FILE);
        if (s == null) {
            s = read(BACKUP);
        }
        return s == null ? null : repair(s);
    }

    private static GameState read(String name) {
        try {
            FileHandle f = Gdx.files.local(name);
            if (!f.exists()) {
                return null;
            }
            return json().fromJson(GameState.class, f.readString("UTF-8"));
        } catch (Exception e) {
            Gdx.app.error("Apex", "Odczyt nieudany: " + name, e);
            return null;
        }
    }

    public static void delete() {
        Gdx.files.local(FILE).delete();
        Gdx.files.local(BACKUP).delete();
    }

    /** Uzupełnia dane, gdy zapis pochodzi ze starszej wersji (nowe umiejętności, nowe postacie). */
    private static GameState repair(GameState s) {
        if (s.skills == null || s.skills.length != Skill.values().length) {
            float[] fixed = new float[Skill.values().length];
            if (s.skills != null) {
                System.arraycopy(s.skills, 0, fixed, 0, Math.min(fixed.length, s.skills.length));
            }
            s.skills = fixed;
        }
        if (s.rig == null) {
            s.rig = new pl.apex.memories.gear.Rig();
        }
        if (s.rig.pedals == null) {
            s.rig.pedals = new java.util.ArrayList<pl.apex.memories.gear.Rig.Slot>();
        }
        if (s.ownedGear == null) {
            s.ownedGear = new java.util.ArrayList<String>();
        }
        // zapisy sprzed dodania sprzętu nie miały żadnego wzmacniacza i gitara milczała
        if (s.ownedGear.isEmpty() && (s.rig.ampId == null || s.rig.ampId.isEmpty())) {
            s.ownedGear.add("a_lider15");
            s.rig.ampId = "a_lider15";
        }
        // stare zapisy trzymały auto pod adresem, który wypadał w bryle wieżowca przy Królewskiej 1
        if (s.car != null && s.car.x > 6f && s.car.x < 30f && s.car.z > 6f && s.car.z < 21f) {
            s.car.x = 46f;
            s.car.z = 9.6f;
            s.car.heading = 0f;
        }
        if (s.spare == null) {
            s.spare = new java.util.ArrayList<pl.apex.memories.guitar.GuitarState>();
        }
        if (s.riffs == null) {
            s.riffs = new java.util.ArrayList<pl.apex.memories.guitar.Riff>();
        }
        if (s.guitar != null && (s.guitar.modelId == null || s.guitar.modelId.isEmpty())) {
            s.guitar.modelId = "g_stara";
        }
        int n = NpcRegistry.ALL.size();
        for (int i = 0; i < n; i++) {
            String id = NpcRegistry.ALL.get(i).id;
            NpcState st = s.npc(id);
            if (st == null) {
                st = new NpcState(id, NpcRegistry.ALL.get(i).startSkill, n);
                if (id.equals("mama") || id.equals("tata")) {
                    st.relation = 40f;
                }
                s.npcs.add(st);
            }
            if (st.bonds == null || st.bonds.length != n) {
                float[] b = new float[n];
                if (st.bonds != null) {
                    System.arraycopy(st.bonds, 0, b, 0, Math.min(n, st.bonds.length));
                }
                st.bonds = b;
            }
        }
        return s;
    }
}
