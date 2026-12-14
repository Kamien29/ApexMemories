package pl.apex.memories.world;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Random;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.TextureData;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.glutils.PixmapTextureData;

import pl.apex.memories.localization.Lang;

/**
 * Tekstury generowane w kodzie (beton, cegła, asfalt, deski…), żeby świat wyglądał jak prawdziwy,
 * a gra nie potrzebowała plików graficznych. Wszystkie są „zarządzane": przeżywają wstrzymanie aplikacji.
 */
public final class Textures {
    public enum Kind {
        ASPHALT, PAVEMENT, BRICK, PLASTER, PANEL, FACADE, SHOPFRONT, ROOF, WOOD_FLOOR, TILES, WALLPAPER,
        GRASS, METAL, DIRT, CARPET, DOOR, CONCRETE, LINOLEUM, WOOD
    }

    private static final EnumMap<Kind, Texture> CACHE = new EnumMap<Kind, Texture>(Kind.class);
    private static final ArrayList<Texture> SIGNS = new ArrayList<Texture>();
    private static BitmapFont signFont;
    private static Pixmap glyphs;

    private Textures() {
    }

    public static Texture get(Kind k) {
        Texture t = CACHE.get(k);
        if (t == null) {
            com.badlogic.gdx.files.FileHandle custom = com.badlogic.gdx.Gdx.files.internal("textures/" + k.name().toLowerCase() + ".png");
            t = make(custom.exists() ? new Pixmap(custom) : generate(k));
            CACHE.put(k, t);
        }
        return t;
    }

    private static Texture make(Pixmap p) {
        Texture t = new Texture(new PixmapTextureData(p, null, true, false, true));
        t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        t.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
        return t;
    }

    private static int c(int v) {
        return Math.max(0, Math.min(255, v));
    }

    private static int rgba(int r, int g, int b) {
        return (c(r) << 24) | (c(g) << 16) | (c(b) << 8) | 0xff;
    }

    private static void noisy(Pixmap p, Random r, int br, int bg, int bb, int amp) {
        for (int y = 0; y < p.getHeight(); y++) {
            for (int x = 0; x < p.getWidth(); x++) {
                int j = r.nextInt(amp * 2 + 1) - amp;
                p.drawPixel(x, y, rgba(br + j, bg + j, bb + j));
            }
        }
    }

    private static void rect(Pixmap p, int x, int y, int w, int h, int r, int g, int b) {
        p.setColor(rgba(r, g, b));
        p.fillRectangle(x, y, w, h);
    }

