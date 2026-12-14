package pl.apex.memories.world;

import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;

/** Wygląd samochodu: własny model z assets/models/car.* albo klocki; plus miękki cień pod spodem. */
public class Vehicle implements Disposable {
    private final Model ownModel;
    private final ModelLibrary.Fit fit;
    private final ModelInstance inst;
    private final ModelInstance shadow = Models.shadow(0f, 0f, 4.3f, 1.9f, 0.35f);
    private final Vector3 pos = new Vector3();

    public Vehicle(int bodyRgb) {
        fit = ModelLibrary.fit("car", 4.3f, 0f, 1.8f);
        if (fit != null) {
            ownModel = null;
            inst = new ModelInstance(fit.model);
        } else {
            ownModel = Models.car(bodyRgb);
            inst = new ModelInstance(ownModel);
        }
    }

    /** Czy auto jest na tyle blisko kamery, żeby je rysować. */
    public boolean inRange(Camera cam, float far2) {
        return cam.position.dst2(pos) < far2;
    }

    /** Pozycja (x, z) i kierunek w stopniach (0 = przód wzdłuż +X). */
    public void place(float x, float z, float headingDeg) {
        pos.set(x, 0.8f, z);
        if (fit != null) {
            fit.placeOnGround(inst.transform, x, 0f, z, headingDeg);
        } else {
            inst.transform.setToTranslation(x, 0f, z).rotate(Vector3.Y, headingDeg);
        }
        shadow.transform.setToTranslation(x, 0.036f, z).rotate(Vector3.Y, headingDeg).scale(4.3f, 0.004f, 1.9f);
    }

    public void render(ModelBatch mb, Environment env, Camera cam) {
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
