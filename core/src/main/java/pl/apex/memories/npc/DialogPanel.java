package pl.apex.memories.npc;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.band.BookingPanel;
import pl.apex.memories.band.Genre;
import pl.apex.memories.band.Song;
import pl.apex.memories.economy.Money;
import pl.apex.memories.game.GameContext;
import pl.apex.memories.game.GameState;
import pl.apex.memories.inventory.ItemType;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.npc.NpcDef.Role;
import pl.apex.memories.skills.Skill;
import pl.apex.memories.ui.Panel;
import pl.apex.memories.ui.Ui;
import pl.apex.memories.vehicles.CarState;
import pl.apex.memories.vehicles.MechanicPanel;
import pl.apex.memories.world.AreaId;
import pl.apex.memories.world.WorldArea;

/**
 * Rozmowa z postacią. Relacje mają znaczenie: znajomi uczą, dopuszczają do warsztatu, dają zniżki,
 * a muzycy mogą dołączyć do zespołu (albo odejść, jeśli się o nich nie dba).
 */
public class DialogPanel extends Panel {
    private final NpcDef def;
    private String reply = "";

    public DialogPanel(GameContext ctx, NpcDef def) {
        super(ctx);
        this.def = def;
        NpcState st = ctx.state.npc(def.id);
        if (!st.met) {
            st.met = true;
            st.relation += 3f;
        }
    }

    @Override
    public String title() {
        return def.name + " — " + def.job();
    }

    private NpcState st() {
        return ctx.state.npc(def.id);
    }

    private void rel(float d) {
        NpcState s = st();
        s.relation = Math.max(-100f, Math.min(100f, s.relation + d));
    }

    private String greeting() {
        float r = st().relation;
        if (r < -10f) {
            return Lang.pick("Czego chcesz?", "What do you want?");
        }
        if (r < 20f) {
            return Lang.pick("No cześć. W czym mogę pomóc?", "Hi. What can I do for you?");
        }
        if (r < 50f) {
            return Lang.pick("O, to ty! Co słychać?", "Oh, it's you! How are things?");
        }
        return Lang.pick("Stary, dobrze cię widzieć! Wchodź, wchodź.", "Mate, good to see you! Come on in.");
    }

    @Override
    protected void build(Table t) {
        Ui ui = ctx.ui;
        NpcState s = st();
        t.defaults().left().pad(4f);
        t.add(ui.text(greeting())).width(width()).row();
        t.add(ui.line(Lang.pick("Relacja: ", "Relationship: ") + Math.round(s.relation) + "  " + Ui.bar((s.relation + 100f) / 200f))).row();
        if (def.isBandRole()) {
            t.add(ui.line(Lang.pick("Gra: ", "Plays: ") + def.instrument() + Lang.pick(", poziom ", ", level ") + Math.round(s.skill)
                    + Lang.pick("   motywacja ", "   motivation ") + Math.round(s.motivation))).row();
        }
        if (!reply.isEmpty()) {
            t.add(ui.colored("> " + reply, Color.YELLOW)).width(width()).row();
        }

        t.add(ui.btn(Lang.pick("Pogadaj (10 min)", "Chat (10 min)"), this::chat)).padTop(8f).row();
        if (ctx.place() == AreaId.BAR) {
            t.add(ui.btn(Lang.pick("Postaw piwo ", "Buy a beer ") + Money.fmt(240), this::beer)).row();
        }
        switch (def.role) {
            case BASS:
            case DRUMS:
            case VOCALS:
                bandButtons(t);
                break;
            case MECHANIC:
                workshopButtons(t, Skill.MECHANICS);
                t.add(ui.btn(Lang.pick("Serwis samochodu (diagnoza, kosztorys)", "Car service (diagnosis, quote)"),
                        () -> ctx.open(new MechanicPanel(ctx)))).row();
                break;
            case WELDER:
                workshopButtons(t, Skill.WELDING);
                t.add(ui.btn(Lang.pick("Zespawaj nadwozie (2 h, 40 zł)", "Weld the bodywork (2 h, 40 zł)"), this::weld)).row();
                break;
            case CARPENTER:
                workshopButtons(t, Skill.CARPENTRY);
                t.add(ui.btn(Lang.pick("Napraw pęknięcie gitary (35 zł)", "Repair the guitar crack (35 zł)"), this::fixCrack)).row();
                break;
            case LUTHIER:
                workshopButtons(t, Skill.LUTHIERY);
                t.add(ui.btn(Lang.pick("Pełne ustawienie gitary (120 zł, 3 h)", "Full guitar setup (120 zł, 3 h)"), this::setup)).row();
                t.add(ui.btn(Lang.pick("Naprawa elektroniki (80 zł, 2 h)", "Electronics repair (80 zł, 2 h)"), this::electronics)).row();
                break;
            case MOTHER:
                t.add(ui.btn(Lang.pick("Poproś o obiad", "Ask for dinner"), this::dinner)).row();
                t.add(ui.btn(Lang.pick("Daj mamie wkład do domu (100 zł)", "Give mum your share for the house (100 zł)"), this::contribute)).row();
                break;
            case FATHER:
                t.add(ui.btn(Lang.pick("Pożycz 100 zł", "Borrow 100 zł"), this::borrow)).row();
                break;
            case CLUB_OWNER:
                t.add(ui.btn(Lang.pick("Zarezerwuj koncert w klubie", "Book a gig at the club"),
                        () -> ctx.open(new BookingPanel(ctx)))).row();
                break;
            case JUNK:
                t.add(ui.btn(Lang.pick("Poproś o jakąś część za darmo", "Ask for a free part"), this::freePart)).row();
                break;
            default:
                break;
        }
    }

