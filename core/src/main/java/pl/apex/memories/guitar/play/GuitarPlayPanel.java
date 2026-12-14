package pl.apex.memories.guitar.play;

import java.util.ArrayList;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.audio.LiveGuitar;
import pl.apex.memories.game.GameContext;
import pl.apex.memories.gear.AmpPanel;
import pl.apex.memories.gear.Gear;
import pl.apex.memories.gear.Rig;
import pl.apex.memories.guitar.Fretboard;
import pl.apex.memories.guitar.GuitarSound;
import pl.apex.memories.guitar.GuitarState;
import pl.apex.memories.guitar.Riff;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.skills.Skill;
import pl.apex.memories.ui.Panel;

/**
 * Gra na gitarze: gryf na pełnym ekranie i cztery tryby —
 * swoboda (jam), nauka chwytów, ćwiczenie rytmu i nagrywanie własnych riffów.
 * Granie podnosi umiejętność mocniej niż samo „ćwicz godzinę”, ale zjada czas i siły.
 */
public class GuitarPlayPanel extends Panel implements FretboardActor.Listener {
    private static final int JAM = 0;
    private static final int CHORDS = 1;
    private static final int RHYTHM = 2;
    public static final int RECORD = 3;

    private static final String[] NAME_A_PL = {"Beton", "Deszcz", "Neon", "Rdza", "Dym", "Blok", "Asfalt", "Zmrok"};
    private static final String[] NAME_B_PL = {"riff", "temat", "motyw", "kawałek", "szkic"};

    private LiveGuitar live;
    private final FretboardActor board;
    private final NoteHighwayActor highway;
    private final Label info;
    private final Label status;

    private int mode = JAM;
    private float drive = 0f;
    private float timeAcc;
    private float practice;

    // nauka chwytów
    private final ArrayList<String> round = new ArrayList<String>();
    private int roundIdx;
    private int roundScore;
    private float chordTimer;
    private boolean chordHeld;

    // nagrywanie
    private boolean recording;
    private float recTime;
    private Riff rec;

    private float lastResultSkill;
    private int totalNotesPlayed;

    private final Panel backPanel;
    /** Pasek sterowania przewija się w bok; po odświeżeniu wraca na to samo miejsce. */
    private ScrollPane barPane;
    private float barScroll;

    public GuitarPlayPanel(GameContext ctx) {
        this(ctx, null);
    }

    public GuitarPlayPanel(GameContext ctx, Panel backPanel) {
        this(ctx, backPanel, JAM);
    }

    public GuitarPlayPanel(GameContext ctx, Panel backPanel, int startMode) {
        super(ctx);
        this.backPanel = backPanel;
        this.mode = startMode;
        board = new FretboardActor(ctx.ui, ctx.state.guitar, null);
        board.setListener(this);
        board.setLeftHanded(ctx.state.leftHanded);
        highway = new NoteHighwayActor(ctx.ui);
        info = ctx.ui.line("");
        status = ctx.ui.line("");
    }

    @Override
    public String title() {
        return Lang.pick("Gitara — gra", "Guitar — playing");
    }

    @Override
    public boolean fullscreen() {
        return true;
    }

    @Override
    public Panel back() {
        return backPanel;
    }

    /**
     * Dźwięk powstaje przy każdym otwarciu okna. Wcześniej powstawał raz w konstruktorze, a zamknięcie
     * (np. przejście do ekranu SPRZĘT) go wyłączało — po powrocie gitara milczała i ignorowała nowe ustawienia.
     */
    @Override
    public void onOpen() {
        live = new LiveGuitar();
        board.setLive(live);
        live.configure(ctx.state.rig, Gear.get(ctx.state.guitar.modelId), ctx.state.guitar);
        board.applyTone(drive);
        live.setVolume(0.95f);
        board.setPalmMute(board.isPalmMute());
        board.setVisibleStrings(ctx.state.boardStrings);
        board.shiftStrings(ctx.state.boardFirstString - board.getFirstString());
        board.setBendScale(ctx.state.bendScale);
    }

    /** Zmiana gałek wzmacniacza w trakcie gry: słychać od razu. */
    private void reconfigure() {
        live.configure(ctx.state.rig, Gear.get(ctx.state.guitar.modelId), ctx.state.guitar);
        board.applyTone(drive);
    }

