package pl.apex.memories.npc;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import pl.apex.memories.band.Genre;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.world.AreaId;

/** Stała definicja postaci: kim jest, jaki ma charakter, gust muzyczny i harmonogram dnia. */
public class NpcDef {
    public enum Role { MECHANIC, WELDER, CARPENTER, LUTHIER, SHOPKEEPER, CLUB_OWNER, JUNK, BASS, DRUMS, VOCALS, MOTHER, FATHER, NEIGHBOR }

    public static final int ALL_DAYS = 127;
    public static final int MON_SAT = 63;
    public static final int MON_FRI = 31;

    public static class Shift {
        public final int from;
        public final int to;
        public final AreaId area;
        public final int daysMask;

        Shift(int from, int to, AreaId area, int daysMask) {
            this.from = from;
            this.to = to;
            this.area = area;
            this.daysMask = daysMask;
        }
    }

    public final String id;
    public final String name;
    public final Role role;
    private final String jobPl;
    private final String jobEn;
    public final int shirt;
    /** Cechy 0–1: porywczość, niezawodność, ego, towarzyskość. */
    public float temperament = 0.4f;
    public float reliability = 0.7f;
    public float ego = 0.4f;
    public float sociability = 0.5f;
    public float startSkill = 0f;
    public final List<Genre> taste = new ArrayList<Genre>();
    public final List<Shift> shifts = new ArrayList<Shift>();

    public NpcDef(String id, String name, Role role, String jobPl, String jobEn, int shirt) {
        this.id = id;
        this.name = name;
        this.role = role;
        this.jobPl = jobPl;
        this.jobEn = jobEn;
        this.shirt = shirt;
    }

    public NpcDef traits(float temperament, float reliability, float ego, float sociability) {
        this.temperament = temperament;
        this.reliability = reliability;
        this.ego = ego;
        this.sociability = sociability;
        return this;
    }

    public NpcDef skill(float s) {
        this.startSkill = s;
        return this;
    }

    public NpcDef taste(Genre... g) {
        taste.addAll(Arrays.asList(g));
        return this;
    }

    public NpcDef shift(int from, int to, AreaId area, int daysMask) {
        shifts.add(new Shift(from, to, area, daysMask));
        return this;
    }

    public String job() {
        return Lang.pick(jobPl, jobEn);
    }

    public boolean isBandRole() {
        return role == Role.BASS || role == Role.DRUMS || role == Role.VOCALS;
    }

    public String instrument() {
        switch (role) {
            case BASS:
                return Lang.pick("gitara basowa", "bass guitar");
            case DRUMS:
                return Lang.pick("perkusja", "drums");
            case VOCALS:
                return Lang.pick("wokal", "vocals");
            default:
                return "";
        }
    }

    /** Gdzie postać jest o danej porze (null = poza miejscami, do których można wejść). */
    public AreaId areaAt(int weekday, int hour) {
        for (Shift s : shifts) {
            if (hour >= s.from && hour < s.to && (s.daysMask & (1 << weekday)) != 0) {
                return s.area;
            }
        }
        return null;
    }
}
