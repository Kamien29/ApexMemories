package pl.apex.memories.guitar;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.guitar.mini.CoverageGame;
import pl.apex.memories.guitar.mini.FretLevelGame;
import pl.apex.memories.guitar.mini.GaugeGame;
import pl.apex.memories.guitar.mini.MiniGame;
import pl.apex.memories.guitar.mini.MiniGamePanel;
import pl.apex.memories.guitar.mini.SolderGame;
import pl.apex.memories.guitar.mini.WindGame;
import pl.apex.memories.guitar.play.GuitarPlayPanel;
import pl.apex.memories.inventory.ItemType;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.skills.Skill;
import pl.apex.memories.ui.Panel;
import pl.apex.memories.ui.Ui;

/**
 * Stół roboczy lutnika: nie ma przycisku „napraw”. Każda czynność to osobna robota rękami —
 * nawijanie struny na klucz, lutowanie na temperaturę, szlifowanie progów do jednej płaszczyzny,
 * regulacja według przyrządu, lakierowanie bez zacieków. Błędy słychać potem w dźwięku gitary.
 */
public class GuitarWorkbenchPanel extends Panel {
    private final GuitarState g;
    private final List<String> log = new ArrayList<String>();

    public GuitarWorkbenchPanel(GameContext ctx) {
        super(ctx);
        this.g = ctx.state.guitar;
    }

    @Override
    public String title() {
        return Lang.pick("Stół roboczy: gitara elektryczna", "Workbench: electric guitar");
    }

    private void say(String s) {
        log.add(0, s);
        while (log.size() > 4) {
            log.remove(log.size() - 1);
        }
    }

    private Table row() {
        Table r = new Table();
        r.defaults().pad(3f);
        return r;
    }

    private boolean need(ItemType... items) {
        StringBuilder missing = new StringBuilder();
        for (ItemType t : items) {
            if (!ctx.hasTool(t)) {
                missing.append(missing.length() > 0 ? ", " : "").append(t.label());
            }
        }
        if (missing.length() > 0) {
            say(Lang.pick("Brakuje: ", "Missing: ") + missing);
            ctx.ui.refresh();
            return false;
        }
        return true;
    }

    private boolean needPart(ItemType t) {
        if (ctx.state.findAny(t) == null) {
            say(Lang.pick("Nie masz: ", "You do not have: ") + t.label());
            ctx.ui.refresh();
            return false;
        }
        return true;
    }

    private void use(ItemType t, float amount) {
        if (ctx.state.inventory.has(t) || ctx.state.storage.has(t)) {
            ctx.state.useAny(t, amount);
        }
    }

    /** Narzędziami taty wszystko wychodzi o dziesięć procent gorzej — i gra o tym mówi. */
    private float dad(float q, ItemType... tools) {
        if (ctx.usingDadTools(tools)) {
            say(Lang.pick("Robisz to skrzynką taty — nie twoje wkrętaki, więc o dziesięć procent trudniej o dobrą robotę.",
                    "You are using dad's toolbox — not your own screwdrivers, so ten percent harder to get it right."));
            return q * 0.9f;
        }
        return q;
    }

    private void play(String title, MiniGame game, MiniGame.Done after) {
        ctx.open(new MiniGamePanel(ctx, title, game, after, this));
    }