    // --- wspólne ---

    private void chat() {
        NpcState s = st();
        float d = 1.5f + def.sociability * 2f + ctx.state.skill(Skill.SOCIAL) / 40f;
        String extra = "";
        if (!def.taste.isEmpty()) {
            Genre fav = def.taste.get(ctx.rng.nextInt(def.taste.size()));
            boolean match = false;
            for (Song song : ctx.state.band.songs) {
                if (def.taste.contains(song.genre)) {
                    match = true;
                }
            }
            if (match) {
                d += 2f;
            }
            extra = Lang.pick(" Mówi, że najbardziej lubi: " + fav.label() + ".", " They say they like " + fav.label() + " best.");
        }
        rel(d);
        ctx.advance(10);
        ctx.state.addSkill(Skill.SOCIAL, 0.2f);
        s.mood = Math.min(100f, s.mood + 2f);
        reply = Lang.pick("Chwila rozmowy o życiu i muzyce." + extra, "A short chat about life and music." + extra);
        ctx.ui.refresh();
    }

    private void beer() {
        if (ctx.pay(240)) {
            rel(5f);
            ctx.advance(20);
            ctx.state.mood = Math.min(100f, ctx.state.mood + 3f);
            reply = Lang.pick("Wznosicie toast. Atmosfera lepsza.", "You raise a toast. The mood improves.");
            ctx.ui.refresh();
        }
    }

    // --- zespół ---

    private void bandButtons(Table t) {
        final NpcState s = st();
        if (s.inBand) {
            t.add(ctx.ui.btn(Lang.pick("Wyrzuć z zespołu", "Kick out of the band"), () -> {
                s.inBand = false;
                ctx.state.band.members.remove(def.id);
                rel(-15f);
                reply = Lang.pick("Odchodzi urażony.", "They leave offended.");
                ctx.ui.refresh();
            })).row();
        } else {
            t.add(ctx.ui.btn(Lang.pick("Zaproponuj granie w zespole", "Ask them to join your band"), this::invite)).row();
        }
    }

