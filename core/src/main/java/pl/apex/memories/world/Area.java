package pl.apex.memories.world;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;

import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.interaction.Action;
import pl.apex.memories.interaction.Interactable;
import pl.apex.memories.inventory.ItemStack;
import pl.apex.memories.inventory.ItemType;
import pl.apex.memories.npc.NpcDef;
import pl.apex.memories.npc.NpcEntity;
import pl.apex.memories.npc.NpcRegistry;
import pl.apex.memories.npc.NpcState;
import pl.apex.memories.physics.CollisionWorld;

/**
 * Jeden ciągły świat. Wnętrza budynków są w nim fizycznie (wchodzi się przez drzwi, bez ekranów
 * ładowania), ale ich zawartość jest wczytywana i zwalniana w grupach (Group) zależnie od odległości.
 * Metody budowania przyjmują współrzędne lokalne wnętrza (przesunięcie i obrót o 180° ustawia setOrigin).
 */
public class Area implements Disposable {
    public static class Visual {
        public final ModelInstance inst;
        public final BoundingBox bounds = new BoundingBox();
        final Group group;
        final Model own;
        final boolean small;

        Visual(ModelInstance inst, Vector3 min, Vector3 max, Group group, Model own) {
            this.inst = inst;
            this.bounds.set(min, max);
            this.group = group;
            this.own = own;
            this.small = Math.max(max.x - min.x, Math.max(max.y - min.y, max.z - min.z)) < 30f;
        }
    }

    /** Budynek (lub jego wnętrze): to, co wczytuje się i zwalnia razem. */
    public static class Group {
        public final AreaId id;
        public final float minX;
        public final float maxX;
        public final float minZ;
        public final float maxZ;
        public boolean loaded;
        public boolean visible = true;
        public String workshopOwner;
        public final EnumSet<ItemType> tools = EnumSet.noneOf(ItemType.class);
        final ArrayList<BoundingBox> solids = new ArrayList<BoundingBox>();
        final ArrayList<Visual> visuals = new ArrayList<Visual>();
        final ArrayList<Prop> props = new ArrayList<Prop>();
        final ArrayList<Interactable> actions = new ArrayList<Interactable>();
        final ArrayList<Model> models = new ArrayList<Model>();
        final HashMap<String, Vector3> spots = new HashMap<String, Vector3>();
        final HashMap<String, Vector3> night = new HashMap<String, Vector3>();
        final ArrayList<NpcEntity> npcs = new ArrayList<NpcEntity>();

        public Group(AreaId id, float minX, float maxX, float minZ, float maxZ) {
            this.id = id;
            this.minX = minX;
            this.maxX = maxX;
            this.minZ = minZ;
            this.maxZ = maxZ;
        }

        public boolean contains(float x, float z) {
            return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
        }

        public float distanceTo(float x, float z) {
            float dx = Math.max(Math.max(minX - x, 0f), x - maxX);
            float dz = Math.max(Math.max(minZ - z, 0f), z - maxZ);
            return (float) Math.sqrt(dx * dx + dz * dz);
        }
    }

    public final CollisionWorld collision = new CollisionWorld();
    public final Array<Prop> props = new Array<Prop>();
    public final Array<Interactable> actions = new Array<Interactable>();
    public final ArrayList<Group> groups = new ArrayList<Group>();
    public final ArrayList<DoorEntity> doors = new ArrayList<DoorEntity>();
    public final Vector3 spawn = new Vector3();

    private final Array<Visual> statics = new Array<Visual>();
    private final Array<Model> models = new Array<Model>();
    private final Vector3 tmp = new Vector3();
    private Group current;
    private float clock;
    private float ox;
    private float oz;
    private boolean flip;

    // --- układ współrzędnych budowania ---

    public void setOrigin(float ox, float oz, boolean flip) {
        this.ox = ox;
        this.oz = oz;
        this.flip = flip;
    }

    public float wx(float lx, float lz) {
        return flip ? ox - lx : ox + lx;
    }

    public float wz(float lx, float lz) {
        return flip ? oz - lz : oz + lz;
    }

