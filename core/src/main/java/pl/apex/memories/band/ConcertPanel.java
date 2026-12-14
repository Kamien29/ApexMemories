package pl.apex.memories.band;

import java.util.ArrayList;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.economy.Money;
import pl.apex.memories.game.GameContext;
import pl.apex.memories.game.GameState;
import pl.apex.memories.guitar.GuitarSound;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.npc.NpcDef;
import pl.apex.memories.npc.NpcRegistry;
import pl.apex.memories.npc.NpcState;
import pl.apex.memories.skills.Skill;
import pl.apex.memories.ui.Panel;

/**
 * Koncert: wybierasz do trzech utworów, a w każdym masz osiem uderzeń w rytm (dotknij „UDERZ”, gdy znacznik
 * jest w zielonym polu). Wynik zależy od opanowania utworów, umiejętności składu, chemii i stanu gitary.
 */
public class ConcertPanel extends Panel {
    private static final int BEATS = 8;

    /** Znacznik biegnący tam i z powrotem. */
    private class RhythmBar extends Actor {
        float time;
        float speed = 1f;

        @Override
        public void act(float delta) {
            super.act(delta);
            time += delta * speed;
        }

        float position() {
            float p = time % 2f;
            return p < 1f ? p : 2f - p;
        }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            float x = getX();
            float y = getY();
            float w = getWidth();
            float h = getHeight();
            batch.setColor(0.2f, 0.2f, 0.25f, 1f);
            batch.draw(ctx.ui.white, x, y, w, h);
            batch.setColor(0.2f, 0.7f, 0.3f, 1f);
            batch.draw(ctx.ui.white, x + w * 0.4f, y, w * 0.2f, h);
            batch.setColor(1f, 1f, 1f, 1f);
            batch.draw(ctx.ui.white, x + w * position() - 4f, y - 4f, 8f, h + 8f);
        }
    }

    private final Booking booking;
    private final ArrayList<Song> pool = new ArrayList<Song>();
    private final ArrayList<Song> setlist = new ArrayList<Song>();
    private final ArrayList<Float> rhythm = new ArrayList<Float>();
    private final RhythmBar bar = new RhythmBar();
    private int phase; // 0 wybór, 1 gra, 2 wyniki
    private int songIndex;
    private int beat;
    private float songHits;
    private String result = "";

    public ConcertPanel(GameContext ctx, Booking booking) {
        super(ctx);
        this.booking = booking;
        for (Song s : ctx.state.band.songs) {
            if (s.proficiency >= 20f) {
                pool.add(s);
            }
        }
    }

    @Override
    public String title() {
        return Lang.pick("Koncert w Rockowisku", "Gig at Rockowisko");
    }

    @Override
    protected void build(Table t) {
        t.defaults().left().pad(4f);
        if (phase == 0) {
            buildSelect(t);
        } else if (phase == 1) {
            buildPlay(t);
        } else {
            t.add(ctx.ui.text(result)).width(width()).row();
        }
    }

    private void buildSelect(Table t) {
        t.add(ctx.ui.text(Lang.pick("Gaża: ", "Fee: ") + Money.fmt(booking.fee)
                + Lang.pick(". Wybierz do 3 utworów (muszą być opanowane w co najmniej 20%).", ". Pick up to 3 songs (mastered at 20% or more)."))).width(width()).row();
        if (pool.isEmpty()) {
            t.add(ctx.ui.text(Lang.pick("Nie masz utworów, które dałoby się zagrać na scenie.", "You have no songs ready for the stage."))).width(width()).row();
            return;
        }
        for (final Song s : pool) {
            final boolean on = setlist.contains(s);
            t.add(ctx.ui.btn((on ? "[x] " : "[ ] ") + s.title + " (" + Math.round(s.proficiency) + "%)", () -> {
                if (on) {
                    setlist.remove(s);
                } else if (setlist.size() < 3) {
                    setlist.add(s);
                }
                ctx.ui.refresh();
            })).row();
        }
        t.add(ctx.ui.btn(Lang.pick("Zaczynamy!", "Let's go!"), !setlist.isEmpty(), () -> {
            phase = 1;
            songIndex = 0;
            startSong();
            ctx.ui.refresh();
        })).padTop(10f).row();
    }

    private void startSong() {
        beat = 0;
        songHits = 0f;
        Song s = setlist.get(songIndex);
        bar.speed = 0.6f + s.bpm / 120f * 0.5f;
        bar.time = 0f;
        GuitarSound.playProgression(ctx, s.progression, s.bpm);
    }

    private void buildPlay(Table t) {
        Song s = setlist.get(songIndex);
        t.add(ctx.ui.line(Lang.pick("Utwór ", "Song ") + (songIndex + 1) + "/" + setlist.size() + ": " + s.title)).row();
        t.add(ctx.ui.line(Lang.pick("Uderzenia: ", "Beats: ") + beat + "/" + BEATS)).row();
        t.add(bar).width(width()).height(ctx.ui.u * 0.5f).padTop(ctx.ui.u * 0.3f).padBottom(ctx.ui.u * 0.3f).row();
        t.add(ctx.ui.btn("UDERZ!", this::hit)).width(width() * 0.6f).height(ctx.ui.u * 1.4f).center().row();
    }

    private void hit() {
        float acc = Math.max(0f, 1f - Math.abs(bar.position() - 0.5f) / 0.3f);
        songHits += acc;
        beat++;
        if (beat >= BEATS) {
            rhythm.add(songHits / BEATS);
            songIndex++;
            if (songIndex >= setlist.size()) {
                finish();
            } else {
                startSong();
            }
        }
        ctx.ui.refresh();
    }

    private void finish() {
        GameState s = ctx.state;
        // obecni członkowie
        ArrayList<NpcState> present = new ArrayList<NpcState>();
        StringBuilder absent = new StringBuilder();
        for (String id : s.band.members) {
            NpcState st = s.npc(id);
            NpcDef d = NpcRegistry.get(id);
            if (st.motivation >= 20f && ctx.rng.nextFloat() < 0.5f + d.reliability * 0.5f) {
                present.add(st);
            } else {
                absent.append(absent.length() > 0 ? ", " : "").append(d.name);
            }
        }
        float memberSkill = s.skill(Skill.GUITAR);
        for (NpcState st : present) {
            memberSkill += st.skill;
        }
        memberSkill /= (present.size() + 1);
        float rigQ = s.rig.quality();
        float gear = GuitarSound.soundScore(s.guitar) * (0.55f + 0.45f * rigQ);
        float total = 0f;
        float appeal = 0f;
        for (int i = 0; i < setlist.size(); i++) {
            Song song = setlist.get(i);
            float own = song.riffName == null || song.riffName.isEmpty() ? 0f : 0.05f;
            float perf = own + 0.30f * song.proficiency / 100f + 0.20f * memberSkill / 100f + 0.15f * gear
                    + 0.15f * s.band.chemistry / 100f + 0.20f * rhythm.get(i);
            total += perf;
            appeal += song.quality / 100f;
        }
        total /= setlist.size();
        appeal /= setlist.size();
        float rating = Math.max(0f, Math.min(1f, 0.7f * total + 0.3f * appeal + (ctx.rng.nextFloat() - 0.5f) * 0.06f));
        if (present.size() < s.band.members.size()) {
            rating *= 0.8f;
        }

        long pay = rating > 0.35f ? booking.fee : booking.fee / 2;
        int fameGain = Math.round((rating - 0.4f) * 30f);
        int fansGain = Math.max(0, Math.round(rating * 20f * (1f + s.fame / 40f)));
        s.money += pay;
        s.fame = Math.max(0, s.fame + fameGain);
        s.band.fans += fansGain;
        s.band.concerts++;
        booking.done = true;
        s.addSkill(Skill.GUITAR, 1.5f);
        s.energy = Math.max(0f, s.energy - 15f);
        s.mood = Math.min(100f, s.mood + (rating > 0.5f ? 12f : -4f));
        for (NpcState st : present) {
            st.skill = Math.min(100f, st.skill + 0.6f);
            st.motivation = Math.min(100f, st.motivation + (rating > 0.5f ? 8f : -3f));
        }
        ctx.advance(150);

        StringBuilder sb = new StringBuilder();
        String crowd = rating < 0.35f ? Lang.pick("Publiczność wygwizdała was po drugim kawałku.", "The crowd booed you off after the second song.")
                : rating < 0.55f ? Lang.pick("Chłodne przyjęcie, parę klaśnięć.", "A lukewarm reception, a bit of clapping.")
                : rating < 0.75f ? Lang.pick("Dobry koncert! Ludzie bawili się i prosili o bis.", "A good gig! People danced and asked for an encore.")
                : Lang.pick("Szalony koncert! Klub śpiewał razem z wami.", "A wild gig! The whole club sang along.");
        sb.append(crowd).append("\n\n");
        sb.append(Lang.pick("Ocena: ", "Rating: ")).append(Math.round(rating * 100)).append("/100\n");
        sb.append(Lang.pick("Gaża: ", "Fee: ")).append(Money.fmt(pay)).append("\n");
        sb.append(Lang.pick("Sława: ", "Fame: ")).append(fameGain >= 0 ? "+" : "").append(fameGain)
                .append(Lang.pick("  nowi fani: ", "  new fans: ")).append(fansGain).append("\n");
        if (gear < 0.45f) {
            sb.append(Lang.pick("\nBrzmienie było fatalne: rozstrojenie, szumy, brzęki. Zadbaj o gitarę i o sprzęt.",
                    "\nThe sound was awful: out of tune, hum, buzz. Look after the guitar and the rig."));
        }
        if (rigQ < 0.2f) {
            sb.append(Lang.pick("\nGrałeś przez cudzy, pożyczony wzmacniacz. Własny piec zrobiłby różnicę.",
                    "\nYou played through a borrowed amp. Your own rig would make a difference."));
        } else if (rigQ > 0.75f) {
            sb.append(Lang.pick("\nSprzęt brzmiał jak trzeba — słychać było każdą nutę.",
                    "\nThe rig sounded right — every note came through."));
        }
        if (absent.length() > 0) {
            sb.append(Lang.pick("\nNie zjawili się: ", "\nNo-shows: ")).append(absent);
        }
        result = sb.toString();
        phase = 2;
    }
}
