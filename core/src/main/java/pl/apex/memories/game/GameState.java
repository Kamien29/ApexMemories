package pl.apex.memories.game;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;

import pl.apex.memories.band.Band;
import pl.apex.memories.gear.Rig;
import pl.apex.memories.guitar.GuitarState;
import pl.apex.memories.guitar.Riff;
import pl.apex.memories.inventory.Inventory;
import pl.apex.memories.inventory.ItemStack;
import pl.apex.memories.inventory.ItemType;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.npc.NpcRegistry;
import pl.apex.memories.npc.NpcState;
import pl.apex.memories.skills.Skill;
import pl.apex.memories.vehicles.CarState;

/** Cały zapisywany stan rozgrywki. Same publiczne pola i tablice, żeby dało się go zapisać do JSON. */
public class GameState {
    /** Dzień 0 = poniedziałek, 4 marca 2002. */
    public int day = 0;
    public int minute = 8 * 60 + 30;
    /** Aktywny wyścig uliczny (stan zapisywany, żeby pauza nie kasowała zawodów). */
    public boolean streetRaceActive;
    public int streetRaceCheckpoint;
    public float streetRaceElapsed;
    public float streetRaceOpponentTime;
    public boolean streetRaceHasStarted;
    public int streetRaceWins;
    public int streetRaceLosses;
    public long money = 35000;
    public float hunger = 70f;
    public float energy = 85f;
    public float health = 100f;
    public float mood = 60f;
    public int fame = 0;
    /** Poziom zainteresowania policji kradzieżami gracza (0–1), zapisywany między sesjami. */
    public float crimeSuspicion;
    /** Łączna liczba udanych prób kradzieży. */
    public int crimesCommitted;
    /** Ile razy gracz został zatrzymany. */
    public int arrests;
    public float[] skills = new float[Skill.values().length];
    public Inventory inventory = new Inventory(25f, 14);
    public Inventory storage = new Inventory(10000f, 300);
    public GuitarState guitar = new GuitarState();
    /** Gitary, których teraz nie trzymasz. */
    public ArrayList<GuitarState> spare = new ArrayList<GuitarState>();
    /** Sprzęt, który masz w domu (id z katalogu gear/Gear). */
    public ArrayList<String> ownedGear = new ArrayList<String>();
    public Rig rig = new Rig();
    public CarState car = new CarState();
    public Band band = new Band();
    public ArrayList<NpcState> npcs = new ArrayList<NpcState>();
    public ArrayList<PartOrder> orders = new ArrayList<PartOrder>();
    public ArrayList<String> flags = new ArrayList<String>();
    /** Wykonane zadania (id). */
    public ArrayList<String> quests = new ArrayList<String>();
    /** Nagrane riffy — twoja własna muzyka. */
    public ArrayList<Riff> riffs = new ArrayList<Riff>();
    /** Gryf dla leworęcznych. */
    public boolean leftHanded;
    /** Gryf przy górnej krawędzi ekranu (tak trzyma się telefon jak gryf). */
    public boolean boardTop = true;
    /** Ile strun widać naraz na gryfie (3–6) i od której — rozmiar pola pod palec. */
    public int boardStrings = 6;
    public int boardFirstString;
    /** Czułość podciągania strun. */
    public float bendScale = 1.1f;
    /** Pasek sterowania schowany: gryf dostaje cały ekran. */
    public boolean boardBarHidden;
    /** Nawigacja: dokąd prowadzi strzałka na mapie. */
    public boolean navActive;
    public float navX;
    public float navZ;
    public String navName = "";
    /** Czynsz opłacony do tego dnia (wyłącznie). */
    public int rentPaidUntil = 30;
    /** Ostatnia zapisana pozycja gracza w świecie. */
    public float savedX;
    public float savedZ;
    public boolean hasPosition;

    public GameState() {
        skills[Skill.GUITAR.ordinal()] = 8f;
        skills[Skill.SOCIAL.ordinal()] = 20f;
        skills[Skill.MECHANICS.ordinal()] = 12f;
        skills[Skill.ELECTRONICS.ordinal()] = 10f;
        skills[Skill.LUTHIERY.ordinal()] = 5f;
        skills[Skill.CARPENTRY.ordinal()] = 5f;
        skills[Skill.SONGWRITING.ordinal()] = 5f;
        inventory.add(ItemType.SCREWDRIVERS, 1, 1f);
        inventory.add(ItemType.STRINGS_SET, 1, 1f);
        storage.add(ItemType.DAD_TOOLBOX, 1, 1f);
        // w kącie pokoju stoi stary combo po kuzynie — nie jest dobry, ale gitarę w końcu słychać
        ownedGear.add("a_lider15");
        rig.ampId = "a_lider15";
        inventory.add(ItemType.BREAD, 1, 1f);
        inventory.add(ItemType.SOUP, 2, 1f);
        NpcRegistry.fill(npcs);
    }

