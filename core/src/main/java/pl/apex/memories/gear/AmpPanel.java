package pl.apex.memories.gear;

import java.util.ArrayList;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.audio.LiveGuitar;
import pl.apex.memories.audio.Pedal;
import pl.apex.memories.audio.Pedals;
import pl.apex.memories.game.GameContext;
import pl.apex.memories.guitar.GuitarState;
import pl.apex.memories.guitar.play.GuitarPlayPanel;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.ui.Panel;
import pl.apex.memories.ui.Ui;

/**
 * Kąt ze sprzętem w twoim pokoju: wzmacniacz, kolumna, przedwzmacniacz i kostki na podłodze.
 * Każda gałka naprawdę wchodzi do modelu dźwięku — przycisk POSŁUCHAJ gra akord przez ten zestaw.
 */
public class AmpPanel extends Panel {
    private LiveGuitar live;
    private final Panel backPanel;
    private int tab;

    public AmpPanel(GameContext ctx) {
        this(ctx, null);
    }

    public AmpPanel(GameContext ctx, Panel backPanel) {
        super(ctx);
        this.backPanel = backPanel;
    }

    @Override
    public void onOpen() {
        live = new LiveGuitar();
        apply();
    }

    @Override
    public String title() {
        return Lang.pick("Sprzęt: wzmacniacz, kolumna, kostki", "Rig: amp, cabinet, pedals");
    }

    @Override
    public Panel back() {
        return backPanel;
    }

    @Override
    public void onClose() {
        live.dispose();
    }

    private Rig rig() {
        return ctx.state.rig;
    }

    private void apply() {
        live.configure(rig(), Gear.get(ctx.state.guitar.modelId), ctx.state.guitar);
        live.setTone(0f, 0f, 0f, 0f);
    }

    private void changed() {
        apply();
        ctx.ui.refresh();
    }

    private void listen() {
        GuitarState g = ctx.state.guitar;
        int[] shape = {0, 2, 2, 0, 0, 0};
        for (int s = 0; s < 6; s++) {
            if (g.installed[s]) {
                live.pluckDelayed(s, g.freq(s, shape[s]), 0.9f, s * 24f);
            }
        }
    }

    private Table row() {
        Table r = new Table();
        r.defaults().pad(2f);
        return r;
    }

    /** Gałka: nazwa, pasek, mniej/więcej. */
    private void knob(Table t, String name, float value, final Setter set) {
        Table r = row();
        r.add(ctx.ui.line(name + "  " + Ui.bar(value) + " " + Math.round(value * 100) + "%")).width(width() * 0.52f).left();
        r.add(ctx.ui.btn("-", () -> {
            set.set(Math.max(0f, value - 0.1f));
            changed();
        }));
        r.add(ctx.ui.btn("+", () -> {
            set.set(Math.min(1f, value + 0.1f));
            changed();
        }));
        t.add(r).left().row();
    }

    private interface Setter {
        void set(float v);
    }

    @Override
    protected void build(Table t) {
        Ui ui = ctx.ui;
        final Rig rig = rig();
        t.defaults().left().pad(3f);

        Table tabs = row();
        tabs.add(ui.btn(Lang.pick("WZMACNIACZ", "AMP"), () -> {
            tab = 0;
            ctx.ui.refresh();
        }));
        tabs.add(ui.btn(Lang.pick("KOSTKI", "PEDALS"), () -> {
            tab = 1;
            ctx.ui.refresh();
        }));
        tabs.add(ui.btn(Lang.pick("GITARY", "GUITARS"), () -> {
            tab = 2;
            ctx.ui.refresh();
        }));
        tabs.add(ui.btn(Lang.pick("POSŁUCHAJ", "LISTEN"), this::listen));
        tabs.add(ui.btn(Lang.pick("GRAJ", "PLAY"), () -> ctx.open(new GuitarPlayPanel(ctx, backPanel))));
        t.add(tabs).row();

        Gear.Def amp = Gear.get(rig.ampId);
        t.add(ui.colored(Lang.pick("Tor: ", "Chain: ")
                + (amp == null ? Lang.pick("gitara bez wzmacniacza (słychać tylko struny)", "guitar with no amp (you only hear the strings)")
                : Gear.nameOf(rig.ampId) + (rig.cabId.isEmpty() ? "" : " + " + Gear.nameOf(rig.cabId))
                + (rig.preampId.isEmpty() ? "" : " + " + Gear.nameOf(rig.preampId)))
                + Lang.pick("   klasa toru ", "   rig class ") + Math.round(rig.quality() * 100) + "%", Color.YELLOW))
                .width(width()).row();

        if (tab == 0) {
            buildAmp(t, rig);
        } else if (tab == 1) {
            buildPedals(t, rig);
        } else {
            buildGuitars(t);
        }
    }