    public Group newGroup(AreaId id, float minX, float maxX, float minZ, float maxZ) {
        Group g = new Group(id, minX, maxX, minZ, maxZ);
        groups.add(g);
        return g;
    }

    public void beginGroup(Group g) {
        current = g;
        g.loaded = true;
    }

    public void endGroup() {
        current = null;
    }

    public Group groupAt(float x, float z) {
        for (Group g : groups) {
            if (g.contains(x, z)) {
                return g;
            }
        }
        return null;
    }

    /** Gdzie jest punkt: w którym budynku albo na ulicy. */
    public AreaId placeAt(float x, float z) {
        Group g = groupAt(x, z);
        return g == null ? AreaId.STREET : g.id;
    }

    // --- budowanie ---

    public void collide(float cx, float cy, float cz, float w, float h, float d) {
        float x = wx(cx, cz);
        float z = wz(cx, cz);
        BoundingBox b = new BoundingBox(new Vector3(x - w / 2f, cy - h / 2f, z - d / 2f), new Vector3(x + w / 2f, cy + h / 2f, z + d / 2f));
        collision.addSolid(b);
        if (current != null) {
            current.solids.add(b);
        }
    }

    private void addVisual(ModelInstance inst, float cx, float cy, float cz, float w, float h, float d, Model own) {
        float x = wx(cx, cz);
        float z = wz(cx, cz);
        Visual v = new Visual(inst, new Vector3(x - w / 2f, cy - h / 2f, z - d / 2f), new Vector3(x + w / 2f, cy + h / 2f, z + d / 2f), current, own);
        statics.add(v);
        if (current != null) {
            current.visuals.add(v);
            if (own != null) {
                current.models.add(own);
            }
        } else if (own != null) {
            models.add(own);
        }
    }

    public void visual(float cx, float cy, float cz, float w, float h, float d, Color color) {
        ModelInstance inst = Models.colored(wx(cx, cz), cy, wz(cx, cz), w, h, d, color);
        addVisual(inst, cx, cy, cz, w, h, d, null);
    }

    /** Miękki cień na ziemi (współrzędne lokalne). */
    public void shadow(float cx, float cz, float w, float d, float alpha) {
        ModelInstance inst = Models.shadow(wx(cx, cz), wz(cx, cz), w, d, alpha);
        addVisual(inst, cx, 0.036f, cz, w, 0.004f, d, null);
    }

    /**
     * Element scenerii o własnym, WSPÓŁDZIELONYM modelu (drzewo, latarnia): instancja jest tania,
     * model nie należy do obszaru i nie jest zwalniany razem z nim.
     */
    public ModelInstance addDecor(Model shared, float cx, float cy, float cz, float yawDeg, float scale,
                                  float boundsW, float boundsH) {
        ModelInstance inst = new ModelInstance(shared);
        inst.transform.setToTranslation(wx(cx, cz), cy, wz(cx, cz)).rotate(Vector3.Y, yawDeg).scale(scale, scale, scale);
        addVisual(inst, cx, cy + boundsH / 2f, cz, boundsW, boundsH, boundsW, null);
        return inst;
    }

    public void visual(float cx, float cy, float cz, float w, float h, float d, int rgb) {
        visual(cx, cy, cz, w, h, d, new Color((rgb << 8) | 0xff));
    }

    public void visualTex(float cx, float cy, float cz, float w, float h, float d, Texture tex, float tileU, float tileV, Color tint) {
        Model m = Models.texBox(w, h, d, tex, tileU, tileV, tint);
        ModelInstance inst = new ModelInstance(m);
        inst.transform.setToTranslation(wx(cx, cz), cy, wz(cx, cz));
        addVisual(inst, cx, cy, cz, w, h, d, m);
    }

    public void visualTex(float cx, float cy, float cz, float w, float h, float d, Textures.Kind k, float tile) {
        visualTex(cx, cy, cz, w, h, d, Textures.get(k), tile, tile, Color.WHITE);
    }

