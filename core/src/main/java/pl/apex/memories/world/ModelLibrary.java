package pl.apex.memories.world;

import java.util.HashMap;
import java.util.HashSet;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.loader.G3dModelLoader;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.UBJsonReader;

/**
 * Własne modele 3D z folderu assets/models: pliki .glb/.gltf (wymaga biblioteki gdx-gltf, patrz README)
 * albo .g3db/.g3dj (działa od razu). Gdy pliku nie ma, gra używa wbudowanych klocków.
 * Nazwy: car, person, items/&lt;nazwa_przedmiotu_małymi_literami&gt;, np. items/strings_set.
 */
public final class ModelLibrary {
    /** Model dopasowany do zadanych wymiarów. */
    public static final class Fit {
        public final Model model;
        public final float scale;
        public final float cx;
        public final float cy;
        public final float cz;
        public final float minY;

        Fit(Model model, float scale, BoundingBox bb) {
            this.model = model;
            this.scale = scale;
            this.cx = (bb.min.x + bb.max.x) / 2f;
            this.cy = (bb.min.y + bb.max.y) / 2f;
            this.cz = (bb.min.z + bb.max.z) / 2f;
            this.minY = bb.min.y;
        }

        /** Stopy (dół modelu) na y = 0 w punkcie (x, z), obrót wokół osi Y. */
        public void placeOnGround(Matrix4 m, float x, float y, float z, float yawDeg) {
            m.setToTranslation(x, y, z).rotate(Vector3.Y, yawDeg).scale(scale, scale, scale).translate(-cx, -minY, -cz);
        }

        /** Środek modelu w punkcie (x, y, z). */
        public void placeCentered(Matrix4 m, float x, float y, float z, float yawDeg) {
            m.setToTranslation(x, y, z).rotate(Vector3.Y, yawDeg).scale(scale, scale, scale).translate(-cx, -cy, -cz);
        }
    }

    private static final HashMap<String, Model> MODELS = new HashMap<String, Model>();
    private static final HashMap<String, Fit> FITS = new HashMap<String, Fit>();
    private static final HashSet<String> MISSING = new HashSet<String>();

    private ModelLibrary() {
    }

    private static Model load(String name) {
        if (MODELS.containsKey(name)) {
            return MODELS.get(name);
        }
        if (MISSING.contains(name)) {
            return null;
        }
        Model m = null;
        FileHandle f = Gdx.files.internal("models/" + name + ".glb");
        if (f.exists()) {
            m = loadGltf(f);
        }
        if (m == null) {
            f = Gdx.files.internal("models/" + name + ".gltf");
            if (f.exists()) {
                m = loadGltf(f);
            }
        }
        if (m == null) {
            f = Gdx.files.internal("models/" + name + ".g3db");
            if (f.exists()) {
                try {
                    m = new G3dModelLoader(new UBJsonReader()).loadModel(f);
                } catch (Exception e) {
                    Gdx.app.error("Apex", "Model " + name, e);
                }
            }
        }
        if (m == null) {
            f = Gdx.files.internal("models/" + name + ".g3dj");
            if (f.exists()) {
                try {
                    m = new G3dModelLoader(new JsonReader()).loadModel(f);
                } catch (Exception e) {
                    Gdx.app.error("Apex", "Model " + name, e);
                }
            }
        }
        if (m == null) {
            MISSING.add(name);
        } else {
            MODELS.put(name, m);
        }
        return m;
    }

    /** Ładuje glTF przez bibliotekę gdx-gltf, jeśli jest dodana do projektu (refleksja, bez twardej zależności). */
    private static Model loadGltf(FileHandle f) {
        try {
            String cls = f.extension().equalsIgnoreCase("glb") ? "net.mgsx.gltf.loaders.glb.GLBLoader" : "net.mgsx.gltf.loaders.gltf.GLTFLoader";
            // getDeclaredConstructor().newInstance() zamiast Class.newInstance() — to drugie jest przestarzałe od Javy 9
            Object loader = Class.forName(cls).getDeclaredConstructor().newInstance();
            Object asset = loader.getClass().getMethod("load", FileHandle.class).invoke(loader, f);
            Object scene = asset.getClass().getField("scene").get(asset);
            if (scene instanceof Model) {
                return (Model) scene;
            }
            return (Model) scene.getClass().getField("model").get(scene);
        } catch (Throwable t) {
            Gdx.app.log("Apex", "glTF niedostępne (brak biblioteki gdx-gltf?): " + f.name());
            return null;
        }
    }

    /**
     * Model dopasowany do pudła tw × th × td (równomierna skala, mieści się w całości); 0 = ten wymiar pomijany.
     * Zwraca null, gdy własnego modelu nie ma.
     */
    public static Fit fit(String name, float tw, float th, float td) {
        String key = name + "|" + tw + "|" + th + "|" + td;
        Fit cached = FITS.get(key);
        if (cached != null) {
            return cached;
        }
        Model m = load(name);
        if (m == null) {
            return null;
        }
        BoundingBox bb = new BoundingBox();
        m.calculateBoundingBox(bb);
        float dx = Math.max(1e-4f, bb.max.x - bb.min.x);
        float dy = Math.max(1e-4f, bb.max.y - bb.min.y);
        float dz = Math.max(1e-4f, bb.max.z - bb.min.z);
        float s = Float.MAX_VALUE;
        if (tw > 0f) {
            s = Math.min(s, tw / dx);
        }
        if (th > 0f) {
            s = Math.min(s, th / dy);
        }
        if (td > 0f) {
            s = Math.min(s, td / dz);
        }
        if (s == Float.MAX_VALUE) {
            s = 1f;
        }
        Fit fit = new Fit(m, s, bb);
        FITS.put(key, fit);
        return fit;
    }

    public static void dispose() {
        for (Model m : MODELS.values()) {
            if (m instanceof Disposable) {
                m.dispose();
            }
        }
        MODELS.clear();
        FITS.clear();
        MISSING.clear();
    }
}