    private void buildAmp(Table t, final Rig rig) {
        Ui ui = ctx.ui;
        t.add(ui.line(Lang.pick("— Wzmacniacz —", "— Amp —"))).padTop(6f).row();
        Table amps = row();
        amps.add(ui.btn(Lang.pick("brak", "none"), () -> {
            rig.ampId = "";
            changed();
        }));
        for (final Gear.Def d : Gear.of(Gear.Kind.AMP)) {
            if (!ctx.state.hasGear(d.id)) {
                continue;
            }
            amps.add(ui.btn((rig.ampId.equals(d.id) ? "> " : "") + d.name(), () -> {
                rig.ampId = d.id;
                if (d.combo) {
                    rig.cabId = "";
                }
                changed();
            }));
        }
        t.add(amps).row();

        t.add(ui.line(Lang.pick("— Kolumna —", "— Cabinet —"))).padTop(6f).row();
        Table cabs = row();
        cabs.add(ui.btn(Lang.pick("wbudowana / brak", "built-in / none"), () -> {
            rig.cabId = "";
            changed();
        }));
        for (final Gear.Def d : Gear.of(Gear.Kind.CAB)) {
            if (!ctx.state.hasGear(d.id)) {
                continue;
            }
            cabs.add(ui.btn((rig.cabId.equals(d.id) ? "> " : "") + d.name(), () -> {
                rig.cabId = d.id;
                changed();
            }));
        }
        t.add(cabs).row();

        t.add(ui.line(Lang.pick("— Przedwzmacniacz —", "— Preamp —"))).padTop(6f).row();
        Table pres = row();
        pres.add(ui.btn(Lang.pick("brak", "none"), () -> {
            rig.preampId = "";
            changed();
        }));
        for (final Gear.Def d : Gear.of(Gear.Kind.PREAMP)) {
            if (!ctx.state.hasGear(d.id)) {
                continue;
            }
            pres.add(ui.btn((rig.preampId.equals(d.id) ? "> " : "") + d.name(), () -> {
                rig.preampId = d.id;
                changed();
            }));
        }
        t.add(pres).row();

        t.add(ui.line(Lang.pick("— Gałki —", "— Knobs —"))).padTop(6f).row();
        knob(t, Lang.pick("gain", "gain"), rig.gain, v -> rig.gain = v);
        knob(t, Lang.pick("bas", "bass"), rig.bass, v -> rig.bass = v);
        knob(t, Lang.pick("środek", "mid"), rig.mid, v -> rig.mid = v);
        knob(t, Lang.pick("góra", "treble"), rig.treble, v -> rig.treble = v);
        knob(t, Lang.pick("presence", "presence"), rig.presence, v -> rig.presence = v);
        knob(t, Lang.pick("master", "master"), rig.master, v -> rig.master = v);
        knob(t, Lang.pick("przetwornik (0 szyjka, 1 mostek)", "pickup (0 neck, 1 bridge)"), rig.pickup, v -> rig.pickup = v);
        knob(t, Lang.pick("głośność gitary", "guitar volume"), rig.volume, v -> rig.volume = v);
        t.add(ctx.ui.btn(rig.oversample ? Lang.pick("Dokładny przester: TAK (więcej pracy dla telefonu)", "Fine distortion: ON (heavier on the phone)")
                : Lang.pick("Dokładny przester: NIE", "Fine distortion: OFF"), () -> {
            rig.oversample = !rig.oversample;
            changed();
        })).padTop(4f).row();
    }

