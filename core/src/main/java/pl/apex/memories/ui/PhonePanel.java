package pl.apex.memories.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.band.Song;
import pl.apex.memories.economy.Money;
import pl.apex.memories.game.GameContext;
import pl.apex.memories.game.GameState;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.npc.NpcDef;
import pl.apex.memories.npc.NpcRegistry;
import pl.apex.memories.npc.NpcState;
import pl.apex.memories.skills.Skill;

/** Telefon komórkowy z 2002 roku: status, umiejętności, kontakty (połączenia) i zespół. */
public class PhonePanel extends Panel {
    private String message = "";

    public PhonePanel(GameContext ctx) {
        super(ctx);
    }

    @Override
    public String title() {
        return Lang.pick("Telefon", "Phone");
    }

    @Override
    protected void build(Table t) {
        final GameState s = ctx.state;
        Ui ui = ctx.ui;
        t.defaults().left().pad(3f);
        t.add(ui.line(s.dateText() + "  " + s.clockText())).row();
        t.add(ui.line(Lang.pick("Gotówka: ", "Cash: ") + Money.fmt(s.money))).row();
        t.add(ui.line(Lang.pick("Głód ", "Hunger ") + Ui.bar(s.hunger / 100f) + Lang.pick("  Energia ", "  Energy ") + Ui.bar(s.energy / 100f))).row();
        t.add(ui.line(Lang.pick("Zdrowie ", "Health ") + Ui.bar(s.health / 100f) + Lang.pick("  Nastrój ", "  Mood ") + Ui.bar(s.mood / 100f))).row();
        int left = s.rentPaidUntil - s.day;
        t.add(ui.colored(left >= 0 ? Lang.pick("Wkład dla rodziców opłacony, następny za " + left + " dni.", "Share for your parents paid; next due in " + left + " days.")
                : Lang.pick("Zalegasz rodzicom z wkładem: " + (-left) + " dni.", "You owe your parents your share: " + (-left) + " days."), left >= 0 ? Color.WHITE : Color.SALMON)).width(width()).row();
        t.add(ui.line(Lang.pick("Sława: ", "Fame: ") + s.fame + Lang.pick("   fani: ", "   fans: ") + s.band.fans
                + Lang.pick("   koncerty: ", "   gigs: ") + s.band.concerts)).row();
        if (!message.isEmpty()) {
            t.add(ui.colored("> " + message, Color.YELLOW)).width(width()).row();
        }

        t.add(ui.line(Lang.pick("— Umiejętności —", "— Skills —"))).padTop(8f).row();
        for (Skill sk : Skill.values()) {
            t.add(ui.line(sk.label() + " " + Math.round(s.skill(sk)) + "  " + Ui.bar(s.skill(sk) / 100f))).row();
        }

        t.add(ui.line(Lang.pick("— Zespół —", "— Band —"))).padTop(8f).row();
        t.add(ui.line((s.band.name.isEmpty() ? Lang.pick("(bez nazwy)", "(unnamed)") : s.band.name)
                + Lang.pick("  chemia ", "  chemistry ") + Math.round(s.band.chemistry))).row();
        if (s.band.members.isEmpty()) {
            t.add(ui.text(Lang.pick("Grasz sam. Poznaj basistę, perkusistę i wokalistę.", "You are on your own. Find a bassist, a drummer and a singer."))).width(width()).row();
        }
        for (String id : s.band.members) {
            NpcDef d = NpcRegistry.get(id);
            NpcState st = s.npc(id);
            t.add(ui.line("- " + d.name + " (" + d.instrument() + ") " + Lang.pick("motywacja ", "motivation ") + Math.round(st.motivation))).row();
        }
        for (Song song : s.band.songs) {
            t.add(ui.line("- " + song.title + "  " + Lang.pick("opanowanie ", "mastery ") + Math.round(song.proficiency) + "%")).row();
        }

        t.add(ui.line(Lang.pick("— Kontakty —", "— Contacts —"))).padTop(8f).row();
        boolean any = false;
        for (final NpcDef d : NpcRegistry.ALL) {
            final NpcState st = s.npc(d.id);
            if (!st.met) {
                continue;
            }
            any = true;
            Table r = new Table();
            r.defaults().pad(3f);
            r.add(ui.line(d.name + " (" + Math.round(st.relation) + ")"));
            r.add(ui.btn(Lang.pick("Zadzwoń 0,50 zł", "Call 0.50 zł"), () -> call(d, st)));
            t.add(r).row();
        }
        if (!any) {
            t.add(ui.line(Lang.pick("(jeszcze nikogo nie poznałeś)", "(you have not met anyone yet)"))).row();
        }
    }

    private void call(NpcDef d, NpcState st) {
        if (!ctx.pay(50)) {
            return;
        }
        ctx.advance(10);
        st.relation = Math.min(100f, st.relation + 1.5f);
        if (st.inBand) {
            st.motivation = Math.min(100f, st.motivation + 3f);
            message = d.name + Lang.pick(": „Jasne, pamiętam o próbie.”", ": \"Sure, I remember the rehearsal.\"");
        } else {
            message = d.name + Lang.pick(": miła pogawędka przez telefon.", ": a pleasant chat on the phone.");
        }
        ctx.ui.refresh();
    }
}
