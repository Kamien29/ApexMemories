package pl.apex.memories.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.BoxShapeBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.CylinderShapeBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.SphereShapeBuilder;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;

/**
 * Modele budowane w kodzie. Świat (ściany, chodniki, meble) stoi na jednym współdzielonym sześcianie,
 * żeby tysiące elementów nic nie kosztowały; to, na co się patrzy z bliska — samochód, człowiek, drzewo —
 * jest złożone z brył o prawdziwych proporcjach, ze skosami, walcami i kulami.
 */
public final class Models {
    private static final ModelBuilder BUILDER = new ModelBuilder();
    private static final long ATTR = Usage.Position | Usage.Normal;
    private static final long ATTR_TEX = Usage.Position | Usage.Normal | Usage.TextureCoordinates;
    private static Model unit;

    private Models() {
    }

    private static Material mat(Color c) {
        return new Material(ColorAttribute.createDiffuse(c));
    }

    /** Szyby przepuszczają świat otoczenia, także z perspektywy kabiny. */
    static final float GLASS_OPACITY = 0.19f;

    static Material glassMaterial() {
        return glassMat(0x6E8694, GLASS_OPACITY);
    }

    private static Material glassMat(int rgb, float alpha) {
        Material m = new Material(ColorAttribute.createDiffuse(rgb(rgb)));
        m.set(ColorAttribute.createSpecular(0.75f, 0.78f, 0.82f, 1f));
        m.set(com.badlogic.gdx.graphics.g3d.attributes.FloatAttribute.createShininess(96f));
        m.set(new BlendingAttribute(true, GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, alpha));
        return m;
    }

    private static Material shiny(Color c, float shininess, float spec) {
        Material m = new Material(ColorAttribute.createDiffuse(c));
        m.set(ColorAttribute.createSpecular(spec, spec, spec, 1f));
        m.set(com.badlogic.gdx.graphics.g3d.attributes.FloatAttribute.createShininess(shininess));
        return m;
    }

    private static Color rgb(int hex) {
        return new Color((hex << 8) | 0xff);
    }

    private static Model unitCube() {
        if (unit == null) {
            unit = BUILDER.createBox(1f, 1f, 1f, mat(Color.WHITE), ATTR);
        }
        return unit;
    }

    /** Pudło w kolorze, współdzielące jeden model; wymiary i położenie w macierzy instancji. */
    public static ModelInstance colored(float cx, float cy, float cz, float w, float h, float d, Color c) {
        ModelInstance i = new ModelInstance(unitCube());
        i.transform.setToTranslation(cx, cy, cz).scale(w, h, d);
        i.materials.first().set(ColorAttribute.createDiffuse(c));
        return i;
    }

    /** Miękki, półprzezroczysty cień pod przedmiotem. */
    public static ModelInstance shadow(float cx, float cz, float w, float d, float alpha) {
        ModelInstance i = colored(cx, 0.036f, cz, w, 0.004f, d, Color.BLACK);
        i.materials.first().set(new BlendingAttribute(true, GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, alpha));
        return i;
    }

    // --- bryły pomocnicze ---

    private static final Vector3 C000 = new Vector3();
    private static final Vector3 C010 = new Vector3();
    private static final Vector3 C100 = new Vector3();
    private static final Vector3 C110 = new Vector3();
    private static final Vector3 C001 = new Vector3();
    private static final Vector3 C011 = new Vector3();
    private static final Vector3 C101 = new Vector3();
    private static final Vector3 C111 = new Vector3();

    /**
     * Bryła o czterech różnych wysokościach i dwóch szerokościach — z tego robi się maskę,
     * pochyloną szybę i zwężający się dach, a nie z prostopadłościanu.
     *
     * @param xb,xf   tył i przód (oś X)
     * @param ybl,ybh dół i góra z tyłu
     * @param yfl,yfh dół i góra z przodu
     * @param zb,zf   połowa szerokości z tyłu i z przodu
     */
    private static void prism(MeshPartBuilder b, float xb, float xf,
                              float ybl, float ybh, float yfl, float yfh, float zb, float zf) {
        C000.set(xb, ybl, -zb);
        C010.set(xb, ybh, -zb);
        C100.set(xf, yfl, -zf);
        C110.set(xf, yfh, -zf);
        C001.set(xb, ybl, zb);
        C011.set(xb, ybh, zb);
        C101.set(xf, yfl, zf);
        C111.set(xf, yfh, zf);
        BoxShapeBuilder.build(b, C000, C010, C100, C110, C001, C011, C101, C111);
    }

