package pl.apex.memories.npc;

/** Zmienny stan postaci (zapisywany): relacje, motywacja, członkostwo w zespole. */
public class NpcState {
    public String id;
    /** Relacja z graczem −100..100. */
    public float relation;
    public float motivation = 60f;
    public float mood = 60f;
    public boolean met;
    public boolean inBand;
    /** Odeszła z zespołu / z gry. */
    public boolean left;
    public boolean ownBand;
    /** Umiejętność gry na swoim instrumencie 0–100. */
    public float skill;
    public int helpedDay = -1;
    public int taughtDay = -1;
    public int gaveDay = -1;
    /** Więzi z innymi postaciami (indeksy jak w NpcRegistry), −100..100. */
    public float[] bonds = new float[0];

    public NpcState() {
    }

    public NpcState(String id, float skill, int npcCount) {
        this.id = id;
        this.skill = skill;
        this.bonds = new float[npcCount];
    }
}