    /** Teksturowany prostopadłościan obracany wokół osi Y, z prawidłowym AABB kolizji. */
    public void visualTexRotated(float cx, float cy, float cz, float w, float h, float d,
                                 Texture tex, float tileU, float tileV, Color tint, float yawDeg) {
        Model m = Models.texBox(w, h, d, tex, tileU, tileV, tint);
        ModelInstance inst = new ModelInstance(m);
        float x = wx(cx, cz);
        float z = wz(cx, cz);
        float yaw = flip ? -yawDeg : yawDeg;
        inst.transform.setToTranslation(x, cy, z).rotate(Vector3.Y, yaw);
        float rad = yaw * com.badlogic.gdx.math.MathUtils.degreesToRadians;
        float boundsW = Math.abs((float) Math.cos(rad)) * w + Math.abs((float) Math.sin(rad)) * d;
        float boundsD = Math.abs((float) Math.sin(rad)) * w + Math.abs((float) Math.cos(rad)) * d;
        addVisual(inst, cx, cy, cz, boundsW, h, boundsD, m);
    }

    /** Bryła obracana razem z kolizją, używana do ustawiania skośnych bloków i parkingów. */
    public void solidTexRotated(float cx, float cy, float cz, float w, float h, float d,
                                Texture tex, float tileU, float tileV, Color tint, float yawDeg) {
        float x = wx(cx, cz);
        float z = wz(cx, cz);
        float yaw = flip ? -yawDeg : yawDeg;
        float rad = yaw * com.badlogic.gdx.math.MathUtils.degreesToRadians;
        float boundsW = Math.abs((float) Math.cos(rad)) * w + Math.abs((float) Math.sin(rad)) * d;
        float boundsD = Math.abs((float) Math.sin(rad)) * w + Math.abs((float) Math.cos(rad)) * d;
        BoundingBox bounds = new BoundingBox(
                new Vector3(x - boundsW / 2f, cy - h / 2f, z - boundsD / 2f),
                new Vector3(x + boundsW / 2f, cy + h / 2f, z + boundsD / 2f));
        collision.addSolid(bounds);
        if (current != null) current.solids.add(bounds);
        visualTexRotated(cx, cy, cz, w, h, d, tex, tileU, tileV, tint, yawDeg);
    }

    /** Obracany detal kolorowy, np. balkon, wiata lub linia parkingowa. */
    public void visualRotated(float cx, float cy, float cz, float w, float h, float d,
                              Color color, float yawDeg) {
        ModelInstance inst = Models.colored(wx(cx, cz), cy, wz(cx, cz), w, h, d, color);
        float yaw = flip ? -yawDeg : yawDeg;
        inst.transform.rotate(Vector3.Y, yaw);
        float rad = yaw * com.badlogic.gdx.math.MathUtils.degreesToRadians;
        float boundsW = Math.abs((float) Math.cos(rad)) * w + Math.abs((float) Math.sin(rad)) * d;
        float boundsD = Math.abs((float) Math.sin(rad)) * w + Math.abs((float) Math.cos(rad)) * d;
        addVisual(inst, cx, cy, cz, boundsW, h, boundsD, null);
    }

    public void solid(float cx, float cy, float cz, float w, float h, float d, Color color) {
        collide(cx, cy, cz, w, h, d);
        visual(cx, cy, cz, w, h, d, color);
    }

    public void solid(float cx, float cy, float cz, float w, float h, float d, int rgb) {
        solid(cx, cy, cz, w, h, d, new Color((rgb << 8) | 0xff));
    }

    public void solidTex(float cx, float cy, float cz, float w, float h, float d, Texture tex, float tileU, float tileV, Color tint) {
        collide(cx, cy, cz, w, h, d);
        visualTex(cx, cy, cz, w, h, d, tex, tileU, tileV, tint);
    }

    public void solidTex(float cx, float cy, float cz, float w, float h, float d, Textures.Kind k, float tile) {
        solidTex(cx, cy, cz, w, h, d, Textures.get(k), tile, tile, Color.WHITE);
    }