    private static Pixmap generate(Kind k) {
        Random r = new Random(k.ordinal() * 7919L + 13);
        Pixmap p;
        switch (k) {
            case ASPHALT:
                p = new Pixmap(128, 128, Pixmap.Format.RGBA8888);
                noisy(p, r, 58, 58, 62, 12);
                for (int i = 0; i < 160; i++) {
                    int v = 95 + r.nextInt(40);
                    p.drawPixel(r.nextInt(128), r.nextInt(128), rgba(v, v, v + 3));
                }
                return p;
            case PAVEMENT:
                p = new Pixmap(128, 128, Pixmap.Format.RGBA8888);
                for (int sy = 0; sy < 2; sy++) {
                    for (int sx = 0; sx < 2; sx++) {
                        int tone = r.nextInt(16) - 8;
                        for (int y = 0; y < 64; y++) {
                            for (int x = 0; x < 64; x++) {
                                int j = r.nextInt(9) - 4;
                                p.drawPixel(sx * 64 + x, sy * 64 + y, rgba(152 + tone + j, 150 + tone + j, 144 + tone + j));
                            }
                        }
                    }
                }
                rect(p, 0, 0, 128, 2, 92, 90, 86);
                rect(p, 0, 64, 128, 2, 92, 90, 86);
                rect(p, 0, 0, 2, 128, 92, 90, 86);
                rect(p, 64, 0, 2, 128, 92, 90, 86);
                return p;
            case BRICK:
                p = new Pixmap(128, 128, Pixmap.Format.RGBA8888);
                rect(p, 0, 0, 128, 128, 190, 184, 172);
                for (int row = 0; row < 16; row++) {
                    int off = (row % 2) * 8;
                    for (int col = -1; col < 8; col++) {
                        int v = r.nextInt(36) - 18;
                        int bx = col * 16 + off;
                        for (int y = 1; y < 8; y++) {
                            for (int x = 1; x < 16; x++) {
                                int px = bx + x;
                                if (px >= 0 && px < 128) {
                                    int j = r.nextInt(11) - 5;
                                    p.drawPixel(px, row * 8 + y, rgba(150 + v + j, 70 + v / 2 + j, 54 + v / 2 + j));
                                }
                            }
                        }
                    }
                }
                return p;
            case PLASTER:
                p = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
                noisy(p, r, 205, 196, 172, 6);
                return p;
            case PANEL:
                p = new Pixmap(128, 128, Pixmap.Format.RGBA8888);
                noisy(p, r, 170, 168, 160, 8);
                rect(p, 0, 0, 128, 2, 120, 118, 112);
                rect(p, 0, 0, 2, 128, 120, 118, 112);
                rect(p, 64, 0, 1, 128, 140, 138, 132);
                return p;
            case FACADE:
                return facade(r);
            case SHOPFRONT:
                return shopfront();
            case ROOF:
                p = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
                noisy(p, r, 70, 70, 72, 7);
                return p;
            case WOOD_FLOOR:
                p = new Pixmap(128, 128, Pixmap.Format.RGBA8888);
                for (int row = 0; row < 8; row++) {
                    int endAt = r.nextInt(128);
                    for (int seg = 0; seg < 2; seg++) {
                        int v = r.nextInt(30) - 15;
                        int x0 = seg == 0 ? 0 : endAt;
                        int x1 = seg == 0 ? endAt : 128;
                        for (int y = 0; y < 16; y++) {
                            for (int x = x0; x < x1; x++) {
                                int j = r.nextInt(7) - 3;
                                int grain = (x / 3 + row) % 5 == 0 ? -6 : 0;
                                p.drawPixel(x, row * 16 + y, y == 0 ? rgba(70, 45, 25) : rgba(150 + v + j + grain, 102 + v + j + grain, 62 + v + j + grain));
                            }
                        }
                        if (endAt > 0 && endAt < 128) {
                            rect(p, endAt, row * 16, 1, 16, 70, 45, 25);
                        }
                    }
                }
                return p;
            case TILES:
                p = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
                for (int ty = 0; ty < 4; ty++) {
                    for (int tx = 0; tx < 4; tx++) {
                        int v = r.nextInt(8) - 4;
                        rect(p, tx * 16, ty * 16, 16, 16, 224 + v, 228 + v, 228 + v);
                    }
                }
                for (int i = 0; i < 64; i += 16) {
                    rect(p, i, 0, 1, 64, 165, 165, 160);
                    rect(p, 0, i, 64, 1, 165, 165, 160);
                }
                return p;
            case WALLPAPER:
                p = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
                for (int x = 0; x < 64; x++) {
                    boolean stripe = (x / 8) % 2 == 0;
                    for (int y = 0; y < 64; y++) {
                        int j = r.nextInt(5) - 2;
                        p.drawPixel(x, y, stripe ? rgba(214 + j, 200 + j, 165 + j) : rgba(224 + j, 212 + j, 178 + j));
                    }
                }
                return p;
            case GRASS:
                // wczesna jesień: trawa już przyschnięta, kępy żółte i rude, trochę opadłych liści
                p = new Pixmap(128, 128, Pixmap.Format.RGBA8888);
                noisy(p, r, 84, 92, 48, 14);
                for (int i = 0; i < 26; i++) {
                    rect(p, r.nextInt(120), r.nextInt(120), 6 + r.nextInt(14), 6 + r.nextInt(14),
                            104 + r.nextInt(26), 96 + r.nextInt(20), 46);
                }
                for (int i = 0; i < 14; i++) {
                    rect(p, r.nextInt(124), r.nextInt(124), 3 + r.nextInt(4), 2 + r.nextInt(3),
                            126 + r.nextInt(30), 78 + r.nextInt(22), 34);
                }
                for (int i = 0; i < 10; i++) {
                    rect(p, r.nextInt(120), r.nextInt(120), 7 + r.nextInt(9), 7 + r.nextInt(9), 62, 78, 40);
                }
                return p;
            case METAL:
                p = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
                for (int x = 0; x < 64; x++) {
                    int line = (x % 6 < 2) ? -18 : 0;
                    for (int y = 0; y < 64; y++) {
                        int j = r.nextInt(5) - 2;
                        p.drawPixel(x, y, rgba(122 + line + j, 128 + line + j, 132 + line + j));
                    }
                }
                return p;
            case DIRT:
                p = new Pixmap(128, 128, Pixmap.Format.RGBA8888);
                noisy(p, r, 102, 84, 62, 16);
                for (int i = 0; i < 90; i++) {
                    int v = 120 + r.nextInt(50);
                    p.drawPixel(r.nextInt(128), r.nextInt(128), rgba(v, v - 8, v - 20));
                }
                return p;
            case CARPET:
                p = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
                noisy(p, r, 122, 62, 56, 10);
                return p;
            case DOOR:
                p = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
                for (int x = 0; x < 64; x++) {
                    for (int y = 0; y < 64; y++) {
                        int j = r.nextInt(7) - 3 + ((x / 2) % 3 == 0 ? -5 : 0);
                        p.drawPixel(x, y, rgba(112 + j, 72 + j, 42 + j));
                    }
                }
                rect(p, 10, 8, 44, 22, 92, 58, 32);
                rect(p, 10, 36, 44, 22, 92, 58, 32);
                return p;
            case WOOD:
                p = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
                for (int y = 0; y < 64; y++) {
                    int line = (y % 9 < 2) ? -14 : 0;
                    for (int x = 0; x < 64; x++) {
                        int j = r.nextInt(7) - 3;
                        p.drawPixel(x, y, rgba(128 + line + j, 88 + line + j, 52 + line + j));
                    }
                }
                return p;
            case LINOLEUM:
                p = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
                noisy(p, r, 170, 165, 150, 5);
                for (int i = 0; i < 80; i++) {
                    int v = 140 + r.nextInt(50);
                    p.drawPixel(r.nextInt(64), r.nextInt(64), rgba(v, v - 4, v - 14));
                }
                return p;
            default:
                p = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
                noisy(p, r, 150, 150, 145, 10);
                return p;
        }
    }