    private static void box(MeshPartBuilder b, float cx, float cy, float cz, float w, float h, float d) {
        BoxShapeBuilder.build(b, cx, cy, cz, w, h, d);
    }

    private static final Matrix4 TMP = new Matrix4();

    /** Walec o zadanym środku: CylinderShapeBuilder umie tylko w środku układu, więc przesuwamy wierzchołki. */
    private static void cyl(MeshPartBuilder b, float cx, float cy, float cz, float diameter, float height, int div) {
        b.setVertexTransform(TMP.setToTranslation(cx, cy, cz));
        CylinderShapeBuilder.build(b, diameter, height, diameter, div);
        b.setVertexTransform(null);
    }

    private static Node node(float x, float y, float z) {
        Node n = BUILDER.node();
        n.translation.set(x, y, z);
        return n;
    }

    // --- Polonez Caro ---

    /**
     * FSO Polonez Caro 1.6 (1991–1997): długość 4,27 m, szerokość 1,65 m, wysokość 1,40 m,
     * rozstaw osi 2,51 m. Klinowa sylwetka, mocno pochylona szyba, krótka pokrywa z tyłu,
     * czarne zderzaki i listwy, prostokątne reflektory, wysokie lampy tylne.
     * Przód auta leży wzdłuż +X, środek modelu nad środkiem rozstawu osi.
     */
    public static Model car(int bodyRgb) {
        final float hw = 0.825f;
        final float sill = 0.34f;
        final float beltline = 0.86f;
        final float roof = 1.40f;
        Color body = rgb(bodyRgb);
        BUILDER.begin();

        MeshPartBuilder b = BUILDER.part("body", GL20.GL_TRIANGLES, ATTR, shiny(body, 24f, 0.35f));
        // dolna część nadwozia: od zderzaka do zderzaka, lekko zwężona z przodu
        prism(b, -2.06f, 2.06f, sill, beltline, sill + 0.02f, beltline - 0.04f, hw, hw - 0.03f);
        // maska: opada do przodu
        prism(b, 0.30f, 2.00f, beltline, beltline + 0.02f, 0.74f, 0.76f, hw - 0.02f, hw - 0.08f);
        // przednie błotniki i pas przedni
        prism(b, 1.86f, 2.08f, 0.40f, 0.76f, 0.42f, 0.70f, hw - 0.06f, hw - 0.14f);
        // tylna klapa (fastback): opada od dachu ku tyłowi
        prism(b, -2.02f, -0.92f, 0.86f, 1.00f, 1.14f, roof - 0.02f, hw - 0.04f, hw - 0.02f);
        // próg i listwa boczna
        box(b, 0f, sill - 0.06f, hw - 0.05f, 3.4f, 0.12f, 0.08f);
        box(b, 0f, sill - 0.06f, -(hw - 0.05f), 3.4f, 0.12f, 0.08f);

        // dach i słupki w kolorze nadwozia
        MeshPartBuilder r = BUILDER.part("roof", GL20.GL_TRIANGLES, ATTR, shiny(body, 24f, 0.3f));
        prism(r, -1.00f, 0.46f, roof - 0.06f, roof, roof - 0.06f, roof, hw - 0.10f, hw - 0.08f);
        // Słupki A, B i C są czterema wąskimi elementami przy bokach dachu.
        // Nie mogą tworzyć pełnej czerwonej ściany przez przednią ani tylną szybę.
        for (int side = -1; side <= 1; side += 2) {
            float z = side * (hw - 0.10f);
            prism(r, 0.42f, 0.96f, beltline, roof, beltline, beltline + 0.30f,
                    0.045f, 0.045f);
            // Wąskie boczne słupki A są ustawiane na zewnętrznych krawędziach.
            box(r, 0.70f, 1.11f, z, 0.10f, 0.52f, 0.075f);
            box(r, -0.22f, (beltline + roof) / 2f, z, 0.09f, roof - beltline, 0.07f);
            box(r, -0.96f, 1.14f, z, 0.10f, 0.48f, 0.075f);
        }

        // Szyby są osobnymi, cienkimi taflami. Przednia i tylna są pochylone zgodnie
        // z bryłą kabiny, dzięki czemu nie wyglądają jak czerwone, pełne ściany.
        MeshPartBuilder glass = BUILDER.part("glass", GL20.GL_TRIANGLES, ATTR, glassMaterial());
        prism(glass, 0.45f, 0.94f, 0.88f, 1.35f, 0.88f, 1.12f,
                hw - 0.16f, hw - 0.16f);
        box(glass, 0.12f, (beltline + roof) / 2f + 0.02f, hw - 0.085f, 0.62f, roof - beltline - 0.12f, 0.03f);
        box(glass, 0.12f, (beltline + roof) / 2f + 0.02f, -(hw - 0.085f), 0.62f, roof - beltline - 0.12f, 0.03f);
        box(glass, -0.56f, (beltline + roof) / 2f + 0.02f, hw - 0.085f, 0.60f, roof - beltline - 0.14f, 0.03f);
        box(glass, -0.56f, (beltline + roof) / 2f + 0.02f, -(hw - 0.085f), 0.60f, roof - beltline - 0.14f, 0.03f);
        // Tylna szyba jest pochylona na klapie i pozostaje wolna od bryły bagażnika.
        prism(glass, -1.68f, -1.08f, 1.00f, 1.16f, 1.12f, 1.34f,
                hw - 0.16f, hw - 0.16f);

        // Wnętrze widoczne przez szyby: dwa przednie fotele, tylna kanapa i deska.
        MeshPartBuilder cabin = BUILDER.part("visible_cabin", GL20.GL_TRIANGLES, ATTR, mat(rgb(0x51483E)));
        box(cabin, -0.16f, 0.66f, 0.36f, 0.48f, 0.58f, 0.40f);
        box(cabin, -0.16f, 0.66f, -0.36f, 0.48f, 0.58f, 0.40f);
        box(cabin, -1.18f, 0.64f, 0f, 0.38f, 0.48f, 1.24f);
        MeshPartBuilder dash = BUILDER.part("visible_dash", GL20.GL_TRIANGLES, ATTR, mat(rgb(0x24242A)));
        box(dash, 0.43f, 0.91f, 0f, 0.22f, 0.16f, 1.42f);

        // zderzaki, atrapa i listwy — czarny plastik
        MeshPartBuilder p = BUILDER.part("plastic", GL20.GL_TRIANGLES, ATTR, mat(rgb(0x1C1C1E)));
        prism(p, 1.92f, 2.14f, 0.34f, 0.60f, 0.36f, 0.56f, hw, hw - 0.05f);
        prism(p, -2.14f, -1.92f, 0.36f, 0.60f, 0.34f, 0.58f, hw - 0.05f, hw);
        box(p, 1.98f, 0.68f, 0f, 0.1f, 0.14f, 1.1f);
        for (int i = 0; i < 4; i++) {
            box(p, 2.0f, 0.64f + i * 0.03f, 0f, 0.06f, 0.012f, 1.05f);
        }
        box(p, 0f, 0.56f, hw + 0.01f, 3.2f, 0.07f, 0.03f);
        box(p, 0f, 0.56f, -(hw + 0.01f), 3.2f, 0.07f, 0.03f);
        // lusterka
        box(p, 0.78f, 0.95f, hw + 0.06f, 0.16f, 0.10f, 0.10f);
        box(p, 0.78f, 0.95f, -(hw + 0.06f), 0.16f, 0.10f, 0.10f);
        // klamki
        box(p, 0.30f, 0.80f, hw + 0.01f, 0.16f, 0.04f, 0.03f);
        box(p, -0.52f, 0.80f, hw + 0.01f, 0.16f, 0.04f, 0.03f);
        box(p, 0.30f, 0.80f, -(hw + 0.01f), 0.16f, 0.04f, 0.03f);
        box(p, -0.52f, 0.80f, -(hw + 0.01f), 0.16f, 0.04f, 0.03f);
        // wycieraczki
        box(p, 0.52f, beltline + 0.04f, 0.25f, 0.5f, 0.02f, 0.02f);
        box(p, 0.52f, beltline + 0.04f, -0.25f, 0.5f, 0.02f, 0.02f);

        // światła
        MeshPartBuilder lamp = BUILDER.part("lamps", GL20.GL_TRIANGLES, ATTR, shiny(rgb(0xF2EEC8), 80f, 0.7f));
        box(lamp, 2.06f, 0.70f, 0.52f, 0.06f, 0.16f, 0.42f);
        box(lamp, 2.06f, 0.70f, -0.52f, 0.06f, 0.16f, 0.42f);
        MeshPartBuilder blink = BUILDER.part("blink", GL20.GL_TRIANGLES, ATTR, mat(rgb(0xD8922A)));
        box(blink, 2.06f, 0.70f, 0.75f, 0.06f, 0.14f, 0.10f);
        box(blink, 2.06f, 0.70f, -0.75f, 0.06f, 0.14f, 0.10f);
        MeshPartBuilder tail = BUILDER.part("tail", GL20.GL_TRIANGLES, ATTR, mat(rgb(0xA81818)));
        box(tail, -2.06f, 0.78f, 0.62f, 0.06f, 0.34f, 0.30f);
        box(tail, -2.06f, 0.78f, -0.62f, 0.06f, 0.34f, 0.30f);

        // koła: opona (walec) i felga
        Color tyre = rgb(0x131315);
        Color rim = rgb(0xB9BDC2);
        float[] wx = {1.255f, -1.255f};
        float[] wz = {0.70f, -0.70f};
        for (float x : wx) {
            for (float z : wz) {
                Node n = node(x, 0.30f, z);
                n.rotation.setFromAxis(Vector3.X, 90f);
                MeshPartBuilder t = BUILDER.part("tyre", GL20.GL_TRIANGLES, ATTR, mat(tyre));
                CylinderShapeBuilder.build(t, 0.60f, 0.175f, 0.60f, 14);
                MeshPartBuilder f = BUILDER.part("rim", GL20.GL_TRIANGLES, ATTR, shiny(rim, 48f, 0.5f));
                CylinderShapeBuilder.build(f, 0.33f, 0.185f, 0.33f, 12);
            }
        }
        // nadkola
        BUILDER.node();
        MeshPartBuilder arch = BUILDER.part("arch", GL20.GL_TRIANGLES, ATTR, mat(rgb(0x202022)));
        for (float x : wx) {
            for (float z : wz) {
                box(arch, x, 0.56f, z > 0 ? hw - 0.02f : -(hw - 0.02f), 0.80f, 0.06f, 0.12f);
            }
        }
        return BUILDER.end();
    }

