package pl.apex.memories.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

/** Wspólny interfejs: scena scene2d, style, przyciski i okna modalne. */
public class Ui implements Disposable {
    public final Stage stage = new Stage(new ScreenViewport());
    public final BitmapFont font;
    public final float u;
    public final TextureRegion white;
    /** Stała warstwa HUD (przyciski w rogach) — pod oknami modalnymi. */
    public final Table hud = new Table();

    private final Texture whiteTex;
    private final Pixmap whitePixmap;
    private final Label.LabelStyle labelStyle;
    private final TextButton.TextButtonStyle buttonStyle;
    private final ScrollPane.ScrollPaneStyle scrollStyle = new ScrollPane.ScrollPaneStyle();
    private Table modalRoot;
    private Panel modalPanel;
    private ScrollPane scrollTarget;
    private Table cornerClose;

    public Ui() {
        u = Gdx.graphics.getHeight() / 8f;
        font = FontFactory.create(Math.max(16, Gdx.graphics.getHeight() / 26));
        Pixmap pm = new Pixmap(2, 2, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE);
        pm.fill();
        whitePixmap = pm;
        whiteTex = new Texture(new com.badlogic.gdx.graphics.glutils.PixmapTextureData(pm, null, false, false, true));
        white = new TextureRegion(whiteTex);

        labelStyle = new Label.LabelStyle(font, Color.WHITE);
        buttonStyle = new TextButton.TextButtonStyle();
        buttonStyle.font = font;
        buttonStyle.up = bg(0.20f, 0.26f, 0.38f, 0.96f);
        buttonStyle.down = bg(0.36f, 0.48f, 0.68f, 1f);
        buttonStyle.disabled = bg(0.14f, 0.14f, 0.16f, 0.85f);
        buttonStyle.fontColor = Color.WHITE;
        buttonStyle.disabledFontColor = Color.GRAY;

        hud.setFillParent(true);
        stage.addActor(hud);
    }

    public Drawable bg(float r, float g, float b, float a) {
        return new TextureRegionDrawable(white).tint(new Color(r, g, b, a));
    }

    public float panelWidth() {
        return Gdx.graphics.getWidth() * 0.80f;
    }

    public Label text(String s) {
        Label l = new Label(s, labelStyle);
        l.setWrap(true);
        return l;
    }

    public Label line(String s) {
        return new Label(s, labelStyle);
    }

    public Label colored(String s, Color c) {
        Label l = text(s);
        l.setColor(c);
        return l;
    }

    public TextButton btn(String text, Runnable action) {
        return btn(text, true, action);
    }

    public TextButton btn(String text, boolean enabled, final Runnable action) {
        TextButton b = new TextButton(text, buttonStyle);
        b.pad(u * 0.10f, u * 0.25f, u * 0.10f, u * 0.25f);
        b.setDisabled(!enabled);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                action.run();
            }
        });
        return b;
    }

    public HoldButton holdBtn(String text, HoldButton.Release release) {
        HoldButton b = new HoldButton(text, buttonStyle, release);
        b.pad(u * 0.2f, u * 0.4f, u * 0.2f, u * 0.4f);
        return b;
    }

    /** Pasek w tekście: [######----]. */
    public static String bar(float v01) {
        int n = Math.round(Math.max(0f, Math.min(1f, v01)) * 10f);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < 10; i++) {
            sb.append(i < n ? '#' : '-');
        }
        return sb.append(']').toString();
    }

    // okna modalne

    public boolean isModal() {
        return modalRoot != null;
    }

    public void open(Panel p) {
        close();
        modalPanel = p;
        p.onOpen();
        p.refresh();
        float w = Gdx.graphics.getWidth();
        float h = Gdx.graphics.getHeight();

        if (p.chromeless()) {
            // bez ramy: zawartość dotyka krawędzi ekranu, a wyjście to mały krzyżyk w rogu
            modalRoot = new Table();
            modalRoot.setFillParent(true);
            modalRoot.setTouchable(Touchable.enabled);
            modalRoot.add(p.content).grow();
            stage.addActor(modalRoot);
            return;
        }

        Table frame = new Table();
        frame.setBackground(bg(0.07f, 0.08f, 0.11f, 0.97f));
        frame.pad(u * 0.2f);
        Table head = new Table();
        head.add(line(p.title())).expandX().left();
        final Panel self = p;
        head.add(btn("X", new Runnable() {
            @Override
            public void run() {
                Panel b = self.back();
                if (b != null) {
                    open(b);
                } else {
                    close();
                }
            }
        })).width(u);
        frame.add(head).growX().row();

        if (p.fullscreen()) {
            frame.add(p.content).grow().padTop(u * 0.05f);
        } else {
            ScrollPane sp = new ScrollPane(p.content, scrollStyle);
            sp.setScrollingDisabled(true, false);
            sp.setOverscroll(false, false);
            frame.add(sp).grow().padTop(u * 0.1f);
            scrollTarget = sp;
        }

        modalRoot = new Table();
        modalRoot.setFillParent(true);
        modalRoot.setTouchable(Touchable.enabled);
        modalRoot.setBackground(bg(0f, 0f, 0f, 0.55f));
        modalRoot.add(frame).width(p.fullscreen() ? w : w * 0.92f).height(p.fullscreen() ? h : h * 0.92f);
        stage.addActor(modalRoot);
        stage.setScrollFocus(scrollTarget);
    }

    /** Okno otwarte teraz (albo null). */
    public Panel current() {
        return modalPanel;
    }

    public void close() {
        scrollTarget = null;
        if (cornerClose != null) {
            cornerClose.remove();
            cornerClose = null;
        }
        if (modalRoot != null) {
            modalRoot.remove();
            modalRoot = null;
            Panel p = modalPanel;
            modalPanel = null;
            stage.setScrollFocus(null);
            if (p != null) {
                p.onClose();
            }
        }
    }

    /** Odbudowuje otwarte okno po zmianie stanu. */
    public void refresh() {
        if (modalPanel != null) {
            modalPanel.refresh();
        }
    }

    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
    }

    @Override
    public void dispose() {
        stage.dispose();
        font.dispose();
        whiteTex.dispose();
        whitePixmap.dispose();
    }
}
