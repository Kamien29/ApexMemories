package pl.apex.memories.band;

import java.util.ArrayList;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.game.GameState;
import pl.apex.memories.economy.Money;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.npc.NpcDef;
import pl.apex.memories.npc.NpcRegistry;
import pl.apex.memories.npc.NpcState;
import pl.apex.memories.skills.Skill;
import pl.apex.memories.ui.Panel;

/** Próba zespołu w sali Domu Kultury: 10 zł za godzinę, przychodzą tylko ci, którzy chcą i mogą. */
public class RehearsalPanel extends Panel {
    private int hours = 2;
    private String report = "";

    public RehearsalPanel(GameContext ctx) {
        super(ctx);
    }

    @Override
    public String title() {
        return Lang.pick("Próba zespołu", "Band rehearsal");
    }

    @Override
    protected void build(Table t) {
        GameState s = ctx.state;
        t.defaults().left().pad(4f);
        if (!report.isEmpty()) {
            t.add(ctx.ui.colored(report, Color.YELLOW)).width(width()).row();
        }
        t.add(ctx.ui.text(Lang.pick("Członkowie zespołu: ", "Band members: ") + (s.band.members.isEmpty()
                ? Lang.pick("tylko ty", "just you") : memberNames()))).width(width()).row();
        t.add(ctx.ui.line(Lang.pick("Chemia zespołu: ", "Band chemistry: ") + Math.round(s.band.chemistry))).row();
        Table len = new Table();
        len.defaults().pad(3f);
        len.add(ctx.ui.line(Lang.pick("Czas: ", "Time: ") + hours + " h  (" + Money.fmt(1000L * hours) + ")"));
        len.add(ctx.ui.btn("-", () -> {
            hours = Math.max(1, hours - 1);
            ctx.ui.refresh();
        }));
        len.add(ctx.ui.btn("+", () -> {
            hours = Math.min(4, hours + 1);
            ctx.ui.refresh();
        }));
        t.add(len).row();
        t.add(ctx.ui.btn(Lang.pick("Improwizacja (bez utworu)", "Jam (no particular song)"), () -> rehearse(null))).padTop(8f).row();
        for (final Song song : s.band.songs) {
            t.add(ctx.ui.btn(Lang.pick("Ćwicz: ", "Practise: ") + song.title + " (" + Math.round(song.proficiency) + "%)", () -> rehearse(song))).row();
        }
    }

    private String memberNames() {
        StringBuilder sb = new StringBuilder();
        for (String id : ctx.state.band.members) {
            NpcDef d = NpcRegistry.get(id);
            sb.append(sb.length() > 0 ? ", " : "").append(d.name).append(" (").append(d.instrument()).append(")");
        }
        return sb.toString();
    }

    private void rehearse(Song song) {
        GameState s = ctx.state;
        if (!ctx.pay(1000L * hours)) {
            return;
        }
        ArrayList<NpcState> present = new ArrayList<NpcState>();
        StringBuilder absent = new StringBuilder();
        for (String id : s.band.members) {
            NpcState st = s.npc(id);
            NpcDef d = NpcRegistry.get(id);
            float chance = d.reliability * 0.6f + st.motivation / 200f + 0.3f;
            if (ctx.rng.nextFloat() < chance) {
                present.add(st);
            } else {
                absent.append(absent.length() > 0 ? ", " : "").append(d.name);
            }
        }
        float avg = s.skill(Skill.GUITAR);
        for (NpcState st : present) {
            avg += st.skill;
        }
        avg /= (present.size() + 1);

        ctx.advance(hours * 60);
        s.energy = Math.max(0f, s.energy - 5f * hours);
        s.band.lastRehearsalDay = s.day;
        s.addSkill(Skill.GUITAR, 0.3f * hours);
        StringBuilder out = new StringBuilder();
        if (present.isEmpty() && !s.band.members.isEmpty()) {
            out.append(Lang.pick("Nikt się nie zjawił. Grasz sam.", "Nobody showed up. You play alone."));
        } else if (!s.band.members.isEmpty()) {
            s.band.chemistry = Math.min(100f, s.band.chemistry + 1.5f * hours);
            for (NpcState st : present) {
                st.skill = Math.min(100f, st.skill + 0.25f * hours);
                st.motivation = Math.min(100f, st.motivation + 3f);
                st.relation = Math.min(100f, st.relation + 1f);
            }
            out.append(Lang.pick("Przyszło ", "Present: ")).append(present.size()).append("/").append(s.band.members.size()).append(".");
        }
        if (absent.length() > 0) {
            out.append(Lang.pick(" Nie przyszli: ", " Absent: ")).append(absent).append(".");
        }
        if (song != null) {
            float gain = hours * (3f + avg / 20f) * (0.6f + 0.4f * s.band.chemistry / 100f);
            song.proficiency = Math.min(100f, song.proficiency + gain);
            out.append(Lang.pick(" Opanowanie „", " Mastery of \"")).append(song.title).append(Lang.pick("” +", "\" +")).append(Math.round(gain)).append("%.");
        } else {
            out.append(Lang.pick(" Jam wyszedł z tego fajny.", " The jam went well."));
        }
        report = out.toString();
        ctx.ui.refresh();
    }
}