    private void invite() {
        NpcState s = st();
        GameState g = ctx.state;
        for (String id : g.band.members) {
            NpcDef other = NpcRegistry.get(id);
            if (other != null && other.role == def.role) {
                reply = Lang.pick("W zespole jest już ktoś na tym instrumencie.", "Someone already covers that instrument in the band.");
                ctx.ui.refresh();
                return;
            }
        }
        if (s.relation < 10f) {
            reply = Lang.pick("Ledwo cię znam. Pogadajmy najpierw trochę.", "I hardly know you. Let's talk a bit first.");
            rel(-1f);
            ctx.ui.refresh();
            return;
        }
        float score = s.relation * 0.6f + g.skill(Skill.GUITAR) * 0.4f + g.fame * 0.2f + ctx.rng.nextFloat() * 20f - 10f;
        for (Song song : g.band.songs) {
            if (def.taste.contains(song.genre)) {
                score += 6f;
            }
        }
        if (score >= 35f) {
            s.inBand = true;
            s.motivation = 70f;
            g.band.members.add(def.id);
            if (g.band.name.isEmpty()) {
                g.band.name = "Apex";
            }
            reply = Lang.pick("Dobra, wchodzę w to! Kiedy pierwsza próba?", "All right, I'm in! When is the first rehearsal?");
            ctx.toast(def.name + Lang.pick(" dołączył do zespołu.", " joined the band."));
        } else {
            rel(-2f);
            reply = score < 20f
                    ? Lang.pick("Nie wiem… ty dopiero zaczynasz grać. Poćwicz i wróć.", "I don't know... you've only just started playing. Practise and come back.")
                    : Lang.pick("Może kiedyś. Bliżej się poznajmy.", "Maybe some day. Let's get to know each other better.");
        }
        ctx.ui.refresh();
    }

    // --- warsztaty ---

    private void workshopButtons(Table t, final Skill skill) {
        t.add(ctx.ui.btn(Lang.pick("Pomóż w warsztacie (2 h)", "Help in the workshop (2 h)"), () -> help(skill))).row();
        t.add(ctx.ui.btn(Lang.pick("Poproś o naukę (1 h)", "Ask to be taught (1 h)"), () -> teach(skill))).row();
        boolean has = ctx.state.flag("access:" + def.id);
        t.add(ctx.ui.btn(has ? Lang.pick("Masz dostęp do jego warsztatu", "You have access to the workshop")
                : Lang.pick("Poproś o dostęp do narzędzi w warsztacie", "Ask to use the workshop tools"), !has, this::grantAccess)).row();
    }

    private void help(Skill skill) {
        NpcState s = st();
        if (s.helpedDay == ctx.state.day) {
            reply = Lang.pick("Dziś już mi pomogłeś, odpocznij.", "You already helped today; take a break.");
        } else {
            s.helpedDay = ctx.state.day;
            ctx.advance(120);
            ctx.state.energy = Math.max(0f, ctx.state.energy - 10f);
            rel(8f);
            ctx.state.addSkill(skill, 2.5f);
            long tip = s.relation > 20f ? 1500 : 0;
            ctx.state.money += tip;
            reply = Lang.pick("Pracujecie razem; sporo się uczysz. ", "You work together and learn a lot. ")
                    + (tip > 0 ? Lang.pick("Dostajesz ", "You get ") + Money.fmt(tip) + "." : "");
        }
        ctx.ui.refresh();
    }

    private void teach(Skill skill) {
        NpcState s = st();
        long price = s.relation >= 40f ? 0 : 2000;
        if (s.relation < 10f) {
            reply = Lang.pick("Nie uczę obcych.", "I don't teach strangers.");
        } else if (s.taughtDay == ctx.state.day) {
            reply = Lang.pick("Na dziś wystarczy nauki.", "That's enough teaching for today.");
        } else if (price == 0 || ctx.pay(price)) {
            s.taughtDay = ctx.state.day;
            ctx.advance(60);
            ctx.state.addSkill(skill, 4f);
            reply = Lang.pick("Pokazuje ci sztuczki warsztatu: ", "They show you the tricks of the trade: ") + skill.label() + " +4"
                    + (price > 0 ? " (" + Money.fmt(price) + ")" : "");
        }
        ctx.ui.refresh();
    }