    /** Jedno skrzydło drzwi z szybą i klamką, obracane w Vehicle wokół własnego zawiasu. */
    public static Model carDoor(int bodyRgb) {
        BUILDER.begin();
        MeshPartBuilder shell = BUILDER.part("door_shell", GL20.GL_TRIANGLES, ATTR, shiny(rgb(bodyRgb), 24f, 0.35f));
        box(shell, 0f, 0.31f, 0f, 0.96f, 0.62f, 0.075f);
        MeshPartBuilder glass = BUILDER.part("door_glass", GL20.GL_TRIANGLES, ATTR, glassMaterial());
        box(glass, 0f, 0.72f, 0f, 0.82f, 0.25f, 0.035f);
        MeshPartBuilder trim = BUILDER.part("door_trim", GL20.GL_TRIANGLES, ATTR, mat(rgb(0x202024)));
        box(trim, 0.28f, 0.32f, 0.045f, 0.14f, 0.035f, 0.025f);
        box(trim, 0f, 0.015f, 0f, 0.96f, 0.035f, 0.08f);
        return BUILDER.end();
    }

    /** Wnętrze Poloneza z fotela kierowcy: deska, konsola, fotele, drzwi, podsufitka. */
    public static Model carInterior() {
        BUILDER.begin();
        MeshPartBuilder dash = BUILDER.part("dash", GL20.GL_TRIANGLES, ATTR, mat(rgb(0x202026)));
        prism(dash, 0.46f, 0.92f, 0.86f, 1.02f, 0.80f, 0.90f, 0.78f, 0.74f);
        box(dash, 0.40f, 0.30f, 0f, 0.52f, 0.24f, 1.46f);
        box(dash, 0.18f, 0.44f, 0f, 0.34f, 0.16f, 0.46f);
        MeshPartBuilder cluster = BUILDER.part("cluster", GL20.GL_TRIANGLES, ATTR, mat(rgb(0x0E0E12)));
        box(cluster, 0.62f, 0.99f, -0.36f, 0.05f, 0.20f, 0.52f);
        box(cluster, 0.60f, 0.92f, 0.10f, 0.05f, 0.14f, 0.26f);
        MeshPartBuilder trim = BUILDER.part("trim", GL20.GL_TRIANGLES, ATTR, mat(rgb(0x34343C)));
        box(trim, -0.2f, 1.44f, 0f, 2.3f, 0.06f, 1.44f);
        // Słupki A podpierają szybę, ale nie mogą zamykać całego pola widzenia.
        box(trim, 0.70f, 1.12f, 0.70f, 0.08f, 0.54f, 0.07f);
        box(trim, 0.70f, 1.12f, -0.70f, 0.08f, 0.54f, 0.07f);
        box(trim, -0.22f, 1.14f, 0.73f, 0.08f, 0.56f, 0.06f);
        box(trim, -0.22f, 1.14f, -0.73f, 0.08f, 0.56f, 0.06f);

        // Przeszklenie kabiny jest osobnym, mieszanym materiałem. Wcześniej przednia
        // szyba była częścią nieprzezroczystego "trim", więc patrzyło się w szary klocek.
        MeshPartBuilder glass = BUILDER.part("glass", GL20.GL_TRIANGLES, ATTR, glassMaterial());
        prism(glass, 0.44f, 0.96f, 0.88f, 1.36f, 0.88f, 1.16f, 0.725f, 0.715f);
        for (int side = -1; side <= 1; side += 2) {
            float z = side * 0.705f;
            box(glass, 0.12f, 1.15f, z, 0.62f, 0.42f, 0.025f);
            box(glass, -0.56f, 1.13f, z, 0.60f, 0.40f, 0.025f);
        }
        prism(glass, -1.00f, -0.90f, 1.02f, 1.35f, 1.12f, 1.35f, 0.715f, 0.72f);

        MeshPartBuilder doors = BUILDER.part("doors", GL20.GL_TRIANGLES, ATTR, mat(rgb(0x44444C)));
        box(doors, -0.05f, 0.66f, 0.76f, 1.90f, 0.56f, 0.08f);
        box(doors, -0.05f, 0.66f, -0.76f, 1.90f, 0.56f, 0.08f);
        MeshPartBuilder seats = BUILDER.part("seats", GL20.GL_TRIANGLES, ATTR, mat(rgb(0x54483C)));
        for (int side = -1; side <= 1; side += 2) {
            float sz = side * 0.36f;
            box(seats, -0.26f, 0.42f, sz, 0.52f, 0.14f, 0.48f);
            box(seats, -0.55f, 0.78f, sz, 0.14f, 0.62f, 0.48f);
            box(seats, -0.56f, 1.12f, sz, 0.16f, 0.14f, 0.22f);
        }
        box(seats, -1.26f, 0.42f, 0f, 0.46f, 0.14f, 1.28f);
        box(seats, -1.54f, 0.78f, 0f, 0.16f, 0.60f, 1.28f);
        MeshPartBuilder lever = BUILDER.part("lever", GL20.GL_TRIANGLES, ATTR, mat(rgb(0x141418)));
        box(lever, 0.16f, 0.46f, 0f, 0.04f, 0.26f, 0.04f);
        Node knob = node(0.16f, 0.60f, 0f);
        MeshPartBuilder kb = BUILDER.part("knob", GL20.GL_TRIANGLES, ATTR, mat(rgb(0x18181C)));
        SphereShapeBuilder.build(kb, 0.09f, 0.09f, 0.09f, 8, 6);
        BUILDER.node();
        MeshPartBuilder hb = BUILDER.part("handbrake", GL20.GL_TRIANGLES, ATTR, mat(rgb(0x141418)));
        box(hb, -0.06f, 0.40f, 0.16f, 0.26f, 0.04f, 0.04f);
        MeshPartBuilder mirror = BUILDER.part("mirror", GL20.GL_TRIANGLES, ATTR, mat(rgb(0x1A1A20)));
        box(mirror, 0.70f, 1.36f, 0f, 0.04f, 0.10f, 0.40f);
        return BUILDER.end();
    }