    private void buildPedals(Table t, final Rig rig) {
        Ui ui = ctx.ui;
        ArrayList<Gear.Def> owned = new ArrayList<Gear.Def>();
        for (Gear.Def d : Gear.of(Gear.Kind.PEDAL)) {
            if (ctx.state.hasGear(d.id)) {
                owned.add(d);
            }
        }
        if (owned.isEmpty()) {
            t.add(ui.text(Lang.pick("Nie masz żadnej kostki. Kupisz je w Rock-Polu przy Królowej Jadwigi.",
                    "You have no pedals. Rock-Pol on Królowej Jadwigi sells them."))).width(width()).row();
            return;
        }
        t.add(ui.text(Lang.pick("Kolejność na podłodze ma znaczenie: przester przed modulacją, delay na końcu.",
                "The order on the floor matters: drive before modulation, delay at the end."))).width(width()).row();
        for (final Gear.Def d : owned) {
            final Rig.Slot slot = rig.slot(d.id);
            Table r = row();
            r.add(ui.line((slot != null ? (slot.on ? "[x] " : "[ ] ") : "    ") + d.name())).width(width() * 0.45f).left();
            if (slot == null) {
                r.add(ui.btn(Lang.pick("Na podłogę", "Add"), () -> {
                    rig.pedals.add(new Rig.Slot(d.id));
                    changed();
                }));
            } else {
                r.add(ui.btn(slot.on ? Lang.pick("Wyłącz", "Off") : Lang.pick("Włącz", "On"), () -> {
                    slot.on = !slot.on;
                    changed();
                }));
                r.add(ui.btn("^", () -> {
                    int i = rig.pedals.indexOf(slot);
                    if (i > 0) {
                        rig.pedals.remove(i);
                        rig.pedals.add(i - 1, slot);
                    }
                    changed();
                }));
                r.add(ui.btn("v", () -> {
                    int i = rig.pedals.indexOf(slot);
                    if (i >= 0 && i < rig.pedals.size() - 1) {
                        rig.pedals.remove(i);
                        rig.pedals.add(i + 1, slot);
                    }
                    changed();
                }));
                r.add(ui.btn(Lang.pick("Zdejmij", "Remove"), () -> {
                    rig.pedals.remove(slot);
                    changed();
                }));
            }
            t.add(r).row();
            if (slot != null) {
                Pedal proto = Pedals.create(d.pedalId);
                if (proto != null) {
                    if (slot.knobs == null || slot.knobs.length != proto.knobs.length) {
                        slot.knobs = new float[proto.knobs.length];
                        System.arraycopy(proto.knobs, 0, slot.knobs, 0, proto.knobs.length);
                    }
                    String[] names = proto.knobNames();
                    for (int i = 0; i < slot.knobs.length; i++) {
                        final int idx = i;
                        knob(t, "   " + names[i], slot.knobs[i], v -> slot.knobs[idx] = v);
                    }
                }
            }
        }
    }

    private void buildGuitars(Table t) {
        Ui ui = ctx.ui;
        GuitarState g = ctx.state.guitar;
        Gear.Def d = Gear.get(g.modelId);
        t.add(ui.line(Lang.pick("Grasz na: ", "Playing: ") + (d == null ? g.modelId : d.name()))).padTop(6f).row();
        if (d != null) {
            t.add(ui.text(d.description())).width(width()).row();
        }
        for (int i = 0; i < ctx.state.spare.size(); i++) {
            final int idx = i;
            GuitarState s = ctx.state.spare.get(i);
            Gear.Def sd = Gear.get(s.modelId);
            t.add(ui.btn(Lang.pick("Weź do ręki: ", "Pick up: ") + (sd == null ? s.modelId : sd.name())
                    + "  (" + s.installedCount() + Lang.pick(" strun)", " strings)"), () -> {
                ctx.state.switchGuitar(idx);
                ctx.toast(Lang.pick("Zmieniono gitarę.", "Guitar swapped."));
                changed();
            })).row();
        }
        if (ctx.state.spare.isEmpty()) {
            t.add(ui.text(Lang.pick("Masz tylko jedną gitarę. Następne stoją w Rock-Polu.",
                    "You only have one guitar. The others are waiting at Rock-Pol."))).width(width()).row();
        }
    }
}