    @Override
    public void onClose() {
        if (recording) {
            stopRecording();
        }
        live.dispose();
        ctx.state.leftHanded = board.isLeftHanded();
    }

    @Override
    public boolean chromeless() {
        return true;
    }

    @Override
    protected void build(Table t) {
        GuitarState g = ctx.state.guitar;
        float u = ctx.ui.u;
        t.clear();
        t.top();
        if (g.installedCount() < 3) {
            t.add(ctx.ui.text(Lang.pick("Na gitarze są tylko " + g.installedCount() + " struny. Najpierw złóż ją na stole roboczym.",
                    "The guitar has only " + g.installedCount() + " strings. Fit the rest at the workbench first."))).width(width()).row();
            return;
        }

        boolean boardTop = ctx.state.boardTop;
        if (boardTop) {
            t.add(board).grow().row();
        }
        if (mode == RHYTHM) {
            t.add(highway).growX().height(u * 1.2f).row();
        }
        if (ctx.state.boardBarHidden) {
            Table tiny = new Table();
            tiny.add(ctx.ui.btn(Lang.pick("POKAŻ PASEK", "SHOW BAR"), () -> {
                ctx.state.boardBarHidden = false;
                ctx.ui.refresh();
            })).left();
            t.add(tiny).left().row();
        } else {
            t.add(controls(u)).growX().row();
        }
        if (!boardTop) {
            t.add(board).grow().row();
        }
    }

