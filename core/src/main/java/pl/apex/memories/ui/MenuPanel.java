package pl.apex.memories.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.save.SaveManager;

/** Menu: zapis, język, jakość grafiki, nowa gra. */
public class MenuPanel extends Panel {
    private String message = "";
    private boolean confirmNew;

    public MenuPanel(GameContext ctx) {
        super(ctx);
    }

    @Override
    public String title() {
        return Lang.pick("Menu", "Menu");
    }

    @Override
    protected void build(Table t) {
        t.defaults().left().pad(5f);
        if (!message.isEmpty()) {
            t.add(ctx.ui.colored("> " + message, Color.YELLOW)).width(width()).row();
        }
        t.add(ctx.ui.btn(Lang.pick("Zapisz grę", "Save game"), () -> {
            message = SaveManager.save(ctx.state, ctx.focusX(), ctx.focusZ()) ? Lang.pick("Gra zapisana.", "Game saved.") : Lang.pick("Zapis nie powiódł się.", "Saving failed.");
            ctx.ui.refresh();
        })).row();
        t.add(ctx.ui.btn(Lang.pick("Język: ", "Language: ") + (Lang.isPolish() ? "polski → English" : "English → polski"), () -> {
            Lang.setLanguage(Lang.isPolish() ? Lang.Language.EN : Lang.Language.PL);
            ctx.ui.refresh();
        })).row();
        t.add(ctx.ui.btn(Lang.pick("Jakość grafiki: ", "Graphics quality: ") + ctx.quality.label(), () -> {
            ctx.quality = ctx.quality.next();
            ctx.player.setFar(ctx.quality.farPlane);
            ctx.ui.refresh();
        })).row();
        t.add(ctx.ui.btn(confirmNew ? Lang.pick("Na pewno? Dotknij jeszcze raz — zapis zostanie skasowany", "Sure? Tap again — the save will be deleted")
                : Lang.pick("Nowa gra", "New game"), () -> {
            if (confirmNew) {
                SaveManager.delete();
                message = Lang.pick("Zapis skasowany. Zamknij i uruchom grę ponownie.", "Save deleted. Close and restart the game.");
                confirmNew = false;
            } else {
                confirmNew = true;
            }
            ctx.ui.refresh();
        })).row();
    }
}
