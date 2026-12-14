package pl.apex.memories.quest;

import java.util.ArrayList;

import pl.apex.memories.band.Song;
import pl.apex.memories.economy.Money;
import pl.apex.memories.game.GameContext;
import pl.apex.memories.game.GameState;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.vehicles.CarPart;

/** Zadania prowadzące od starej gitary do legendy Michałowa. Sprawdzane co kilka sekund. */
public final class QuestSystem {
    public static final ArrayList<Quest> ALL = new ArrayList<Quest>();

    static {
        ALL.add(new Quest("strings", "Pierwsze struny", "First strings",
                "Kup komplet strun i załóż wszystkie sześć na gitarze (stół roboczy w twoim pokoju).",
                "Buy a set of strings and fit all six on the guitar (workbench in your room).",
                null, 0, 0, c -> c.state.guitar.installedCount() == 6));
        ALL.add(new Quest("tune", "Czysty strój", "In tune",
                "Dostrój wszystkie struny na słuch albo stroikiem elektronicznym.",
                "Tune all strings by ear or with an electronic tuner.",
                "strings", 0, 0, c -> {
                    for (int i = 0; i < 6; i++) {
                        if (!c.state.guitar.installed[i] || Math.abs(c.state.guitar.cents[i]) > 12f) {
                            return false;
                        }
                    }
                    return true;
                }));
        ALL.add(new Quest("household", "Dorosłość", "Growing up",
                "Daj mamie wkład do domowego budżetu (100 zł).",
                "Give mum your share of the household budget (100 zł).",
                null, 0, 0, c -> c.state.rentPaidUntil > 30));
        ALL.add(new Quest("brakes", "Hamulce przede wszystkim", "Brakes first",
                "Napraw hamulce w polonezie tak, żeby miały co najmniej 70% sprawności.",
                "Repair the Polonez brakes to at least 70% efficiency.",
                null, 5000, 0, c -> c.state.car.eff(CarPart.BRAKES) >= 0.7f));
        ALL.add(new Quest("mechanic", "Zaprzyjaźniony mechanik", "A mechanic friend",
                "Zaprzyjaźnij się ze Zdzisławem z warsztatu (relacja 40+).",
                "Befriend Zdzisław at the garage (relationship 40+).",
                null, 0, 0, c -> c.state.npc("zdzislaw").relation >= 40f));
        ALL.add(new Quest("luthier", "Warsztat lutnika", "The luthier's bench",
                "Zdobądź zaufanie pana Stefana tak, żeby pozwolił ci pracować w swoim warsztacie.",
                "Earn Stefan's trust so he lets you work in his workshop.",
                null, 0, 0, c -> c.state.flag("access:stefan")));
        ALL.add(new Quest("chords", "Pierwsze chwyty", "First chords",
                "Zagraj serię chwytów na gryfie (stół roboczy → GRAJ NA GITARZE → CHWYTY) i dobij do 40 w grze na gitarze.",
                "Play a chord round on the fretboard (workbench → PLAY THE GUITAR → CHORDS) and reach guitar skill 40.",
                "tune", 0, 0, c -> c.state.skill(pl.apex.memories.skills.Skill.GUITAR) >= 40f));
        ALL.add(new Quest("riff", "Własny riff", "Your own riff",
                "Nagraj własny riff na gryfie (tryb NAGRYWANIE) i zbuduj z niego utwór przy biurku.",
                "Record your own riff on the fretboard (RECORD mode) and build a song from it at the desk.",
                "chords", 8000, 2, c -> {
                    for (Song s : c.state.band.songs) {
                        if (s.riffName != null && !s.riffName.isEmpty()) {
                            return true;
                        }
                    }
                    return false;
                }));
        ALL.add(new Quest("setup", "Ustawiona gitara", "A set-up guitar",
                "Doprowadź gitarę do stanu, w którym naprawdę dobrze brzmi (ocena brzmienia powyżej 70%).",
                "Get the guitar to actually sound good (sound score above 70%).",
                "strings", 6000, 1, c -> pl.apex.memories.guitar.GuitarSound.soundScore(c.state.guitar) > 0.7f));
        ALL.add(new Quest("amp", "Własny piec", "Your own amp",
                "Kup wzmacniacz w Rock-Polu, zawieź go do domu i rozpakuj w kącie ze sprzętem.",
                "Buy an amp at Rock-Pol, take it home and unpack it in the gear corner.",
                "strings", 0, 0, c -> !c.state.rig.ampId.isEmpty()));
        ALL.add(new Quest("pedals", "Deska z kostkami", "A pedalboard",
                "Postaw na podłodze co najmniej dwie kostki i włącz je.",
                "Put at least two pedals on the floor and switch them on.",
                "amp", 4000, 0, c -> {
                    int on = 0;
                    for (pl.apex.memories.gear.Rig.Slot s : c.state.rig.pedals) {
                        if (s.on) {
                            on++;
                        }
                    }
                    return on >= 2;
                }));
        ALL.add(new Quest("rig", "Brzmienie", "A sound of your own",
                "Zbuduj tor sygnału klasy co najmniej 60% (wzmacniacz, kolumna, przedwzmacniacz).",
                "Build a signal chain of at least 60% class (amp, cabinet, preamp).",
                "pedals", 20000, 2, c -> c.state.rig.quality() >= 0.6f));
        ALL.add(new Quest("guitar2", "Druga gitara", "A second guitar",
                "Kup porządniejszą gitarę i weź ją do ręki.",
                "Buy a better guitar and pick it up.",
                "amp", 0, 1, c -> !"g_stara".equals(c.state.guitar.modelId)));
        ALL.add(new Quest("band", "Skład", "A line-up",
                "Zbierz zespół: co najmniej trzy osoby poza tobą (bas, perkusja, wokal).",
                "Form a band: at least three people besides you (bass, drums, vocals).",
                null, 0, 0, c -> c.state.band.members.size() >= 3));
        ALL.add(new Quest("song", "Pierwszy utwór", "A first song",
                "Napisz własny utwór przy biurku w swoim pokoju.",
                "Write your own song at the desk in your room.",
                null, 0, 0, c -> c.state.band.songs.size() >= 1));
        ALL.add(new Quest("mastered", "Opanowany kawałek", "A tight song",
                "Wyćwicz z zespołem jeden utwór do 60% opanowania.",
                "Rehearse one song with the band up to 60% mastery.",
                "song", 0, 0, c -> {
                    for (Song s : c.state.band.songs) {
                        if (s.proficiency >= 60f) {
                            return true;
                        }
                    }
                    return false;
                }));
        ALL.add(new Quest("gig", "Pierwszy koncert", "First gig",
                "Zarezerwuj termin u Janusza i zagraj koncert w klubie Rockowisko.",
                "Book a date with Janusz and play a gig at Rockowisko.",
                "mastered", 10000, 3, c -> c.state.band.concerts >= 1));
        ALL.add(new Quest("fame25", "Lokalna nadzieja", "Local hope",
                "Osiągnij sławę 25.", "Reach fame 25.",
                "gig", 15000, 0, c -> c.state.fame >= 25));
        ALL.add(new Quest("fame60", "Radomskie granie", "Radom's sound",
                "Osiągnij sławę 60.", "Reach fame 60.",
                "fame25", 40000, 0, c -> c.state.fame >= 60));
        ALL.add(new Quest("fame100", "Legenda Michałowa", "Legend of Michałów",
                "Osiągnij sławę 100: o twoim zespole mówi całe miasto.", "Reach fame 100: the whole town talks about your band.",
                "fame60", 100000, 0, c -> c.state.fame >= 100));
    }