    // czas

    public int hour() {
        return minute / 60;
    }

    public int weekday() {
        return day % 7;
    }

    public String clockText() {
        int m = minute % 60;
        return hour() + ":" + (m < 10 ? "0" : "") + m;
    }

    public String dateText() {
        return dateText(day);
    }

    public String dateText(int d) {
        String[] pl = {"pon.", "wt.", "śr.", "czw.", "pt.", "sob.", "niedz."};
        String[] en = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
        Calendar c = new GregorianCalendar(2002, Calendar.SEPTEMBER, 23);
        c.add(Calendar.DAY_OF_MONTH, d);
        String date = c.get(Calendar.DAY_OF_MONTH) + "." + (c.get(Calendar.MONTH) + 1) + ".2002";
        int wd = d % 7;
        return Lang.pick(pl[wd], en[wd]) + " " + date;
    }

    /** 0–1: jesienny grading obrazu; wiosna/lato są neutralniejsze. */
    public float autumnTone() {
        Calendar c = new GregorianCalendar(2002, Calendar.SEPTEMBER, 23);
        c.add(Calendar.DAY_OF_MONTH, day);
        int month = c.get(Calendar.MONTH);
        if (month >= Calendar.SEPTEMBER && month <= Calendar.NOVEMBER) return 1f;
        if (month == Calendar.DECEMBER || month == Calendar.MARCH) return 0.25f;
        return 0.08f;
    }

    public void tickNeeds(int min) {
        hunger = Math.max(0f, hunger - 0.09f * min);
        energy = Math.max(0f, energy - 0.06f * min);
        if (hunger <= 0f) {
            health = Math.max(0f, health - 0.04f * min);
        } else if (health < 100f && hunger > 40f && energy > 30f) {
            health = Math.min(100f, health + 0.01f * min);
        }
    }

    // umiejętności

    public float skill(Skill s) {
        return skills[s.ordinal()];
    }

    public void addSkill(Skill s, float amount) {
        skills[s.ordinal()] = Math.min(100f, skills[s.ordinal()] + amount);
    }

    // flagi i postacie

    public boolean flag(String f) {
        return flags.contains(f);
    }

    public void setFlag(String f) {
        if (!flags.contains(f)) {
            flags.add(f);
        }
    }

    /** Zamienia trzymaną gitarę na jedną z zapasowych. */
    public void switchGuitar(int spareIndex) {
        if (spareIndex < 0 || spareIndex >= spare.size()) {
            return;
        }
        GuitarState now = guitar;
        guitar = spare.get(spareIndex);
        spare.set(spareIndex, now);
    }

    public boolean hasGear(String id) {
        return ownedGear.contains(id);
    }

    public NpcState npc(String id) {
        for (NpcState s : npcs) {
            if (s.id.equals(id)) {
                return s;
            }
        }
        return null;
    }

    // pieniądze

    public boolean pay(long grosze) {
        if (money < grosze) {
            return false;
        }
        money -= grosze;
        return true;
    }

    // przedmioty w plecaku i w domowym schowku

    public ItemStack findAny(ItemType t) {
        ItemStack a = inventory.find(t);
        ItemStack b = storage.find(t);
        if (a == null) {
            return b;
        }
        return b != null && b.quality > a.quality ? b : a;
    }

    public void useAny(ItemType t, float amount) {
        if (inventory.has(t)) {
            inventory.use(t, amount);
        } else {
            storage.use(t, amount);
        }
    }

    public boolean takeAny(ItemType t, int n) {
        int have = inventory.count(t) + storage.count(t);
        if (have < n) {
            return false;
        }
        for (int i = 0; i < n; i++) {
            ItemStack s = inventory.find(t);
            if (s != null) {
                inventory.removeOne(s);
            } else {
                storage.removeOne(storage.find(t));
            }
        }
        return true;
    }
}
