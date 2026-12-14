package pl.apex.memories.band;

import java.util.ArrayList;

/** Zespół gracza (gracz jest gitarzystą, członkowie to znajomi z NPC). */
public class Band {
    public String name = "";
    public ArrayList<String> members = new ArrayList<String>();
    public ArrayList<Song> songs = new ArrayList<Song>();
    public ArrayList<Booking> gigs = new ArrayList<Booking>();
    public float chemistry = 30f;
    public int concerts;
    public int fans;
    public int lastRehearsalDay = -99;

    public boolean has(String npcId) {
        return members.contains(npcId);
    }

    public Booking bookingOn(int day) {
        for (Booking b : gigs) {
            if (b.day == day && !b.done && !b.missed) {
                return b;
            }
        }
        return null;
    }
}