    /** Jeden wąski pasek, który się przewija w bok — gryf dostaje prawie cały ekran. */
    private Table controls(float u) {
        Table row = new Table();
        row.defaults().pad(1.5f);
        row.add(ctx.ui.btn(Lang.pick("WYJDŹ", "EXIT"), () -> {
            if (backPanel != null) {
                ctx.open(backPanel);
            } else {
                ctx.ui.close();
            }
        }));
        row.add(ctx.ui.btn(Lang.pick("SWOBODA", "JAM"), () -> setMode(JAM)));
        row.add(ctx.ui.btn(Lang.pick("CHWYTY", "CHORDS"), () -> setMode(CHORDS)));
        row.add(ctx.ui.btn(Lang.pick("RYTM", "RHYTHM"), () -> setMode(RHYTHM)));
        row.add(ctx.ui.btn(Lang.pick("NAGRYWANIE", "RECORD"), () -> setMode(RECORD)));
        row.add(ctx.ui.btn(Lang.pick("SPRZĘT", "RIG"), () -> ctx.open(new AmpPanel(ctx, this))));

        // wzmacniacz pod ręką: gain i głośność od razu słychać
        final Rig rig = ctx.state.rig;
        row.add(ctx.ui.line(Lang.pick(" GAIN ", " GAIN ")));
        row.add(ctx.ui.btn("-", () -> knob(-0.1f, 0f)));
        row.add(ctx.ui.line(String.valueOf(Math.round(rig.gain * 10f))));
        row.add(ctx.ui.btn("+", () -> knob(0.1f, 0f)));
        row.add(ctx.ui.line(Lang.pick(" GŁOŚNOŚĆ ", " VOLUME ")));
        row.add(ctx.ui.btn("-", () -> knob(0f, -0.1f)));
        row.add(ctx.ui.line(String.valueOf(Math.round(rig.master * 10f))));
        row.add(ctx.ui.btn("+", () -> knob(0f, 0.1f)));

        for (final Rig.Slot slot : rig.pedals) {
            final Gear.Def gd = Gear.get(slot.id);
            if (gd == null) {
                continue;
            }
            row.add(ctx.ui.btn((slot.on ? "[x] " : "[ ] ") + gd.name(), () -> {
                slot.on = !slot.on;
                live.setPedalOn(gd.pedalId, slot.on);
                ctx.ui.refresh();
            }));
        }

        row.add(ctx.ui.btn(ctx.state.boardTop ? Lang.pick("GRYF: GÓRA", "NECK: TOP") : Lang.pick("GRYF: DÓŁ", "NECK: BOTTOM"), () -> {
            ctx.state.boardTop = !ctx.state.boardTop;
            ctx.ui.refresh();
        }));

        // rozmiar pola pod palec: mniej strun naraz = szerzej między nimi
        row.add(ctx.ui.line(Lang.pick(" STRUNY ", " STRINGS ")));
        row.add(ctx.ui.btn("-", () -> {
            board.setVisibleStrings(board.getVisibleStrings() - 1);
            ctx.state.boardStrings = board.getVisibleStrings();
            ctx.state.boardFirstString = board.getFirstString();
            ctx.ui.refresh();
        }));
        row.add(ctx.ui.line(board.getVisibleStrings() + "/6 "));
        row.add(ctx.ui.btn("+", () -> {
            board.setVisibleStrings(board.getVisibleStrings() + 1);
            ctx.state.boardStrings = board.getVisibleStrings();
            ctx.ui.refresh();
        }));
        if (board.getVisibleStrings() < 6) {
            row.add(ctx.ui.btn(GuitarState.NAMES[Math.min(5, board.getFirstString() + board.getVisibleStrings() - 1)] + " ^", () -> {
                board.shiftStrings(1);
                ctx.state.boardFirstString = board.getFirstString();
                ctx.ui.refresh();
            }));
            row.add(ctx.ui.btn("v " + GuitarState.NAMES[board.getFirstString()], () -> {
                board.shiftStrings(-1);
                ctx.state.boardFirstString = board.getFirstString();
                ctx.ui.refresh();
            }));
        }
        row.add(ctx.ui.btn(Lang.pick("BEND ", "BEND ") + String.format("%.1f", board.getBendScale()), () -> {
            float v = board.getBendScale() + 0.3f;
            board.setBendScale(v > 2.2f ? 0.6f : v);
            ctx.state.bendScale = board.getBendScale();
            ctx.ui.refresh();
        }));
        row.add(ctx.ui.btn(Lang.pick("SCHOWAJ PASEK", "HIDE BAR"), () -> {
            ctx.state.boardBarHidden = true;
            ctx.ui.refresh();
        }));
        row.add(ctx.ui.btn("<", () -> {
            board.shift(-1);
            ctx.ui.refresh();
        }));
        row.add(ctx.ui.line(Lang.pick(" próg ", " fret ") + (board.getFirstFret() + 1) + "-"
                + (board.getFirstFret() + board.getVisibleFrets()) + " "));
        row.add(ctx.ui.btn(">", () -> {
            board.shift(1);
            ctx.ui.refresh();
        }));
        row.add(ctx.ui.btn("-", () -> {
            board.setVisibleFrets(board.getVisibleFrets() - 1);
            ctx.ui.refresh();
        }));
        row.add(ctx.ui.btn("+", () -> {
            board.setVisibleFrets(board.getVisibleFrets() + 1);
            ctx.ui.refresh();
        }));
        final int barreFret = board.getFirstFret() + 1;
        row.add(ctx.ui.btn((board.isBarred(barreFret) ? "[x] " : "") + Lang.pick("BARRÉ ", "BARRE ") + barreFret, () -> {
            board.barre(barreFret);
            ctx.ui.refresh();
        }));
        row.add(ctx.ui.btn(Lang.pick("AKORD v", "STRUM v"), () -> board.strumAll(true, 0.9f)));
        row.add(ctx.ui.btn(Lang.pick("AKORD ^", "STRUM ^"), () -> board.strumAll(false, 0.8f)));
        row.add(ctx.ui.btn(board.isPalmMute() ? Lang.pick("TŁUM.: TAK", "MUTE: ON") : Lang.pick("TŁUM.: NIE", "MUTE: OFF"), () -> {
            board.setPalmMute(!board.isPalmMute());
            ctx.ui.refresh();
        }));
        row.add(ctx.ui.btn(board.isLeftHanded() ? Lang.pick("LEWORĘCZNY", "LEFT-HANDED") : Lang.pick("PRAWORĘCZNY", "RIGHT-HANDED"), () -> {
            board.setLeftHanded(!board.isLeftHanded());
            ctx.ui.refresh();
        }));

        if (mode == CHORDS) {
            row.add(ctx.ui.btn(Lang.pick("Nowa seria chwytów", "New chord round"), this::startChords));
        } else if (mode == RHYTHM) {
            row.add(ctx.ui.btn(Lang.pick("Łatwy", "Easy"), () -> startRhythm(70)));
            row.add(ctx.ui.btn(Lang.pick("Średni", "Medium"), () -> startRhythm(100)));
            row.add(ctx.ui.btn(Lang.pick("Szybki", "Fast"), () -> startRhythm(140)));
        } else if (mode == RECORD) {
            row.add(ctx.ui.btn(recording ? Lang.pick("ZATRZYMAJ", "STOP") : Lang.pick("NAGRYWAJ", "RECORD"), () -> {
                if (recording) {
                    stopRecording();
                } else {
                    startRecording();
                }
                ctx.ui.refresh();
            }));
            for (final Riff r : ctx.state.riffs) {
                row.add(ctx.ui.btn(Lang.pick("Odtwórz: ", "Play: ") + r.name, () -> playback(r)));
            }
        }
        row.add(info).padLeft(u * 0.15f);
        row.add(status).padLeft(u * 0.15f);

        ScrollPane sp = new ScrollPane(row, new ScrollPane.ScrollPaneStyle());
        sp.setScrollingDisabled(false, true);
        sp.setOverscroll(false, false);
        sp.setFadeScrollBars(false);
        sp.layout();
        sp.setScrollX(barScroll);
        sp.updateVisualScroll();
        barPane = sp;
        Table bar = new Table();
        bar.setBackground(ctx.ui.bg(0.07f, 0.08f, 0.10f, 0.92f));
        bar.add(sp).growX();
        return bar;
    }