    /** Szyld z napisem, czytelny z kierunku faceZ (+1 lub −1 w układzie świata). */
    public void signBoard(float cx, float cy, float cz, float w, float h, float d, Texture tex, int faceZ) {
        Model m = Models.signBox(w, h, d, tex, faceZ);
        ModelInstance inst = new ModelInstance(m);
        inst.transform.setToTranslation(wx(cx, cz), cy, wz(cx, cz));
        addVisual(inst, cx, cy, cz, w, h, d, m);
    }

    public Prop addProp(ItemStack s, float lx, float baseY, float lz) {
        Prop p = PropFactory.create(s, wx(lx, lz), baseY, wz(lx, lz));
        props.add(p);
        if (current != null) {
            current.props.add(p);
        }
        return p;
    }

    public Prop addSale(ItemType t, float quality, long price, float lx, float baseY, float lz) {
        Prop p = PropFactory.createForSale(t, quality, price, wx(lx, lz), baseY, wz(lx, lz));
        props.add(p);
        if (current != null) {
            current.props.add(p);
        }
        return p;
    }

    public void addAction(Interactable a) {
        actions.add(a);
        if (current != null) {
            current.actions.add(a);
        }
    }

    public void addAction(float cx, float cy, float cz, float w, float h, float d, Action.Text t, Action.Run r) {
        addAction(new Action(wx(cx, cz), cy, wz(cx, cz), w, h, d, t, r));
    }

    public void npcSpot(String npcId, float lx, float lz) {
        npcSpotAtHeight(npcId, lx, lz, 0f);
    }

    /** Punkt postoju NPC z bazową wysokością piętra. */
    public void npcSpotAtHeight(String npcId, float lx, float lz, float baseY) {
        if (current != null) {
            current.spots.put(npcId, new Vector3(wx(lx, lz), baseY, wz(lx, lz)));
        }
    }

    public void npcSpotNight(String npcId, float lx, float lz) {
        npcSpotNightAtHeight(npcId, lx, lz, 0f);
    }

    public void npcSpotNightAtHeight(String npcId, float lx, float lz, float baseY) {
        if (current != null) {
            current.night.put(npcId, new Vector3(wx(lx, lz), baseY, wz(lx, lz)));
        }
    }

    public void workshop(String owner, ItemType... tools) {
        if (current != null) {
            current.workshopOwner = owner;
            for (ItemType t : tools) {
                current.tools.add(t);
            }
        }
    }

    public void addDoor(DoorEntity d) {
        doors.add(d);
        addAction(d);
        if (d.closedSolid() != null) {
            collision.addSolid(d.closedSolid());
        }
    }

    // --- działanie ---

    public void update(GameContext ctx, float dt) {
        float fx = ctx.focusX();
        float fz = ctx.focusZ();
        for (Group g : groups) {
            g.visible = g.loaded && (g.contains(fx, fz) || g.distanceTo(fx, fz) < 30f);
        }
        for (int i = 0; i < props.size; i++) {
            props.get(i).update(dt, collision);
        }
        for (DoorEntity d : doors) {
            d.update(ctx, dt);
        }
        clock += dt;
        for (Group g : groups) {
            if (g.visible) {
                for (NpcEntity e : g.npcs) {
                    e.update(fx, fz, clock);
                }
            }
        }
        updateExtra(ctx, dt);
    }

    protected void updateExtra(GameContext ctx, float dt) {
    }

    public void render(ModelBatch mb, Environment env, Camera cam) {
        float far2 = (cam.far + 15f) * (cam.far + 15f);
        for (int i = 0; i < statics.size; i++) {
            Visual v = statics.get(i);
            if (v.group != null && !v.group.visible) {
                continue;
            }
            if (v.small) {
                v.bounds.getCenter(tmp);
                if (cam.position.dst2(tmp) > far2) {
                    continue;
                }
            }
            if (cam.frustum.boundsInFrustum(v.bounds)) {
                mb.render(v.inst, env);
            }
        }
        for (int i = 0; i < props.size; i++) {
            Prop p = props.get(i);
            if (p.isHeld() || cam.frustum.boundsInFrustum(p.getBounds())) {
                mb.render(p.instance, env);
            }
        }
        for (DoorEntity d : doors) {
            mb.render(d.panel(), env);
        }
        for (Group g : groups) {
            if (g.visible) {
                for (NpcEntity e : g.npcs) {
                    e.render(mb, env);
                }
            }
        }
        renderExtra(mb, env, cam);
    }