    /** Kierownica: obręcz z walców, trzy ramiona i piasta. Oś obrotu to oś X. */
    public static Model steeringWheel() {
        BUILDER.begin();
        float r = 0.182f;
        MeshPartBuilder w = BUILDER.part("rim", GL20.GL_TRIANGLES, ATTR, mat(rgb(0x17171B)));
        int seg = 20;
        for (int i = 0; i < seg; i++) {
            double a = i * 2.0 * Math.PI / seg;
            double a2 = (i + 1) * 2.0 * Math.PI / seg;
            float y1 = (float) Math.cos(a) * r;
            float z1 = (float) Math.sin(a) * r;
            float y2 = (float) Math.cos(a2) * r;
            float z2 = (float) Math.sin(a2) * r;
            BoxShapeBuilder.build(w, 0f, (y1 + y2) / 2f, (z1 + z2) / 2f,
                    0.030f, Math.max(0.030f, Math.abs(y2 - y1) + 0.03f), Math.max(0.030f, Math.abs(z2 - z1) + 0.03f));
        }
        MeshPartBuilder s = BUILDER.part("spokes", GL20.GL_TRIANGLES, ATTR, mat(rgb(0x202026)));
        box(s, 0f, 0f, 0f, 0.028f, 0.030f, 2f * r * 0.92f);
        box(s, 0f, -r * 0.5f, 0f, 0.028f, r, 0.030f);
        Node hub = node(0f, 0f, 0f);
        MeshPartBuilder h = BUILDER.part("hub", GL20.GL_TRIANGLES, ATTR, mat(rgb(0x14141A)));
        SphereShapeBuilder.build(h, 0.10f, 0.055f, 0.10f, 8, 6);
        return BUILDER.end();
    }

