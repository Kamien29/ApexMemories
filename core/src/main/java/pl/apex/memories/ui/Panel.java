package pl.apex.memories.ui;

import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.game.GameContext;

/** Okno modalne (ekwipunek, telefon, warsztat gitary…). refresh() buduje zawartość od nowa. */
public abstract class Panel {
    protected final GameContext ctx;
    public final Table content = new Table();

    protected Panel(GameContext ctx) {
        this.ctx = ctx;
        content.top().left();
    }

    public abstract String title();

    /** Okno na cały ekran, bez paska przewijania (gryf, minigry — tam przeciąganie jest sterowaniem). */
    public boolean fullscreen() {
        return false;
    }

    /** Bez ramy i paska tytułu: zawartość dotyka krawędzi ekranu (gryf gitary). */
    public boolean chromeless() {
        return false;
    }

    /** Okno, do którego wraca „zamknij” (null = po prostu zamknij). */
    public Panel back() {
        return null;
    }

    /** Wywoływane w każdej klatce, gdy okno jest otwarte. */
    public void update(float dt) {
    }

    protected abstract void build(Table t);

    public void refresh() {
        content.clear();
        build(content);
    }

    /** Wywoływane przy każdym otwarciu okna — także gdy to samo okno wraca po oknie podrzędnym. */
    public void onOpen() {
    }

    public void onClose() {
    }

    /** Szerokość tekstu w oknie (piksele). */
    protected float width() {
        return ctx.ui.panelWidth();
    }
}
