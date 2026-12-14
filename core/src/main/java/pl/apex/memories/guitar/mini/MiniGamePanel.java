package pl.apex.memories.guitar.mini;

import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.ui.Panel;

/** Okno minigry: instrukcja, pole roboczy na cały ekran i wynik. */
public class MiniGamePanel extends Panel {
    private final String title;
    private final MiniGame game;
    private final MiniGame.Done after;
    private final Label result;
    private final Panel backPanel;
    private boolean closed;

    public MiniGamePanel(GameContext ctx, String title, MiniGame game, final MiniGame.Done after) {
        this(ctx, title, game, after, null);
    }

    public MiniGamePanel(GameContext ctx, String title, MiniGame game, final MiniGame.Done after, Panel backPanel) {
        super(ctx);
        this.title = title;
        this.game = game;
        this.after = after;
        this.backPanel = backPanel;
        this.result = ctx.ui.line("");
        game.setDone(new MiniGame.Done() {
            @Override
            public void finished(float quality, String message) {
                result.setText(message);
                after.finished(quality, message);
            }
        });
    }

    @Override
    public String title() {
        return title;
    }

    @Override
    public boolean fullscreen() {
        return true;
    }

    @Override
    public Panel back() {
        return backPanel;
    }

    @Override
    protected void build(Table t) {
        t.clear();
        t.top();
        t.add(ctx.ui.text(game.instruction())).width(ctx.ui.panelWidth()).left().row();
        t.add(result).left().row();
        t.add(game).grow().row();
        Table ctl = new Table();
        ctl.defaults().pad(3f);
        if (game.canConfirm()) {
            ctl.add(ctx.ui.btn(Lang.pick("GOTOWE", "DONE"), () -> {
                game.confirm();
                ctx.ui.refresh();
            }));
        }
        ctl.add(ctx.ui.btn(backPanel == null ? Lang.pick("Zamknij", "Close") : Lang.pick("Wróć do stołu", "Back to the bench"), () -> {
            if (backPanel == null) {
                ctx.ui.close();
            } else {
                ctx.open(backPanel);
            }
        }));
        t.add(ctl).left().row();
    }

    @Override
    public void update(float dt) {
        game.update(dt);
        if (game.isFinished() && !closed) {
            closed = true;
        }
    }
}