    // --- człowiek ---

    /**
     * Postać z kończynami: głowa (kula), tułów (zwężona bryła), ramiona i nogi (walce).
     * Nogi i ramiona są osobnymi węzłami o nazwach legL/legR/armL/armR, więc da się nimi kiwać przy chodzeniu.
     */
    public static Model person(int shirtRgb, int trouserRgb, int skinRgb, int hairRgb) {
        BUILDER.begin();
        Color shirt = rgb(shirtRgb);
        Color skin = rgb(skinRgb);
        Color trousers = rgb(trouserRgb);

        BUILDER.node().id = "torso";
        MeshPartBuilder t = BUILDER.part("torso", GL20.GL_TRIANGLES, ATTR, mat(shirt));
        prism(t, -0.11f, 0.11f, 0.90f, 1.30f, 0.90f, 1.30f, 0.16f, 0.16f);
        prism(t, -0.10f, 0.10f, 1.28f, 1.46f, 1.28f, 1.46f, 0.21f, 0.21f);
        MeshPartBuilder hips = BUILDER.part("hips", GL20.GL_TRIANGLES, ATTR, mat(trousers));
        prism(hips, -0.11f, 0.11f, 0.84f, 0.94f, 0.84f, 0.94f, 0.17f, 0.17f);
        MeshPartBuilder neck = BUILDER.part("neck", GL20.GL_TRIANGLES, ATTR, mat(skin));
        box(neck, 0f, 1.50f, 0f, 0.09f, 0.09f, 0.09f);

        Node head = node(0f, 1.64f, 0f);
        head.id = "head";
        MeshPartBuilder hd = BUILDER.part("head", GL20.GL_TRIANGLES, ATTR, mat(skin));
        SphereShapeBuilder.build(hd, 0.20f, 0.25f, 0.21f, 10, 8);
        MeshPartBuilder hair = BUILDER.part("hair", GL20.GL_TRIANGLES, ATTR, mat(rgb(hairRgb)));
        BoxShapeBuilder.build(hair, 0f, 0.075f, -0.01f, 0.206f, 0.10f, 0.216f);

        for (int side = -1; side <= 1; side += 2) {
            Node arm = node(0f, 1.40f, side * 0.21f);
            arm.id = side < 0 ? "armR" : "armL";
            MeshPartBuilder a = BUILDER.part("arm", GL20.GL_TRIANGLES, ATTR, mat(shirt));
            cyl(a, 0f, -0.14f, 0f, 0.105f, 0.28f, 8);
            MeshPartBuilder fa = BUILDER.part("forearm", GL20.GL_TRIANGLES, ATTR, mat(skin));
            cyl(fa, 0f, -0.42f, 0f, 0.085f, 0.28f, 8);
            BoxShapeBuilder.build(fa, 0f, -0.60f, 0f, 0.08f, 0.10f, 0.08f);
        }

        for (int side = -1; side <= 1; side += 2) {
            Node leg = node(0f, 0.88f, side * 0.10f);
            leg.id = side < 0 ? "legR" : "legL";
            MeshPartBuilder th = BUILDER.part("thigh", GL20.GL_TRIANGLES, ATTR, mat(trousers));
            cyl(th, 0f, -0.21f, 0f, 0.145f, 0.42f, 8);
            cyl(th, 0f, -0.62f, 0f, 0.125f, 0.42f, 8);
            MeshPartBuilder bt = BUILDER.part("boot", GL20.GL_TRIANGLES, ATTR, mat(rgb(0x241E1A)));
            BoxShapeBuilder.build(bt, 0.04f, -0.845f, 0f, 0.27f, 0.10f, 0.13f);
        }
        return BUILDER.end();
    }