    /** Gałki wzmacniacza z panelu gry. */
    private void knob(float dGain, float dMaster) {
        Rig rig = ctx.state.rig;
        rig.gain = Math.max(0f, Math.min(1f, rig.gain + dGain));
        rig.master = Math.max(0f, Math.min(1f, rig.master + dMaster));
        reconfigure();
        ctx.ui.refresh();
    }

    private void setMode(int m) {
        mode = m;
        board.setHint(null);
        if (m == CHORDS && round.isEmpty()) {
            startChords();
        }
        ctx.ui.refresh();
    }

    // --- nauka chwytów ---

    private void startChords() {
        round.clear();
        float skill = ctx.state.skill(Skill.GUITAR);
        String[] easy = {"Em", "Am", "E5", "A5", "D5", "G5"};
        String[] mid = {"E", "A", "D", "G", "C", "Dm"};
        String[] hard = {"F", "B5", "Fis-moll", "A7", "E7", "Cis-moll"};
        for (int i = 0; i < 8; i++) {
            String[] pool = skill < 25f ? easy : skill < 55f ? (i % 2 == 0 ? easy : mid) : (i % 3 == 0 ? mid : hard);
            round.add(pool[ctx.rng.nextInt(pool.length)]);
        }
        roundIdx = 0;
        roundScore = 0;
        chordTimer = 0f;
        chordHeld = false;
        applyHint();
        ctx.ui.refresh();
    }

    private void applyHint() {
        if (mode == CHORDS && roundIdx < round.size()) {
            Fretboard.Shape s = Fretboard.shape(round.get(roundIdx));
            if (s != null) {
                board.setHint(s.frets);
                int base = Math.max(0, s.base - 1);
                board.shift(base - board.getFirstFret());
            }
        } else {
            board.setHint(null);
        }
    }

    private void checkChord() {
        if (roundIdx >= round.size()) {
            return;
        }
        Fretboard.Shape s = Fretboard.shape(round.get(roundIdx));
        if (s == null) {
            roundIdx++;
            return;
        }
        if (!Fretboard.matches(s, board.pressedFrets())) {
            return;
        }
        float bonus = chordTimer < 3f ? 1f : chordTimer < 6f ? 0.6f : 0.3f;
        roundScore += Math.round(bonus * 100);
        ctx.state.addSkill(Skill.GUITAR, 0.35f + 0.35f * bonus);
        roundIdx++;
        chordTimer = 0f;
        if (roundIdx >= round.size()) {
            float avg = roundScore / (float) round.size();
            ctx.toast(Lang.pick("Seria chwytów skończona: ", "Chord round finished: ") + Math.round(avg) + "/100");
            ctx.state.mood = Math.min(100f, ctx.state.mood + 3f);
            board.setHint(null);
        } else {
            applyHint();
        }
        ctx.ui.refresh();
    }