    @Override
    protected void build(Table t) {
        Ui ui = ctx.ui;
        t.defaults().left().pad(3f);

        Table top = row();
        top.add(ui.btn(Lang.pick("GRAJ NA GITARZE (gryf na ekranie)", "PLAY THE GUITAR (fretboard)"),
                () -> ctx.open(new GuitarPlayPanel(ctx, this))));
        top.add(ui.btn(Lang.pick("SPRZĘT", "RIG"), () -> ctx.open(new pl.apex.memories.gear.AmpPanel(ctx, this))));
        t.add(top).padBottom(6f).row();
        pl.apex.memories.gear.Gear.Def model = pl.apex.memories.gear.Gear.get(g.modelId);
        pl.apex.memories.gear.Gear.Def amp = pl.apex.memories.gear.Gear.get(ctx.state.rig.ampId);
        t.add(ui.line(Lang.pick("Na stole: ", "On the bench: ") + (model == null ? g.modelId : model.name())
                + Lang.pick("   podłączona do: ", "   plugged into: ")
                + (amp == null ? Lang.pick("nic (same struny)", "nothing (strings only)") : amp.name()))).row();

        t.add(ui.line(Lang.pick("Diagnoza", "Diagnosis"))).row();
        for (String s : GuitarSound.report(g)) {
            t.add(ui.text("- " + s)).width(width()).row();
        }
        for (int i = 0; i < g.part.length; i++) {
            t.add(ui.line(g.partName(i) + "  " + Math.round(g.part[i] * 100) + "%  " + Ui.bar(g.part[i]))).row();
        }
        for (String s : log) {
            t.add(ui.colored("> " + s, Color.YELLOW)).width(width()).row();
        }

        Table quick = row();
        quick.add(ui.btn(Lang.pick("Zagraj akord", "Strum a chord"), () -> GuitarSound.playProgression(ctx, "Em", 60)));
        quick.add(ui.btn(Lang.pick("Ćwicz z nut (1 h)", "Practise from sheet (1 h)"), this::practise));
        t.add(quick).row();

        t.add(ui.line(Lang.pick("— Struny —", "— Strings —"))).padTop(10f).row();
        for (int i = 0; i < 6; i++) {
            buildString(t, i);
        }
        t.add(ui.line(Lang.pick("— Regulacje —", "— Adjustments —"))).padTop(10f).row();
        buildAdjust(t);
        t.add(ui.line(Lang.pick("— Elektronika —", "— Electronics —"))).padTop(10f).row();
        buildElectronics(t);
        t.add(ui.line(Lang.pick("— Konstrukcja i wykończenie —", "— Build and finish —"))).padTop(10f).row();
        buildBody(t);
    }

    // --- struny ---

    private void buildString(Table t, final int s) {
        Ui ui = ctx.ui;
        Table r = row();
        String name = GuitarState.NAMES[s];
        if (!g.installed[s]) {
            r.add(ui.line(name + ": " + Lang.pick("brak", "missing")));
            r.add(ui.btn(Lang.pick("Zakładaj strunę", "Fit a string"), () -> {
                if (needPart(ItemType.STRINGS_SET)) {
                    final WindGame game = new WindGame(ui, ctx.state.skill(Skill.LUTHIERY));
                    play(Lang.pick("Zakładanie struny ", "Fitting string ") + name, game,
                            (q, msg) -> finishWinding(s, q, msg, game.resultCents()));
                }
            }));
        } else {
            boolean tuner = ctx.hasTool(ItemType.TUNER_DEVICE);
            String dev = tuner ? String.format("%+.0f ct", g.cents[s]) : "?";
            r.add(ui.line(name + " " + dev + "  " + Lang.pick("zużycie ", "wear ") + Math.round(g.wear[s] * 100) + "%"));
            r.add(ui.btn(Lang.pick("Posłuchaj", "Listen"), () -> GuitarSound.playString(ctx, s)));
            r.add(ui.btn(Lang.pick("Wzorzec", "Reference"), () -> GuitarSound.playReference(ctx, s)));
            r.add(ui.btn("--", () -> tune(s, -25f)));
            r.add(ui.btn("-", () -> tune(s, -5f)));
            r.add(ui.btn("+", () -> tune(s, 5f)));
            r.add(ui.btn("++", () -> tune(s, 25f)));
            r.add(ui.btn(Lang.pick("Naciągnij", "Stretch"), () -> {
                g.stretch[s] = Math.min(1f, g.stretch[s] + 0.6f);
                g.cents[s] -= 20f;
                ctx.advance(2);
                say(Lang.pick("Struna naciągnięta; trzeba ją dostroić.", "String stretched; retune it."));
                ctx.ui.refresh();
            }));
            r.add(ui.btn(Lang.pick("Zdejmij", "Remove"), () -> {
                g.installed[s] = false;
                ctx.advance(3);
                ctx.ui.refresh();
            }));
        }
        t.add(r).row();
    }

