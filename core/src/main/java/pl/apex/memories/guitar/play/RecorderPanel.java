package pl.apex.memories.guitar.play;

import java.util.ArrayList;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.audio.LiveGuitar;
import pl.apex.memories.game.GameContext;
import pl.apex.memories.gear.Gear;
import pl.apex.memories.guitar.GuitarState;
import pl.apex.memories.guitar.MidiExport;
import pl.apex.memories.guitar.Riff;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.ui.Panel;

/**
 * Magnetofon na stoliku w twoim pokoju: tu lądują melodie zagrane na gryfie.
 * Każde nagranie można odsłuchać, zapisać jako prawdziwy plik MIDI (i tabulaturę tekstową)
 * albo skasować. Nagrywa się na gryfie — przycisk otwiera go od razu w trybie nagrywania.
 */
public class RecorderPanel extends Panel {
    private LiveGuitar live;
    private final Panel backPanel;
    private String message = "";

    public RecorderPanel(GameContext ctx) {
        this(ctx, null);
    }

    public RecorderPanel(GameContext ctx, Panel backPanel) {
        super(ctx);
        this.backPanel = backPanel;
    }

    @Override
    public void onOpen() {
        live = new LiveGuitar();
        live.configure(ctx.state.rig, Gear.get(ctx.state.guitar.modelId), ctx.state.guitar);
        live.setVolume(0.9f);
    }

    @Override
    public String title() {
        return Lang.pick("Magnetofon — twoje nagrania", "Tape recorder — your recordings");
    }

    @Override
    public Panel back() {
        return backPanel;
    }

    @Override
    public void onClose() {
        live.dispose();
    }

    private void playback(Riff r) {
        GuitarState g = ctx.state.guitar;
        live.muteAll();
        for (Riff.Note n : r.notes) {
            if (n.string < 0 || n.string > 5 || !g.installed[n.string] || n.type == Riff.MUTE) {
                continue;
            }
            live.pluckDelayed(n.string, g.freq(n.string, Math.max(0, n.fret)),
                    n.type == Riff.PLUCK ? 0.9f : 0.5f, n.t);
        }
        message = Lang.pick("Odtwarzam: ", "Playing: ") + r.name;
        ctx.ui.refresh();
    }

    @Override
    protected void build(Table t) {
        t.defaults().left().pad(3f);
        t.add(ctx.ui.btn(Lang.pick("NAGRAJ NOWY RIFF (gryf)", "RECORD A NEW RIFF (fretboard)"),
                () -> ctx.open(new GuitarPlayPanel(ctx, this, GuitarPlayPanel.RECORD)))).padBottom(4f).row();
        if (!message.isEmpty()) {
            t.add(ctx.ui.colored("> " + message, Color.YELLOW)).width(width()).row();
        }
        if (ctx.state.riffs.isEmpty()) {
            t.add(ctx.ui.text(Lang.pick("Taśma jest pusta. Zagraj coś na gryfie w trybie NAGRYWANIE, "
                            + "a melodia wyląduje tutaj — razem z tym, które struny i progi naciskałeś.",
                    "The tape is empty. Play something on the fretboard in RECORD mode and the melody lands here, "
                            + "together with the strings and frets you pressed."))).width(width()).row();
            return;
        }
        t.add(ctx.ui.text(Lang.pick("Zapis MIDI zapisuje prawdziwy plik .mid i tabulaturę .txt — otworzysz je "
                        + "w dowolnym programie muzycznym.",
                "Saving to MIDI writes a real .mid file and a .txt tab — open them in any music program."))).width(width()).row();
        for (final Riff r : new ArrayList<Riff>(ctx.state.riffs)) {
            t.add(ctx.ui.line(r.name + "   " + String.format("%.1f s", r.lengthMs() / 1000f)
                    + "   " + r.notes.size() + Lang.pick(" nut", " notes")
                    + Lang.pick("   złożoność ", "   complexity ") + Math.round(r.complexity))).padTop(5f).row();
            Table row = new Table();
            row.defaults().pad(2f);
            row.add(ctx.ui.btn(Lang.pick("Odtwórz", "Play"), () -> playback(r)));
            row.add(ctx.ui.btn(Lang.pick("Zapisz MIDI", "Save MIDI"), () -> {
                try {
                    String path = MidiExport.save(r);
                    message = Lang.pick("Zapisane: ", "Saved: ") + path;
                } catch (Exception e) {
                    message = Lang.pick("Nie udało się zapisać: ", "Could not save: ") + e.getMessage();
                }
                ctx.ui.refresh();
            }));
            row.add(ctx.ui.btn(Lang.pick("Tabulatura", "Tab"), () -> {
                message = MidiExport.toTab(r);
                ctx.ui.refresh();
            }));
            row.add(ctx.ui.btn(Lang.pick("Skasuj", "Delete"), () -> {
                ctx.state.riffs.remove(r);
                message = Lang.pick("Skasowane.", "Deleted.");
                ctx.ui.refresh();
            }));
            t.add(row).row();
        }
    }
}