    /** Wariant z jednym kolorem koszulki — resztę dobiera z niego, żeby każdy przechodzień był inny. */
    public static Model person(int shirtRgb) {
        int[] hairs = {0x2A1E16, 0x4A3220, 0x6A4A28, 0x1A1614, 0x8A7050};
        int[] trousers = {0x2A3240, 0x3A3A42, 0x4A3C2E, 0x24303A};
        int[] skins = {0xE8C0A0, 0xDCB08C, 0xF0CCAC};
        int i = Math.abs(shirtRgb / 7);
        return person(shirtRgb, trousers[i % trousers.length], skins[(i / 3) % skins.length], hairs[(i / 5) % hairs.length]);
    }

    /** Drzewo: pień z walca i korona z dwóch kul — z daleka czyta się jak drzewo, nie jak klocek. */
    public static Model tree(int trunkRgb, int leafRgb, float scale) {
        BUILDER.begin();
        MeshPartBuilder tr = BUILDER.part("trunk", GL20.GL_TRIANGLES, ATTR, mat(rgb(trunkRgb)));
        cyl(tr, 0f, 1.3f * scale, 0f, 0.34f * scale, 2.6f * scale, 8);
        Node c1 = node(0f, 2.3f * scale, 0f);
        MeshPartBuilder lf = BUILDER.part("leaves", GL20.GL_TRIANGLES, ATTR, mat(rgb(leafRgb)));
        SphereShapeBuilder.build(lf, 2.5f * scale, 2.2f * scale, 2.5f * scale, 10, 7);
        Node c2 = node(0.35f * scale, 3.3f * scale, -0.2f * scale);
        MeshPartBuilder lf2 = BUILDER.part("leaves2", GL20.GL_TRIANGLES, ATTR, mat(rgb(leafRgb + 0x0A1008)));
        SphereShapeBuilder.build(lf2, 1.8f * scale, 1.6f * scale, 1.8f * scale, 9, 6);
        return BUILDER.end();
    }