    // --- rytm ---

    private void startRhythm(int bpm) {
        ArrayList<NoteHighwayActor.Target> list = new ArrayList<NoteHighwayActor.Target>();
        int beat = Math.round(60000f / bpm);
        // pentatonika a-moll na dolnych strunach — brzmi jak riff, a nie jak ćwiczenie
        int[][] pent = {{0, 0}, {0, 3}, {1, 0}, {1, 2}, {2, 0}, {2, 2}, {3, 0}, {3, 2}};
        int t = 0;
        int bars = 8;
        for (int bar = 0; bar < bars; bar++) {
            int notesInBar = 4 + (bar % 2 == 1 ? 2 : 0);
            for (int i = 0; i < notesInBar; i++) {
                int[] p = pent[ctx.rng.nextInt(pent.length)];
                list.add(new NoteHighwayActor.Target(t, p[0], p[1]));
                t += beat / (notesInBar > 4 ? 2 : 1);
            }
        }
        highway.load(list);
        board.shift(-board.getFirstFret());
        board.setHint(null);
        status.setText(Lang.pick("Graj nuty, gdy dojdą do żółtej linii.", "Play the notes as they reach the yellow line."));
        ctx.ui.refresh();
    }

    // --- nagrywanie ---

    private void startRecording() {
        rec = new Riff();
        rec.bpm = 100;
        recTime = 0f;
        recording = true;
        ctx.toast(Lang.pick("Nagrywam. Graj.", "Recording. Play."));
    }

    private void stopRecording() {
        recording = false;
        if (rec == null || rec.notes.size() < 4) {
            ctx.toast(Lang.pick("Za mało nut, żeby to był riff.", "Too few notes to call that a riff."));
            rec = null;
            return;
        }
        rec.computeComplexity();
        rec.name = NAME_A_PL[ctx.rng.nextInt(NAME_A_PL.length)] + " " + NAME_B_PL[ctx.rng.nextInt(NAME_B_PL.length)];
        ctx.state.riffs.add(rec);
        ctx.state.addSkill(Skill.SONGWRITING, 1.2f);
        ctx.toast(Lang.pick("Zapisano riff „" + rec.name + "” (złożoność " + Math.round(rec.complexity) + ").",
                "Riff saved: \"" + rec.name + "\" (complexity " + Math.round(rec.complexity) + ")."));
        rec = null;
    }

    private void playback(Riff r) {
        GuitarState g = ctx.state.guitar;
        for (Riff.Note n : r.notes) {
            if (n.string < 0 || n.string > 5 || !g.installed[n.string]) {
                continue;
            }
            if (n.type == Riff.MUTE) {
                continue;
            }
            live.pluckDelayed(n.string, g.freq(n.string, Math.max(0, n.fret)), n.type == Riff.PLUCK ? 0.85f : 0.45f, n.t);
        }
        ctx.toast(Lang.pick("Odtwarzam: ", "Playing: ") + r.name);
    }

    // --- zdarzenia z gryfu ---

    @Override
    public void onNote(int string, int fret, int type) {
        totalNotesPlayed++;
        practice += 0.5f;
        if (recording && rec != null) {
            rec.notes.add(new Riff.Note((int) (recTime * 1000f), string, fret, type));
        }
        if (mode == RHYTHM && highway.isRunning() && (type == Riff.PLUCK || type == Riff.HAMMER)) {
            float acc = highway.play(string, fret);
            if (acc > 0f) {
                ctx.state.addSkill(Skill.GUITAR, 0.05f + 0.1f * acc);
            }
        }
        if (mode == CHORDS && type == Riff.PLUCK) {
            chordHeld = true;
        }
    }

    // --- co klatkę ---

    /** Liczba faktycznie zagranych dźwięków, używana do weryfikacji występu ulicznego. */
    public int notesPlayed() {
        return totalNotesPlayed;
    }