    /** Płyta elewacyjna bloku 3,0 × 2,8 m z oknem. */
    private static Pixmap facade(Random r) {
        Pixmap p = new Pixmap(256, 256, Pixmap.Format.RGBA8888);
        noisy(p, r, 196, 190, 176, 6);
        rect(p, 0, 0, 2, 256, 150, 146, 136);
        rect(p, 0, 0, 256, 2, 150, 146, 136);
        rect(p, 66, 48, 124, 138, 226, 226, 222);
        for (int y = 54; y < 180; y++) {
            for (int x = 72; x < 184; x++) {
                int shade = 58 + (y - 54) * 30 / 126;
                int streak = ((x - y) % 40 + 40) % 40 < 7 ? 24 : 0;
                p.drawPixel(x, y, rgba(shade + streak, shade + 14 + streak, shade + 34 + streak));
            }
        }
        rect(p, 72, 54, 42, 126, 205, 190, 160);
        rect(p, 126, 54, 4, 126, 226, 226, 222);
        rect(p, 60, 186, 136, 6, 140, 138, 130);
        return p;
    }

    private static Pixmap shopfront() {
        Pixmap p = new Pixmap(256, 256, Pixmap.Format.RGBA8888);
        rect(p, 0, 0, 256, 256, 48, 46, 50);
        for (int y = 30; y < 200; y++) {
            for (int x = 10; x < 246; x++) {
                int shade = 86 + (y - 30) * 38 / 170;
                int streak = ((x - y) % 70 + 70) % 70 < 10 ? 18 : 0;
                p.drawPixel(x, y, rgba(shade + streak, shade + 24 + streak, shade + 40 + streak));
            }
        }
        rect(p, 10, 170, 236, 30, 205, 186, 150);
        rect(p, 124, 30, 8, 170, 48, 46, 50);
        rect(p, 0, 200, 256, 56, 72, 64, 58);
        return p;
    }

    /** Szyld z napisem: biały tekst na kolorowym tle, rysowany wbudowaną czcionką (bez polskich liter). */
    public static Texture sign(String text, int bgRgb) {
        if (signFont == null) {
            signFont = new BitmapFont();
            Texture page = signFont.getRegion().getTexture();
            TextureData td = page.getTextureData();
            if (!td.isPrepared()) {
                td.prepare();
            }
            glyphs = td.consumePixmap();
        }
        String s = Lang.stripDiacritics(text);
        BitmapFont.BitmapFontData d = signFont.getData();
        int w = 512;
        int h = 128;
        Pixmap p = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        rect(p, 0, 0, w, h, (bgRgb >> 16) & 255, (bgRgb >> 8) & 255, bgRgb & 255);
        rect(p, 0, 0, w, 6, 240, 240, 235);
        rect(p, 0, h - 6, w, 6, 240, 240, 235);
        int scale = 5;
        float adv;
        do {
            adv = 0f;
            for (int i = 0; i < s.length(); i++) {
                BitmapFont.Glyph g = d.getGlyph(s.charAt(i));
                if (g != null) {
                    adv += g.xadvance * scale;
                }
            }
            if (adv > w - 40) {
                scale--;
            }
        } while (adv > w - 40 && scale > 1);
        float x = (w - adv) / 2f;
        float baseline = h / 2f + d.capHeight * scale / 2f;
        for (int i = 0; i < s.length(); i++) {
            BitmapFont.Glyph g = d.getGlyph(s.charAt(i));
            if (g == null) {
                continue;
            }
            if (g.width > 0 && g.height > 0) {
                int dx = Math.round(x + g.xoffset * scale);
                int dy = Math.round(baseline - (g.yoffset + g.height) * scale);
                p.drawPixmap(glyphs, g.srcX, g.srcY, g.width, g.height, dx, dy, g.width * scale, g.height * scale);
            }
            x += g.xadvance * scale;
        }
        Texture t = make(p);
        SIGNS.add(t);
        return t;
    }

    public static void dispose() {
        for (Texture t : CACHE.values()) {
            t.dispose();
        }
        CACHE.clear();
        for (Texture t : SIGNS) {
            t.dispose();
        }
        SIGNS.clear();
        if (signFont != null) {
            signFont.dispose();
            signFont = null;
            glyphs = null;
        }
    }
}
