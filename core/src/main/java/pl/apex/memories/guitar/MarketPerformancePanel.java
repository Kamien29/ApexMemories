package pl.apex.memories.guitar;

import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.guitar.play.GuitarPlayPanel;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.skills.Skill;
import pl.apex.memories.ui.Panel;

/** Występ uliczny na radomskim Rynku: gracz naprawdę gra na gryfie, a potem rozlicza datki. */
public class MarketPerformancePanel extends Panel {
    private GuitarPlayPanel playPanel;
    private boolean settled;

    public MarketPerformancePanel(GameContext ctx) {
        super(ctx);
    }

    @Override
    public String title() {
        return Lang.pick("Rynek: granie dla przechodniów", "Market square: busking");
    }

    @Override
    protected void build(Table t) {
        t.defaults().left().pad(4f);
        t.add(ctx.ui.text(Lang.pick(
                "Rozłóż futerał, podłącz gitarę do swojego zestawu i zagraj dla ludzi na Rynku. Otworzy się ten sam gryf, na którym ćwiczysz riffy. Po powrocie możesz rozliczyć półgodzinny występ. Datki zależą od umiejętności, stanu instrumentu i sławy.",
                "Set out the guitar case, plug into your rig and play for people on the market square. The same interactive fretboard used for practice opens. Return here to settle a 30-minute set. Tips depend on skill, instrument condition and fame.")))
                .width(width()).row();
        t.add(ctx.ui.line(Lang.pick("Umiejętność: ", "Skill: ") + Math.round(ctx.state.skill(Skill.GUITAR))
                + " | " + Lang.pick("sława: ", "fame: ") + ctx.state.fame)).row();
        if (playPanel != null) {
            t.add(ctx.ui.line(Lang.pick("Zagrane dźwięki: ", "Notes played: ") + playPanel.notesPlayed() + "/12")).row();
        }
        if (settled) {
            t.add(ctx.ui.colored(Lang.pick("Ten występ jest już rozliczony. Futerał można schować.", "This set has already been settled. Pack the case away."), com.badlogic.gdx.graphics.Color.GREEN)).row();
            return;
        }
        t.add(ctx.ui.btn(Lang.pick("Rozpocznij występ: zagraj na gitarze", "Start the set: play guitar"), () -> {
            playPanel = new GuitarPlayPanel(ctx, this);
            ctx.open(playPanel);
        })).row();
        t.add(ctx.ui.btn(Lang.pick("Zakończ 30-minutowy występ i zbierz datki", "Finish the 30-minute set and collect tips"),
                playPanel != null && playPanel.notesPlayed() >= 12, this::settle)).row();
        t.add(ctx.ui.line(Lang.pick("Najlepsze godziny: popołudnie i wczesny wieczór. Występy po 22:00 nie są tu mile widziane.",
                "Best hours are afternoon and early evening. Sets after 22:00 are not welcome here."))).width(width()).row();
    }

    private void settle() {
        if (playPanel == null || playPanel.notesPlayed() < 12 || settled) return;
        settled = true;
        ctx.advance(30);
        int strings = ctx.state.guitar.installedCount();
        float instrument = 0f;
        for (float part : ctx.state.guitar.part) instrument += part;
        instrument /= Math.max(1, ctx.state.guitar.part.length);
        float skill = ctx.state.skill(Skill.GUITAR);
        long tips = Math.round(450f + skill * 38f + strings * 95f + instrument * 520f
                + ctx.state.fame * 11f + ctx.rng.nextFloat() * 450f);
        tips = Math.max(150L, Math.min(8500L, tips));
        ctx.state.money += tips;
        ctx.state.addSkill(Skill.GUITAR, 0.6f + skill * 0.018f);
        ctx.state.fame = Math.min(1000, ctx.state.fame + (tips >= 2200L ? 2 : 1));
        ctx.state.mood = Math.min(100f, ctx.state.mood + 4f);
        ctx.state.energy = Math.max(0f, ctx.state.energy - 7f);
        ctx.toast(Lang.pick("Występ na Rynku: przechodnie wrzucili do futerału ",
                "Market set: passers-by left ") + pl.apex.memories.economy.Money.fmt(tips) + ".");
        ctx.ui.refresh();
    }
}