    @Override
    public void update(float dt) {
        if (barPane != null) {
            barScroll = barPane.getScrollX();
        }
        GuitarState g = ctx.state.guitar;
        if (g.installedCount() < 3) {
            return;
        }
        int broken = board.consumeBrokenString();
        if (broken >= 0) {
            ctx.toast(Lang.pick("Pękła struna " + GuitarState.NAMES[broken] + "! Za mocny bend na zużytej strunie. Założysz nową na stole roboczym.",
                    "The " + GuitarState.NAMES[broken] + " string snapped! Too hard a bend on a worn string. Fit a new one at the workbench."));
            ctx.ui.refresh();
        }
        if (recording) {
            recTime += dt;
        }
        timeAcc += dt;
        if (timeAcc >= 2f) {
            timeAcc -= 2f;
            ctx.advance(1);
            ctx.state.energy = Math.max(0f, ctx.state.energy - 0.12f);
            if (practice > 0f) {
                float play = GuitarSound.playability(g);
                ctx.state.addSkill(Skill.GUITAR, Math.min(0.5f, practice * 0.012f) * (0.4f + 0.6f * play));
                practice = 0f;
            }
        }
        if (mode == CHORDS) {
            chordTimer += dt;
            if (chordHeld) {
                chordHeld = false;
                checkChord();
            } else if (roundIdx < round.size() && chordTimer > 1.2f) {
                Fretboard.Shape want = Fretboard.shape(round.get(roundIdx));
                if (want != null && Fretboard.matches(want, board.pressedFrets())) {
                    checkChord();
                }
            }
        }

        StringBuilder sb = new StringBuilder();
        if (mode == JAM) {
            sb.append(Lang.pick("Lewa ręka: progi. Prawy pasek: szarpanie (przeciągnij = akord).",
                    "Left hand: frets. Right strip: picking (drag = strum)."));
        } else if (mode == CHORDS) {
            if (roundIdx < round.size()) {
                sb.append(Lang.pick("Chwyt ", "Chord ")).append(roundIdx + 1).append("/").append(round.size())
                        .append(": ").append(round.get(roundIdx)).append("   ").append(Lang.pick("wynik ", "score "))
                        .append(roundScore);
            } else {
                sb.append(Lang.pick("Seria skończona. Wynik: ", "Round finished. Score: ")).append(roundScore);
            }
        } else if (mode == RHYTHM) {
            sb.append(Lang.pick("Trafione ", "Hit ")).append(highway.hits()).append("/").append(highway.total())
                    .append(Lang.pick("  pudła ", "  missed ")).append(highway.misses())
                    .append(Lang.pick("  celność ", "  accuracy ")).append(Math.round(highway.accuracy() * 100)).append("%");
            if (!highway.isRunning() && highway.total() > 0 && lastResultSkill != highway.accuracy()) {
                lastResultSkill = highway.accuracy();
                float gain = highway.hits() * 0.08f + highway.accuracy() * 1.5f;
                ctx.state.addSkill(Skill.GUITAR, gain);
                ctx.state.mood = Math.min(100f, ctx.state.mood + (highway.accuracy() > 0.6f ? 4f : -1f));
                ctx.toast(Lang.pick("Ćwiczenie rytmu: gra na gitarze +", "Rhythm practice: guitar skill +")
                        + String.format("%.1f", gain));
            }
        } else {
            sb.append(recording ? Lang.pick("NAGRYWANIE ", "RECORDING ") + String.format("%.1f s", recTime)
                    : Lang.pick("Nagraj własny riff — potem użyjesz go w utworze.", "Record your own riff — you can use it in a song."));
            if (rec != null) {
                sb.append(Lang.pick("   nut: ", "   notes: ")).append(rec.notes.size());
            }
        }
        info.setText(sb.toString());
        String nowPlaying = board.chordName().isEmpty() ? board.noteName() : board.chordName();
        Gear.Def ampDef = Gear.get(ctx.state.rig.ampId);
        status.setText((nowPlaying.isEmpty() ? "" : "- " + nowPlaying + "   ")
                + Lang.pick("przez: ", "through: ")
                + (ampDef == null ? Lang.pick("brak pieca", "no amp") : ampDef.name())
                + Lang.pick("   umiejętność ", "   skill ") + Math.round(ctx.state.skill(Skill.GUITAR)));
        status.setColor(nowPlaying.isEmpty() ? Color.LIGHT_GRAY : Color.valueOf("ffe066"));
    }
}
