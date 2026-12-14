package pl.apex.memories.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;

import pl.apex.memories.localization.Lang;

/** Tworzy czcionkę HUD: z assets/fonts/main.ttf (polskie znaki) albo wbudowaną (bez ogonków). */
public final class FontFactory {
    private static final String POLISH_CHARS = "ąćęłńóśźżĄĆĘŁŃÓŚŹŻ—·„”×ÉéÈè°";

    private FontFactory() {
    }

    public static BitmapFont create(int sizePx) {
        FileHandle ttf = Gdx.files.internal("fonts/main.ttf");
        if (ttf.exists()) {
            FreeTypeFontGenerator generator = new FreeTypeFontGenerator(ttf);
            FreeTypeFontParameter p = new FreeTypeFontParameter();
            p.size = sizePx;
            p.characters = FreeTypeFontGenerator.DEFAULT_CHARS + POLISH_CHARS;
            p.borderWidth = Math.max(1f, sizePx / 16f);
            p.borderColor = Color.BLACK;
            p.minFilter = Texture.TextureFilter.Linear;
            p.magFilter = Texture.TextureFilter.Linear;
            BitmapFont font = generator.generateFont(p);
            generator.dispose();
            Lang.setAsciiFallback(false);
            return font;
        }
        BitmapFont font = new BitmapFont();
        font.getData().setScale(sizePx / 15f);
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        Lang.setAsciiFallback(true);
        return font;
    }
}
