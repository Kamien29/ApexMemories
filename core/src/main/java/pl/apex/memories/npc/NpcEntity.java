package pl.apex.memories.npc;

import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.utils.Disposable;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.interaction.Interactable;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.world.Humanoid;

/** Postać stojąca w budynku: odwraca się do gracza i lekko się kołysze; stoi w miejscu, żeby oszczędzać CPU. */
public class NpcEntity implements Interactable, Disposable {
    public final NpcDef def;
    public final BoundingBox solid = new BoundingBox();
    private final BoundingBox action = new BoundingBox();
    private final Humanoid body;
    private final Vector3 spot = new Vector3();
    private float yaw;

    public NpcEntity(NpcDef def, Vector3 spot) {
        this.def = def;
        this.body = new Humanoid(def.shirt);
        this.spot.set(spot);
        solid.set(new Vector3(spot.x - 0.3f, spot.y, spot.z - 0.3f), new Vector3(spot.x + 0.3f, spot.y + 1.8f, spot.z + 0.3f));
        action.set(new Vector3(spot.x - 0.5f, spot.y, spot.z - 0.5f), new Vector3(spot.x + 0.5f, spot.y + 1.9f, spot.z + 0.5f));
        body.place(spot.x, spot.y, spot.z, 0f, 0f);
    }

    public void update(float px, float pz, float time) {
        float dx = px - spot.x;
        float dz = pz - spot.z;
        if (dx * dx + dz * dz < 64f) {
            yaw = MathUtils.atan2(dx, dz) * MathUtils.radiansToDegrees;
        }
        body.setWalk(MathUtils.sin(time * 0.6f + spot.x) * 0.25f);
        body.place(spot.x, spot.y, spot.z, yaw, MathUtils.sin(time * 1.6f + spot.x) * 0.010f);
    }

    public void render(ModelBatch mb, Environment env) {
        body.render(mb, env);
    }

    @Override
    public BoundingBox getBounds() {
        return action;
    }

    @Override
    public String prompt(GameContext ctx) {
        return Lang.pick("Porozmawiaj: ", "Talk to: ") + def.name + " (" + def.job() + ")";
    }

    @Override
    public void interact(GameContext ctx) {
        ctx.ui.open(new DialogPanel(ctx, def));
    }

    @Override
    public void dispose() {
        body.dispose();
    }
}