    protected void renderExtra(ModelBatch mb, Environment env, Camera cam) {
    }

    /** Ustawia postacie, które według harmonogramu są teraz w danym budynku. */
    public void refreshNpcs(GameContext ctx, Group g) {
        for (NpcEntity e : g.npcs) {
            collision.removeSolid(e.solid);
            actions.removeValue(e, true);
            e.dispose();
        }
        g.npcs.clear();
        if (!g.loaded) {
            return;
        }
        int hour = ctx.state.hour();
        boolean isNight = hour >= 22 || hour < 7;
        for (NpcDef d : NpcRegistry.ALL) {
            NpcState st = ctx.state.npc(d.id);
            if (st == null || st.left || d.areaAt(ctx.state.weekday(), hour) != g.id) {
                continue;
            }
            Vector3 spot = isNight && g.night.containsKey(d.id) ? g.night.get(d.id) : g.spots.get(d.id);
            if (spot != null) {
                NpcEntity e = new NpcEntity(d, spot);
                collision.addSolid(e.solid);
                actions.add(e);
                g.npcs.add(e);
            }
        }
    }

    public void refreshAllNpcs(GameContext ctx) {
        for (Group g : groups) {
            refreshNpcs(ctx, g);
        }
    }

    /** Zdejmuje przedmiot z listy bez zwalniania (np. niesiony). */
    public void detach(Prop p) {
        props.removeValue(p, true);
    }

    public void destroy(Prop p) {
        props.removeValue(p, true);
        for (Group g : groups) {
            g.props.remove(p);
        }
        p.dispose();
    }

    /** Zwalnia zawartość budynku (geometria, przedmioty, postacie); trzymany przedmiot zostaje. */
    public void unloadGroup(Group g, Prop held) {
        for (BoundingBox b : g.solids) {
            collision.removeSolid(b);
        }
        for (Visual v : g.visuals) {
            statics.removeValue(v, true);
        }
        for (Model m : g.models) {
            m.dispose();
        }
        for (Interactable a : g.actions) {
            actions.removeValue(a, true);
        }
        for (NpcEntity e : g.npcs) {
            collision.removeSolid(e.solid);
            actions.removeValue(e, true);
            e.dispose();
        }
        for (int i = props.size - 1; i >= 0; i--) {
            Prop p = props.get(i);
            if (p != held && (g.props.contains(p) || g.contains(p.position.x, p.position.z))) {
                props.removeIndex(i);
                p.dispose();
            }
        }
        g.solids.clear();
        g.visuals.clear();
        g.models.clear();
        g.actions.clear();
        g.props.clear();
        g.spots.clear();
        g.night.clear();
        g.npcs.clear();
        g.tools.clear();
        g.workshopOwner = null;
        g.loaded = false;
        g.visible = false;
    }

    public boolean holdsHeldIn(Group g, Prop held) {
        return held != null && g.props.contains(held);
    }

    @Override
    public void dispose() {
        for (int i = 0; i < models.size; i++) {
            models.get(i).dispose();
        }
        models.clear();
        for (Group g : groups) {
            for (Model m : g.models) {
                m.dispose();
            }
            g.models.clear();
            for (NpcEntity e : g.npcs) {
                e.dispose();
            }
        }
        statics.clear();
        props.clear();
        for (DoorEntity d : doors) {
            d.dispose();
        }
    }

    // pomoc dla innych klas: kolor materiału instancji z tintem (np. drzwi)
    static void texture(ModelInstance inst, Texture tex) {
        inst.materials.first().set(TextureAttribute.createDiffuse(tex), ColorAttribute.createDiffuse(Color.WHITE));
    }
}