    private void tune(int s, float delta) {
        float eff = delta * (0.7f + 0.3f * g.part[GuitarState.TUNERS]);
        eff += (float) ctx.rng.nextGaussian() * (1.1f - g.part[GuitarState.TUNERS]) * 2f;
        g.cents[s] += eff;
        ctx.advance(1);
        GuitarSound.playString(ctx, s);
        ctx.ui.refresh();
    }

    private void finishWinding(int s, float q, String msg, float cents) {
        use(ItemType.STRINGS_SET, 0.1667f);
        if (q < 0.12f) {
            // struna pękła — zużywa się, ale nic nie zostaje na gitarze
            say(msg);
            ctx.advance(6);
            ctx.ui.refresh();
            return;
        }
        g.installed[s] = true;
        g.wear[s] = 0f;
        // struna zostaje tam, gdzie ją dokręciłeś; świeża i tak jeszcze opadnie, bo się naciąga
        g.cents[s] = Math.max(-900f, Math.min(400f, cents)) + (ctx.rng.nextFloat() - 0.5f) * 14f;
        g.stretch[s] = 0f;
        g.windQuality[s] = 0.4f + 0.6f * q;
        ctx.advance(6);
        ctx.state.addSkill(Skill.LUTHIERY, 0.5f + 0.5f * q);
        say(msg);
        ctx.ui.refresh();
    }

    // --- regulacje ---

    private void buildAdjust(Table t) {
        Ui ui = ctx.ui;
        Table n = row();
        n.add(ui.line(Lang.pick("Gryf (", "Neck (") + neckText() + ")"));
        n.add(ui.btn(Lang.pick("Reguluj pręt", "Adjust truss rod"), () -> {
            if (need(ItemType.ALLEN_KEYS)) {
                final GaugeGame game = new GaugeGame(ui, Lang.pick("wygięcie gryfu (szczelinomierz)", "neck relief (feeler gauge)"),
                        "mm", -1f, 1f, g.relief, 0.15f, 0.08f, ctx.hasTool(ItemType.FEELER_GAUGE), null);
                play(Lang.pick("Regulacja gryfu", "Neck relief"), game, (q, msg) -> {
                    g.relief = game.value();
                    afterAdjust(15, dad(q, ItemType.ALLEN_KEYS), msg);
                });
            }
        }));
        t.add(n).row();

        Table a = row();
        a.add(ui.line(Lang.pick("Akcja strun: ", "String action: ") + heightText(g.action)));
        a.add(ui.btn(Lang.pick("Reguluj mostek", "Adjust bridge"), () -> {
            if (need(ItemType.SCREWDRIVERS)) {
                final GaugeGame game = new GaugeGame(ui, Lang.pick("wysokość strun nad XII progiem", "string height at the 12th fret"),
                        "mm", 0f, 1f, g.action, 0.45f, 0.07f, ctx.hasTool(ItemType.CALIPER), null);
                play(Lang.pick("Regulacja mostka", "Bridge setup"), game, (q, msg) -> {
                    g.action = game.value();
                    afterAdjust(12, dad(q, ItemType.SCREWDRIVERS), msg);
                });
            }
        }));
        t.add(a).row();

        Table p = row();
        p.add(ui.line(Lang.pick("Przetworniki: ", "Pickups: ") + heightText(g.pickupHeight)));
        p.add(ui.btn(Lang.pick("Reguluj wysokość", "Adjust height"), () -> {
            if (need(ItemType.SCREWDRIVERS)) {
                final GaugeGame game = new GaugeGame(ui, Lang.pick("wysokość przetwornika pod strunami", "pickup height under the strings"),
                        "mm", 0f, 1f, g.pickupHeight, 0.45f, 0.08f, ctx.hasTool(ItemType.CALIPER), null);
                play(Lang.pick("Wysokość przetworników", "Pickup height"), game, (q, msg) -> {
                    g.pickupHeight = game.value();
                    afterAdjust(10, dad(q, ItemType.SCREWDRIVERS), msg);
                });
            }
        }));
        t.add(p).row();

        boolean tuner = ctx.hasTool(ItemType.TUNER_DEVICE);
        for (int i = 0; i < 6; i++) {
            if (!g.installed[i]) {
                continue;
            }
            final int s = i;
            Table in = row();
            in.add(ui.line(Lang.pick("Intonacja ", "Intonation ") + GuitarState.NAMES[i] + " "
                    + (tuner ? String.format("%+.0f ct", g.intonation[i]) : "?")));
            in.add(ui.btn(Lang.pick("Ustaw siodełko", "Set the saddle"), () -> {
                if (need(ItemType.SCREWDRIVERS)) {
                    final GaugeGame game = new GaugeGame(ui,
                            Lang.pick("intonacja struny " + GuitarState.NAMES[s] + " na XII progu", "intonation of string " + GuitarState.NAMES[s] + " at the 12th fret"),
                            "ct", -40f, 40f, g.intonation[s], 0f, 5f, tuner, () -> GuitarSound.playString(ctx, s));
                    play(Lang.pick("Intonacja", "Intonation"), game, (q, msg) -> {
                        g.intonation[s] = game.value();
                        afterAdjust(14, dad(q, ItemType.SCREWDRIVERS), msg);
                    });
                }
            }));
            t.add(in).row();
        }
        if (!tuner) {
            t.add(ui.text(Lang.pick("Bez stroika elektronicznego intonację i dokładne rozstrojenie ocenisz tylko na słuch.",
                    "Without an electronic tuner you can only judge intonation and detuning by ear."))).width(width()).row();
        }
    }