    /** Latarnia osiedlowa: słup z walca, wysięgnik i klosz. */
    public static Model streetLamp() {
        BUILDER.begin();
        MeshPartBuilder p = BUILDER.part("pole", GL20.GL_TRIANGLES, ATTR, mat(rgb(0x3A3A3E)));
        cyl(p, 0f, 3.1f, 0f, 0.16f, 6.2f, 8);
        Node arm = node(0f, 3.05f, -0.55f);
        arm.rotation.setFromAxis(Vector3.X, 70f);
        MeshPartBuilder a = BUILDER.part("arm", GL20.GL_TRIANGLES, ATTR, mat(rgb(0x3A3A3E)));
        cyl(a, 0f, 0f, 0f, 0.11f, 1.2f, 6);
        Node head = node(0f, 3.02f, -1.05f);
        MeshPartBuilder h = BUILDER.part("head", GL20.GL_TRIANGLES, ATTR, mat(rgb(0xD8D4C4)));
        BoxShapeBuilder.build(h, 0f, 0f, 0f, 0.50f, 0.14f, 0.30f);
        MeshPartBuilder g = BUILDER.part("glass", GL20.GL_TRIANGLES, ATTR, mat(rgb(0xFFF3C0)));
        BoxShapeBuilder.build(g, 0f, -0.09f, 0f, 0.42f, 0.05f, 0.24f);
        return BUILDER.end();
    }