    private QuestSystem() {
    }

    public static boolean done(GameState s, String id) {
        return s.quests.contains(id);
    }

    public static String rank(int fame) {
        if (fame >= 100) {
            return Lang.pick("Legenda Michałowa", "Legend of Michałów");
        }
        if (fame >= 60) {
            return Lang.pick("Radomski zespół", "Radom band");
        }
        if (fame >= 25) {
            return Lang.pick("Lokalna nadzieja", "Local hope");
        }
        if (fame >= 10) {
            return Lang.pick("Chłopak z gitarą", "The guy with a guitar");
        }
        return Lang.pick("Nikt (jeszcze)", "Nobody (yet)");
    }

    public static void tick(GameContext ctx) {
        GameState s = ctx.state;
        for (Quest q : ALL) {
            if (done(s, q.id) || (q.prereq != null && !done(s, q.prereq))) {
                continue;
            }
            if (q.check.done(ctx)) {
                s.quests.add(q.id);
                s.money += q.rewardMoney;
                s.fame += q.rewardFame;
                ctx.toast(Lang.pick("Zadanie wykonane: ", "Quest complete: ") + q.title()
                        + (q.rewardMoney > 0 ? "  +" + Money.fmt(q.rewardMoney) : ""));
                if ("fame100".equals(q.id)) {
                    ctx.toast(Lang.pick("Radom nie zapomni tego zespołu. Gratulacje: to koniec fabuły, ale grać możesz dalej.",
                            "Radom will not forget this band. Congratulations: the story is complete, but you can keep playing."));
                }
            }
        }
    }
}