    private void afterAdjust(int minutes, float q, String msg) {
        ctx.advance(minutes);
        ctx.state.addSkill(Skill.LUTHIERY, 0.2f + 0.4f * q);
        say(msg);
        ctx.ui.refresh();
    }

    private String neckText() {
        if (g.relief < -0.2f) {
            return Lang.pick("za prosty", "too straight");
        }
        if (g.relief > 0.45f) {
            return Lang.pick("za wygięty", "too bowed");
        }
        return Lang.pick("w normie", "fine");
    }

    private String heightText(float v) {
        if (v < 0.25f) {
            return Lang.pick("za nisko", "too low");
        }
        if (v > 0.65f) {
            return Lang.pick("za wysoko", "too high");
        }
        return Lang.pick("w normie", "fine");
    }

    // --- elektronika ---

    private void buildElectronics(Table t) {
        Ui ui = ctx.ui;
        Table r1 = row();
        r1.add(ui.btn(Lang.pick("Wyczyść styki", "Clean contacts"), () -> {
            if (need(ItemType.CONTACT_CLEANER)) {
                use(ItemType.CONTACT_CLEANER, 0.25f);
                g.dirt = Math.max(0f, g.dirt - 0.6f);
                g.part[GuitarState.POTS] = Math.min(0.9f, g.part[GuitarState.POTS] + 0.15f);
                g.part[GuitarState.JACK] = Math.min(0.9f, g.part[GuitarState.JACK] + 0.15f);
                ctx.advance(10);
                say(Lang.pick("Styki wyczyszczone.", "Contacts cleaned."));
                ctx.ui.refresh();
            }
        }));
        t.add(r1).row();
        Table r2 = row();
        r2.add(ui.btn(Lang.pick("Wymień potencjometr", "Replace pot"), () -> solder(
                Lang.pick("Lutowanie potencjometru", "Soldering the pot"),
                new ItemType[]{ItemType.POT_500K}, new int[]{GuitarState.POTS}, 0)));
        r2.add(ui.btn(Lang.pick("Wymień gniazdo jack", "Replace jack"), () -> solder(
                Lang.pick("Lutowanie gniazda", "Soldering the jack"),
                new ItemType[]{ItemType.JACK_SOCKET}, new int[]{GuitarState.JACK}, 1)));
        t.add(r2).row();
        Table r3 = row();
        r3.add(ui.btn(Lang.pick("Przelutuj przetworniki", "Re-solder pickups"), () -> solder(
                Lang.pick("Lutowanie przetworników", "Soldering the pickups"),
                new ItemType[0], new int[]{GuitarState.PICKUPS}, 2)));
        r3.add(ui.btn(Lang.pick("Wymień okablowanie", "Replace wiring"), () -> solder(
                Lang.pick("Lutowanie przewodów", "Soldering the wires"),
                new ItemType[]{ItemType.SHIELDED_WIRE}, new int[]{GuitarState.WIRING}, -1)));
        t.add(r3).row();
    }