    // --- bryły z teksturą (ściany, chodniki) ---

    public static Model texBox(float w, float h, float d, Texture tex, float tileU, float tileV, Color tint) {
        Material m = new Material(TextureAttribute.createDiffuse(tex), ColorAttribute.createDiffuse(tint));
        Model model = BUILDER.createBox(w, h, d, m, ATTR_TEX);
        Mesh mesh = model.meshes.first();
        int vs = mesh.getVertexSize() / 4;
        float[] v = new float[mesh.getNumVertices() * vs];
        mesh.getVertices(v);
        int po = mesh.getVertexAttribute(Usage.Position).offset / 4;
        int no = mesh.getVertexAttribute(Usage.Normal).offset / 4;
        int to = mesh.getVertexAttribute(Usage.TextureCoordinates).offset / 4;
        for (int i = 0; i < mesh.getNumVertices(); i++) {
            int b = i * vs;
            float px = v[b + po];
            float py = v[b + po + 1];
            float pz = v[b + po + 2];
            float nx = v[b + no];
            float nz = v[b + no + 2];
            float u;
            float vv;
            if (Math.abs(nx) > 0.5f) {
                u = (nx > 0 ? -pz : pz) / tileU;
                vv = (h / 2f - py) / tileV;
            } else if (Math.abs(nz) > 0.5f) {
                u = (nz > 0 ? px : -px) / tileU;
                vv = (h / 2f - py) / tileV;
            } else {
                u = px / tileU;
                vv = pz / tileV;
            }
            v[b + to] = u;
            v[b + to + 1] = vv;
        }
        mesh.setVertices(v);
        return model;
    }

    /** Szyld: tekstura rozciągnięta na ścianę widoczną z kierunku faceZ. */
    public static Model signBox(float w, float h, float d, Texture tex, int faceZ) {
        Material m = new Material(TextureAttribute.createDiffuse(tex), ColorAttribute.createDiffuse(Color.WHITE));
        Model model = BUILDER.createBox(w, h, d, m, ATTR_TEX);
        Mesh mesh = model.meshes.first();
        int vs = mesh.getVertexSize() / 4;
        float[] v = new float[mesh.getNumVertices() * vs];
        mesh.getVertices(v);
        int po = mesh.getVertexAttribute(Usage.Position).offset / 4;
        int to = mesh.getVertexAttribute(Usage.TextureCoordinates).offset / 4;
        for (int i = 0; i < mesh.getNumVertices(); i++) {
            int b = i * vs;
            float px = v[b + po];
            float py = v[b + po + 1];
            float u = faceZ > 0 ? (px + w / 2f) / w : (w / 2f - px) / w;
            v[b + to] = u;
            v[b + to + 1] = (h / 2f - py) / h;
        }
        mesh.setVertices(v);
        return model;
    }

    public static Model box(float w, float h, float d, Color c) {
        return BUILDER.createBox(w, h, d, mat(c), ATTR);
    }

    public static void dispose() {
        if (unit != null) {
            unit.dispose();
            unit = null;
        }
    }
}
