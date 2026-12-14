package pl.apex.memories.world;

import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;

/**
 * Człowiek: własny model z assets/models/person.* albo zbudowany w kodzie — głowa, tułów, ręce i nogi.
 * Nogi i ręce wahają się przy chodzeniu, bo są osobnymi węzłami modelu.
 * Kąt 0 oznacza twarzą w stronę +Z (tak jak w całej grze).
 */
public class Humanoid implements Disposable {
    private final Model ownModel;
    private final ModelLibrary.Fit fit;
    private final ModelInstance inst;
    private final ModelInstance shadow = Models.shadow(0f, 0f, 0.75f, 0.75f, 0.3f);
    private final Node legL;
    private final Node legR;
    private final Node armL;
    private final Node armR;
    private final Vector3 pos = new Vector3();
    private float walk;

    public Humanoid(int shirtRgb) {
        fit = ModelLibrary.fit("person", 0f, 1.78f, 0f);
        if (fit != null) {
            ownModel = null;
            inst = new ModelInstance(fit.model);
        } else {
            ownModel = Models.person(shirtRgb);
            inst = new ModelInstance(ownModel);
        }
        legL = inst.getNode("legL");
        legR = inst.getNode("legR");
        armL = inst.getNode("armL");
        armR = inst.getNode("armR");
    }

    public ModelInstance instance() {
        return inst;
    }

    public boolean inRange(com.badlogic.gdx.graphics.Camera cam, float far2) {
        return cam.position.dst2(pos) < far2;
    }

    /** phase rośnie z przebytą drogą — z niego biorą się kroki. */
    public void setWalk(float phase) {
        walk = phase;
    }

    /** yawDeg: 0 = twarzą do +Z; bob: pionowe kołysanie w metrach. */
    public void place(float x, float z, float yawDeg, float bob) {
        pos.set(x, 0.9f, z);
        if (fit != null) {
            fit.placeOnGround(inst.transform, x, bob, z, yawDeg);
        } else {
            inst.transform.setToTranslation(x, bob, z).rotate(Vector3.Y, yawDeg - 90f);
            if (legL != null) {
                float a = MathUtils.sin(walk) * 26f;
                float b = MathUtils.sin(walk + MathUtils.PI) * 26f;
                legL.rotation.setFromAxis(Vector3.Z, a);
                legR.rotation.setFromAxis(Vector3.Z, b);
                if (armL != null) {
                    armL.rotation.setFromAxis(Vector3.Z, b * 0.7f);
                    armR.rotation.setFromAxis(Vector3.Z, a * 0.7f);
                }
                inst.calculateTransforms();
            }
        }
        shadow.transform.setToTranslation(x, 0.036f, z).scale(0.75f, 0.004f, 0.75f);
    }

    public void render(ModelBatch mb, Environment env) {
        mb.render(inst, env);
        mb.render(shadow, env);
    }

    @Override
    public void dispose() {
        if (ownModel != null) {
            ownModel.dispose();
        }
    }
}
