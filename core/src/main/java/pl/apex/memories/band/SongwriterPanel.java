package pl.apex.memories.band;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.guitar.GuitarSound;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.skills.Skill;
import pl.apex.memories.ui.Panel;

/** Pisanie utworów: wybierasz gatunek, tempo i przebieg akordów; jakość zależy od umiejętności. */
public class SongwriterPanel extends Panel {
    private static final String[] WORDS_PL = {"Beton", "Deszcz", "Blok", "Kaseta", "Neon", "Asfalt", "Cisza", "Noc", "Rdza", "Radio", "Dym", "Echo"};
    private static final String[] WORDS_EN = {"Concrete", "Rain", "Block", "Cassette", "Neon", "Asphalt", "Silence", "Night", "Rust", "Radio", "Smoke", "Echo"};

    private int genre;
    private int prog;
    private int bpm = 120;
    private String message = "";

    public SongwriterPanel(GameContext ctx) {
        super(ctx);
    }

    @Override
    public String title() {
        return Lang.pick("Biurko: pisanie piosenek", "Desk: songwriting");
    }

    @Override
    protected void build(Table t) {
        final Genre g = Genre.values()[genre];
        t.defaults().left().pad(4f);
        if (!message.isEmpty()) {
            t.add(ctx.ui.colored("> " + message, Color.YELLOW)).width(width()).row();
        }
        t.add(ctx.ui.line(Lang.pick("Gatunek: ", "Genre: ") + g.label())).row();
        t.add(ctx.ui.btn(Lang.pick("Zmień gatunek", "Change genre"), () -> {
            genre = (genre + 1) % Genre.values().length;
            prog = 0;
            ctx.ui.refresh();
        })).row();
        t.add(ctx.ui.line(Lang.pick("Akordy: ", "Chords: ") + g.progressions[prog % g.progressions.length])).row();
        t.add(ctx.ui.btn(Lang.pick("Inny przebieg", "Another progression"), () -> {
            prog = (prog + 1) % g.progressions.length;
            ctx.ui.refresh();
        })).row();
        Table tempo = new Table();
        tempo.defaults().pad(3f);
        tempo.add(ctx.ui.line("BPM " + bpm));
        tempo.add(ctx.ui.btn("-10", () -> {
            bpm = Math.max(60, bpm - 10);
            ctx.ui.refresh();
        }));
        tempo.add(ctx.ui.btn("+10", () -> {
            bpm = Math.min(220, bpm + 10);
            ctx.ui.refresh();
        }));
        t.add(tempo).row();
        t.add(ctx.ui.btn(Lang.pick("Posłuchaj", "Listen"), () -> {
            if (ctx.state.guitar.installedCount() < 1) {
                message = Lang.pick("Gitara nie ma strun.", "The guitar has no strings.");
                ctx.ui.refresh();
            } else {
                GuitarSound.playProgression(ctx, g.progressions[prog % g.progressions.length], bpm);
            }
        })).row();
        t.add(ctx.ui.btn(Lang.pick("Skomponuj utwór (2 h)", "Compose a song (2 h)"), this::compose)).padTop(10f).row();

        if (!ctx.state.riffs.isEmpty()) {
            t.add(ctx.ui.line(Lang.pick("— Z własnych riffów (lepsze utwory) —", "— From your own riffs (better songs) —"))).padTop(10f).row();
            for (final pl.apex.memories.guitar.Riff r : ctx.state.riffs) {
                t.add(ctx.ui.btn(Lang.pick("Zbuduj utwór na riffie „", "Build a song on riff \"") + r.name
                        + Lang.pick("” (złożoność ", "\" (complexity ") + Math.round(r.complexity) + ")", () -> composeFromRiff(r))).row();
            }
        } else {
            t.add(ctx.ui.text(Lang.pick("Nagraj riff na gryfie (stół roboczy → GRAJ NA GITARZE → NAGRYWANIE), a zrobisz z niego mocniejszy utwór.",
                    "Record a riff on the fretboard (workbench → PLAY THE GUITAR → RECORD) to build a stronger song from it."))).width(width()).padTop(8f).row();
        }

        t.add(ctx.ui.line(Lang.pick("Twoje utwory: ", "Your songs: ") + ctx.state.band.songs.size())).padTop(10f).row();
        for (Song s : ctx.state.band.songs) {
            t.add(ctx.ui.line("- " + s.title + " (" + s.genre.label() + ", " + s.bpm + " BPM)  "
                    + Lang.pick("jakość ", "quality ") + Math.round(s.quality) + Lang.pick(", opanowanie ", ", mastery ") + Math.round(s.proficiency) + "%")).row();
        }
    }

    private void composeFromRiff(pl.apex.memories.guitar.Riff r) {
        Genre g = Genre.values()[genre];
        Song s = new Song();
        s.genre = g;
        s.bpm = r.bpm > 0 ? r.bpm : bpm;
        s.progression = g.progressions[prog % g.progressions.length];
        s.riffName = r.name;
        float q = 22f + r.complexity * 0.42f + ctx.state.skill(Skill.SONGWRITING) * 0.35f + ctx.state.skill(Skill.GUITAR) * 0.2f;
        s.quality = Math.max(10f, Math.min(99f, q));
        s.title = r.name;
        ctx.state.band.songs.add(s);
        ctx.advance(90);
        ctx.state.addSkill(Skill.SONGWRITING, 1.6f);
        ctx.state.energy = Math.max(0f, ctx.state.energy - 6f);
        message = Lang.pick("Z riffu wyszedł utwór „" + s.title + "” (jakość " + Math.round(s.quality) + ").",
                "The riff became a song: \"" + s.title + "\" (quality " + Math.round(s.quality) + ").");
        ctx.ui.refresh();
    }

    private void compose() {
        if (ctx.state.guitar.installedCount() < 3) {
            message = Lang.pick("Do komponowania potrzebujesz gitary z co najmniej 3 strunami.", "You need a guitar with at least 3 strings to compose.");
            ctx.ui.refresh();
            return;
        }
        Genre g = Genre.values()[genre];
        float q = 15f + ctx.state.skill(Skill.SONGWRITING) * 0.5f + ctx.state.skill(Skill.GUITAR) * 0.25f + ctx.rng.nextFloat() * 20f;
        Song s = new Song();
        s.genre = g;
        s.bpm = bpm;
        s.progression = g.progressions[prog % g.progressions.length];
        s.quality = Math.max(5f, Math.min(95f, q));
        String[] w = Lang.isPolish() ? WORDS_PL : WORDS_EN;
        s.title = w[ctx.rng.nextInt(w.length)] + " " + w[ctx.rng.nextInt(w.length)].toLowerCase();
        ctx.state.band.songs.add(s);
        ctx.advance(120);
        ctx.state.addSkill(Skill.SONGWRITING, 1.2f);
        ctx.state.energy = Math.max(0f, ctx.state.energy - 8f);
        message = Lang.pick("Powstał utwór „" + s.title + "” (jakość " + Math.round(s.quality) + ").",
                "A new song was born: \"" + s.title + "\" (quality " + Math.round(s.quality) + ").");
        ctx.ui.refresh();
    }
}