    private void grantAccess() {
        NpcState s = st();
        if (s.relation >= 25f) {
            ctx.state.setFlag("access:" + def.id);
            if (def.id.equals("wladek")) {
                ctx.state.setFlag("access:heniek");
            } else if (def.id.equals("heniek")) {
                ctx.state.setFlag("access:wladek");
            }
            reply = Lang.pick("Pewnie, bierz co potrzebujesz, tylko odkładaj na miejsce.", "Sure, use what you need, just put it back.");
        } else {
            reply = Lang.pick("Jeszcze za wcześnie, żebym puszczał cię do narzędzi.", "It's too early for me to let you near my tools.");
        }
        ctx.ui.refresh();
    }

    private long priced(long base) {
        float r = st().relation;
        return Math.round(base * (r >= 40f ? 0.85f : 1f));
    }

    private void weld() {
        CarState car = ctx.state.car;
        float dx = car.x - WorldArea.doorX(AreaId.WORKSHOP);
        float dz = car.z - WorldArea.doorZ(AreaId.WORKSHOP);
        if (st().relation < 15f) {
            reply = Lang.pick("Nie spawam dla obcych.", "I don't weld for strangers.");
        } else if (car.mechanicReadyDay >= 0 || Math.sqrt(dx * dx + dz * dz) > 60f) {
            reply = Lang.pick("Przyprowadź samochód pod zakład.", "Bring the car to the workshop.");
        } else if (ctx.pay(priced(4000))) {
            ctx.advance(120);
            int b = pl.apex.memories.vehicles.CarPart.BODY.ordinal();
            car.cond[b] = Math.min(0.9f, car.cond[b] + 0.4f);
            car.jury[b] = false;
            car.hidden[b] = 0f;
            ctx.state.addSkill(Skill.WELDING, 0.5f);
            reply = Lang.pick("Blacha zespawana i zaszpachlowana.", "Metal welded and filled.");
        }
        ctx.ui.refresh();
    }

    private void fixCrack() {
        if (ctx.pay(priced(3500))) {
            ctx.advance(60);
            ctx.state.guitar.crack = 0f;
            ctx.state.guitar.part[pl.apex.memories.guitar.GuitarState.BODY] = Math.min(0.97f,
                    ctx.state.guitar.part[pl.apex.memories.guitar.GuitarState.BODY] + 0.15f);
            reply = Lang.pick("Pęknięcie sklejone i ściśnięte. Gitara jak nowa.", "Crack glued and clamped. Good as new.");
        }
        ctx.ui.refresh();
    }

    private void setup() {
        pl.apex.memories.guitar.GuitarState g = ctx.state.guitar;
        if (ctx.pay(priced(12000))) {
            ctx.advance(180);
            g.relief = 0.15f;
            g.action = 0.45f;
            g.pickupHeight = 0.45f;
            g.dirt = 0f;
            for (int i = 0; i < 6; i++) {
                g.intonation[i] = (ctx.rng.nextFloat() - 0.5f) * 6f;
                g.stretch[i] = 1f;
                if (g.installed[i]) {
                    g.cents[i] = (ctx.rng.nextFloat() - 0.5f) * 6f;
                }
            }
            reply = Lang.pick("Stefan ustawił gryf, mostek, przetworniki i intonację. Gra jak marzenie.", "Stefan set the neck, bridge, pickups and intonation. It plays like a dream.");
        }
        ctx.ui.refresh();
    }