    private void solder(String title, final ItemType[] parts, final int[] partIdx, final int joint) {
        if (!need(ItemType.SOLDER_IRON, ItemType.SOLDER)) {
            return;
        }
        for (ItemType p : parts) {
            if (!needPart(p)) {
                return;
            }
        }
        SolderGame game = new SolderGame(ctx.ui, ctx.state.skill(Skill.ELECTRONICS));
        play(title, game, (q0, msg) -> {
            float q = dad(q0, ItemType.SOLDER_IRON);
            use(ItemType.SOLDER, 0.12f);
            for (ItemType p : parts) {
                ctx.state.takeAny(p, 1);
            }
            for (int idx : partIdx) {
                float target = parts.length > 0 ? 0.95f : Math.min(0.95f, g.part[idx] + 0.25f);
                g.part[idx] = Math.max(0f, Math.min(0.97f, target * (0.35f + 0.65f * q)));
                if (q <= 0.3f) {
                    g.part[idx] = Math.max(0.15f, g.part[idx] - 0.1f);
                }
            }
            if (joint >= 0) {
                g.solder[joint] = q;
            }
            ctx.advance(20);
            ctx.state.addSkill(Skill.ELECTRONICS, 0.5f + 0.8f * q);
            say(msg);
            ctx.ui.refresh();
        });
    }

    // --- konstrukcja ---

    private void buildBody(Table t) {
        Ui ui = ctx.ui;
        Table r1 = row();
        r1.add(ui.btn(Lang.pick("Wymień klucze", "Fit new tuners"), () -> {
            if (need(ItemType.SCREWDRIVERS) && needPart(ItemType.TUNER_KEYS)) {
                ctx.state.takeAny(ItemType.TUNER_KEYS, 1);
                g.part[GuitarState.TUNERS] = dad(0.85f + 0.1f * ctx.state.skill(Skill.LUTHIERY) / 100f, ItemType.SCREWDRIVERS);
                ctx.advance(30);
                ctx.state.addSkill(Skill.LUTHIERY, 0.8f);
                say(Lang.pick("Nowe klucze założone.", "New tuners fitted."));
                ctx.ui.refresh();
            }
        }));
        r1.add(ui.btn(Lang.pick("Szlifuj progi", "Dress the frets"), () -> {
            if (need(ItemType.FRET_FILE, ItemType.SANDPAPER)) {
                FretLevelGame game = new FretLevelGame(ui, g.part[GuitarState.FRETS], ctx.rng);
                play(Lang.pick("Szlifowanie progów", "Fret levelling"), game, (q, msg) -> {
                    use(ItemType.SANDPAPER, 0.2f);
                    g.part[GuitarState.FRETS] = Math.max(0.08f, Math.min(0.97f, 0.15f + 0.85f * q));
                    ctx.advance(60);
                    ctx.state.addSkill(Skill.LUTHIERY, 0.6f + 0.9f * q);
                    say(msg);
                    ctx.ui.refresh();
                });
            }
        }));
        t.add(r1).row();

        Table r2 = row();
        r2.add(ui.btn(Lang.pick("Poleruj", "Polish"), () -> {
            if (need(ItemType.POLISH)) {
                CoverageGame game = new CoverageGame(ui, CoverageGame.Kind.POLISH, g.finishColor);
                play(Lang.pick("Polerowanie", "Polishing"), game, (q, msg) -> {
                    use(ItemType.POLISH, 0.25f);
                    g.part[GuitarState.FINISH] = Math.min(0.97f, g.part[GuitarState.FINISH] + 0.3f * q);
                    ctx.advance(25);
                    ctx.state.addSkill(Skill.LUTHIERY, 0.2f);
                    say(msg);
                    ctx.ui.refresh();
                });
            }
        }));
        r2.add(ui.btn(Lang.pick("Klej pęknięcie", "Glue the crack"), () -> {
            if (need(ItemType.WOOD_GLUE)) {
                use(ItemType.WOOD_GLUE, 0.34f);
                g.crack = Math.max(0f, g.crack - 0.5f);
                g.part[GuitarState.BODY] = Math.min(0.95f, g.part[GuitarState.BODY] + 0.1f);
                ctx.advance(60);
                ctx.state.addSkill(Skill.CARPENTRY, 0.5f);
                say(Lang.pick("Pęknięcie sklejone i ściśnięte.", "Crack glued and clamped."));
                ctx.ui.refresh();
            }
        }));
        t.add(r2).row();

        t.add(ui.line(Lang.pick("Pomaluj korpus:", "Paint the body:"))).row();
        Table colors = row();
        addColor(colors, Lang.pick("Czerwony", "Red"), 0xB01818);
        addColor(colors, Lang.pick("Czarny", "Black"), 0x151515);
        addColor(colors, Lang.pick("Niebieski", "Blue"), 0x1840A0);
        addColor(colors, Lang.pick("Zielony", "Green"), 0x1E7A30);
        addColor(colors, Lang.pick("Żółty", "Yellow"), 0xD8B820);
        t.add(colors).row();
    }

