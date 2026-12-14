package pl.apex.memories.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;

/**
 * Obraz końcowy: scena ląduje najpierw w buforze, a potem przechodzi przez własny shader —
 * poświata jasnych miejsc (lampy, niebo), barwienie pod porę dnia, winieta, ziarno i połysk mokrego asfaltu.
 * Jeśli shader albo bufor nie wstaną na danym telefonie, gra rysuje normalnie i nic się nie psuje.
 * Własny shader można podłożyć jako assets/shaders/post.frag.
 */
public class PostFx implements Disposable {
    private static final String VERT =
            "attribute vec4 a_position;\n"
                    + "attribute vec4 a_color;\n"
                    + "attribute vec2 a_texCoord0;\n"
                    + "uniform mat4 u_projTrans;\n"
                    + "varying vec4 v_color;\n"
                    + "varying vec2 v_texCoords;\n"
                    + "void main() {\n"
                    + "  v_color = a_color;\n"
                    + "  v_texCoords = a_texCoord0;\n"
                    + "  gl_Position = u_projTrans * a_position;\n"
                    + "}\n";

    private static final String FRAG =
            "#ifdef GL_ES\n"
                    + "precision mediump float;\n"
                    + "#endif\n"
                    + "varying vec4 v_color;\n"
                    + "varying vec2 v_texCoords;\n"
                    + "uniform sampler2D u_texture;\n"
                    + "uniform vec2 u_texel;\n"
                    + "uniform vec3 u_tint;\n"
                    + "uniform float u_bloom;\n"
                    + "uniform float u_vignette;\n"
                    + "uniform float u_grain;\n"
                    + "uniform float u_wet;\n"
                    + "uniform float u_autumn;\n"
                    + "uniform float u_time;\n"
                    + "float lum(vec3 c) { return dot(c, vec3(0.299, 0.587, 0.114)); }\n"
                    + "void main() {\n"
                    + "  vec3 base = texture2D(u_texture, v_texCoords).rgb;\n"
                    + "  vec3 glow = vec3(0.0);\n"
                    + "  if (u_bloom > 0.01) {\n"
                    + "    vec2 o = u_texel * 2.5;\n"
                    + "    vec3 s = texture2D(u_texture, v_texCoords + vec2( o.x,  o.y)).rgb;\n"
                    + "    s += texture2D(u_texture, v_texCoords + vec2(-o.x,  o.y)).rgb;\n"
                    + "    s += texture2D(u_texture, v_texCoords + vec2( o.x, -o.y)).rgb;\n"
                    + "    s += texture2D(u_texture, v_texCoords + vec2(-o.x, -o.y)).rgb;\n"
                    + "    s += texture2D(u_texture, v_texCoords + vec2( o.x * 2.0, 0.0)).rgb;\n"
                    + "    s += texture2D(u_texture, v_texCoords + vec2(-o.x * 2.0, 0.0)).rgb;\n"
                    + "    s /= 6.0;\n"
                    + "    glow = max(s - 0.70, 0.0) * u_bloom * 1.6;\n"
                    + "  }\n"
                    + "  vec3 c = base + glow;\n"
                    + "  float l = lum(c);\n"
                    + "  c = mix(vec3(l), c, 1.05 + 0.25 * u_wet);\n"
                    + "  c *= u_tint;\n"
                    + "  c.r += u_autumn * 0.045 * (1.0 - l);\n"
                    + "  c.g -= u_autumn * 0.012;\n"
                    + "  c.b -= u_autumn * 0.035;\n"
                    + "  c = pow(max(c, 0.0), vec3(0.96));\n"
                    + "  float contrast = 1.04 + 0.12 * u_wet;\n"
                    + "  c = (c - 0.5) * contrast + 0.5;\n"
                    + "  vec2 d = v_texCoords - 0.5;\n"
                    + "  float vig = 1.0 - u_vignette * dot(d, d) * 1.9;\n"
                    + "  c *= clamp(vig, 0.0, 1.0);\n"
                    + "  if (u_grain > 0.001) {\n"
                    + "    float n = fract(sin(dot(v_texCoords * 1024.0 + u_time, vec2(12.9898, 78.233))) * 43758.5453);\n"
                    + "    c += (n - 0.5) * u_grain;\n"
                    + "  }\n"
                    + "  gl_FragColor = vec4(clamp(c, 0.0, 1.0), 1.0) * v_color;\n"
                    + "}\n";

    private final SpriteBatch batch;
    private final Matrix4 proj = new Matrix4();
    private ShaderProgram shader;
    private FrameBuffer fbo;
    private boolean ok;
    private int width;
    private int height;
    private float time;

    public PostFx(int w, int h) {
        String frag = FRAG;
        FileHandle custom = Gdx.files.internal("shaders/post.frag");
        if (custom.exists()) {
            try {
                frag = custom.readString("UTF-8");
            } catch (Exception e) {
                frag = FRAG;
            }
        }
        ShaderProgram.pedantic = false;
        shader = new ShaderProgram(VERT, frag);
        if (!shader.isCompiled()) {
            Gdx.app.error("Apex", "Shader obrazu nie wstał: " + shader.getLog());
            shader.dispose();
            shader = new ShaderProgram(VERT, FRAG);
        }
        batch = new SpriteBatch(1);
        if (shader.isCompiled()) {
            batch.setShader(shader);
            ok = true;
        } else {
            Gdx.app.error("Apex", "Wbudowany shader obrazu też nie wstał — rysuję bez efektów.");
            shader.dispose();
            shader = null;
        }
        resize(w, h);
    }

    public boolean ready() {
        return ok && fbo != null;
    }

    public void resize(int w, int h) {
        if (!ok || w <= 0 || h <= 0) {
            return;
        }
        if (fbo != null && width == w && height == h) {
            return;
        }
        if (fbo != null) {
            fbo.dispose();
            fbo = null;
        }
        try {
            fbo = new FrameBuffer(Pixmap.Format.RGB888, w, h, true);
            fbo.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            width = w;
            height = h;
            proj.setToOrtho2D(0f, 0f, w, h);
            batch.setProjectionMatrix(proj);
        } catch (Exception e) {
            Gdx.app.error("Apex", "Bufor obrazu nie wstał — rysuję bez efektów.", e);
            ok = false;
            fbo = null;
        }
    }

    /** Od tego momentu scena 3D rysuje się do bufora. */
    public void begin() {
        if (ready()) {
            fbo.begin();
        }
    }

    /** Zamyka bufor i wyrzuca obraz na ekran przez shader. */
    public void end(Color tint, float bloom, float vignette, float grain, float wet, float dt, float autumn) {
        if (!ready()) {
            return;
        }
        fbo.end();
        time += dt;
        Gdx.gl.glDisable(GL20.GL_BLEND);
        Gdx.gl.glDepthMask(false);
        batch.begin();
        shader.setUniformf("u_texel", 1f / width, 1f / height);
        shader.setUniformf("u_tint", tint.r, tint.g, tint.b);
        shader.setUniformf("u_bloom", bloom);
        shader.setUniformf("u_vignette", vignette);
        shader.setUniformf("u_grain", grain);
        shader.setUniformf("u_wet", wet);
        shader.setUniformf("u_autumn", autumn);
        shader.setUniformf("u_time", time % 100f);
        batch.draw(fbo.getColorBufferTexture(), 0f, 0f, width, height, 0, 0, width, height, false, true);
        batch.end();
        Gdx.gl.glDepthMask(true);
    }

    @Override
    public void dispose() {
        if (fbo != null) {
            fbo.dispose();
        }
        batch.dispose();
        if (shader != null) {
            shader.dispose();
        }
    }
}