    private void electronics() {
        pl.apex.memories.guitar.GuitarState g = ctx.state.guitar;
        if (ctx.pay(priced(8000))) {
            ctx.advance(120);
            g.part[pl.apex.memories.guitar.GuitarState.POTS] = 0.92f;
            g.part[pl.apex.memories.guitar.GuitarState.JACK] = 0.92f;
            g.part[pl.apex.memories.guitar.GuitarState.WIRING] = 0.92f;
            g.part[pl.apex.memories.guitar.GuitarState.PICKUPS] = Math.max(g.part[pl.apex.memories.guitar.GuitarState.PICKUPS], 0.9f);
            for (int i = 0; i < 3; i++) {
                g.solder[i] = 0.92f;
            }
            g.dirt = 0f;
            reply = Lang.pick("Elektronika wylutowana i złożona od nowa: cisza w głośniku.", "Electronics re-soldered and rebuilt: silence from the amp.");
        }
        ctx.ui.refresh();
    }

    private void freePart() {
        NpcState s = st();
        if (s.relation < 30f) {
            reply = Lang.pick("Za darmo to ja tylko powietrze daję. Zasłuż sobie.", "I only give air away for free. Earn it first.");
        } else if (s.gaveDay == ctx.state.day) {
            reply = Lang.pick("Dziś już coś dostałeś.", "You already got something today.");
        } else {
            ItemType[] parts = {ItemType.BRAKE_PADS, ItemType.COOLANT_KIT, ItemType.WIRING_KIT, ItemType.SHOCKS, ItemType.EXHAUST, ItemType.BODY_PANEL};
            ItemType p = parts[ctx.rng.nextInt(parts.length)];
            float q = 0.3f + ctx.rng.nextFloat() * 0.3f;
            if (ctx.state.inventory.add(p, 1, q)) {
                s.gaveDay = ctx.state.day;
                reply = Lang.pick("Bierz: ", "Take this: ") + new pl.apex.memories.inventory.ItemStack(p, 1, q).label();
            } else {
                reply = Lang.pick("Nie uniesiesz tego w plecaku.", "You can't carry that in your backpack.");
            }
        }
        ctx.ui.refresh();
    }

    // --- rodzice ---

    private void dinner() {
        GameState g = ctx.state;
        String flag = "meal:" + g.day;
        if (g.hour() < 13 || g.hour() >= 20) {
            reply = Lang.pick("Obiad jest między trzynastą a ósmą wieczorem.", "Dinner is served between 1 pm and 8 pm.");
        } else if (g.flag(flag)) {
            reply = Lang.pick("Już jadłeś, synu. Zostaw coś dla taty.", "You have already eaten. Leave something for dad.");
        } else {
            g.setFlag(flag);
            ctx.advance(25);
            g.hunger = Math.min(100f, g.hunger + 65f);
            g.mood = Math.min(100f, g.mood + 4f);
            rel(2f);
            reply = Lang.pick("Rosół i kotlet z ziemniakami. Nic tak nie stawia na nogi jak mamy obiad.",
                    "Chicken soup and a schnitzel with potatoes. Nothing beats mum's dinner.");
        }
        ctx.ui.refresh();
    }

    private void contribute() {
        GameState g = ctx.state;
        if (ctx.pay(Money.RENT)) {
            g.rentPaidUntil = Math.max(g.rentPaidUntil, g.day) + 30;
            rel(6f);
            reply = Lang.pick("„Dziękuję, synku. Na rachunki zawsze się przyda.” Wkład opłacony do dnia " + g.rentPaidUntil + ".",
                    "\"Thank you, love. It always helps with the bills.\" Share paid until day " + g.rentPaidUntil + ".");
        }
        ctx.ui.refresh();
    }

    private void borrow() {
        GameState g = ctx.state;
        String flag = "loan:" + (g.day / 7);
        if (st().relation < 20f) {
            reply = Lang.pick("Najpierw porozmawiajmy po ludzku.", "Let's talk properly first.");
        } else if (g.flag(flag)) {
            reply = Lang.pick("W tym tygodniu już ci pożyczałem.", "I already lent you some this week.");
        } else {
            g.setFlag(flag);
            g.money += Money.RENT;
            rel(-2f);
            reply = Lang.pick("Masz, ale oddaj z pierwszej wypłaty. I nie na same struny.", "Here, but pay it back from your first wage. And not only on strings.");
        }
        ctx.ui.refresh();
    }
}