    private void addColor(Table row, String label, final int rgb) {
        row.add(ctx.ui.btn(label, () -> {
            if (need(ItemType.SPRAY_PAINT, ItemType.SANDPAPER)) {
                CoverageGame game = new CoverageGame(ctx.ui, CoverageGame.Kind.PAINT, rgb);
                play(Lang.pick("Lakierowanie korpusu", "Painting the body"), game, (q, msg) -> {
                    use(ItemType.SPRAY_PAINT, 0.34f);
                    use(ItemType.SANDPAPER, 0.2f);
                    g.finishColor = rgb;
                    g.part[GuitarState.FINISH] = Math.max(0.1f, Math.min(0.97f, 0.2f + 0.8f * q));
                    ctx.advance(120);
                    ctx.state.addSkill(Skill.LUTHIERY, 0.4f + 0.8f * q);
                    say(msg);
                    ctx.ui.refresh();
                });
            }
        }));
    }

    private void practise() {
        if (g.installedCount() < 3) {
            say(Lang.pick("Potrzebujesz co najmniej 3 strun.", "You need at least 3 strings."));
            ctx.ui.refresh();
            return;
        }
        float play = GuitarSound.playability(g);
        float gain = 0.9f * (0.3f + play) * (1f - ctx.state.skill(Skill.GUITAR) / 120f);
        ctx.state.addSkill(Skill.GUITAR, gain);
        ctx.state.energy = Math.max(0f, ctx.state.energy - 6f);
        ctx.state.mood = Math.min(100f, ctx.state.mood + 3f);
        for (int i = 0; i < 6; i++) {
            if (g.installed[i]) {
                g.wear[i] = Math.min(1f, g.wear[i] + 0.01f);
            }
        }
        ctx.advance(60);
        GuitarSound.playProgression(ctx, "Em C G D", 100);
        say(Lang.pick("Ćwiczysz z nut. Gra na gitarze +" + String.format("%.1f", gain)
                        + (play < 0.5f ? " (gitara źle ustawiona, ćwiczenie mniej skuteczne)" : "")
                        + ". Na gryfie na ekranie nauczysz się szybciej.",
                "Practising from sheet. Guitar skill +" + String.format("%.1f", gain)
                        + (play < 0.5f ? " (poorly set up guitar, less effective)" : "")
                        + ". The on-screen fretboard teaches you faster."));
        ctx.ui.refresh();
    }
}
