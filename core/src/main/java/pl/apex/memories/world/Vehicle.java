package pl.apex.memories.world;

import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;

import pl.apex.memories.vehicles.CarState;

/** Model auta świata; playerCar może mieć cztery skrzydła drzwi obracane niezależnie. */
public class Vehicle implements Disposable {
    private final Model ownModel;
    private final ModelLibrary.Fit fit;
    private final ModelInstance inst;
    private final ModelInstance shadow = Models.shadow(0f, 0f, 4.3f, 1.9f, 0.35f);
    private final Vector3 pos = new Vector3();
    private final Model doorModel;
    private final ModelInstance[] doorInstances;
    private float heading;

    public Vehicle(int bodyRgb) {
        this(bodyRgb, false);
    }

    public Vehicle(int bodyRgb, boolean interactiveDoors) {
        fit = ModelLibrary.fit("car", 4.3f, 0f, 1.8f);
        if (fit != null) {
            ownModel = null;
            inst = new ModelInstance(fit.model);
        } else {
            ownModel = Models.car(bodyRgb);
            inst = new ModelInstance(ownModel);
        }
        if (interactiveDoors) {
            doorModel = Models.carDoor(bodyRgb);
            doorInstances = new ModelInstance[4];
            for (int i = 0; i < doorInstances.length; i++) {
                doorInstances[i] = new ModelInstance(doorModel);
            }
        } else {
            doorModel = null;
            doorInstances = null;
        }
    }

    /** Czy auto jest na tyle blisko kamery, żeby je rysować. */
    public boolean inRange(Camera cam, float far2) {
        return cam.position.dst2(pos) < far2;
    }

    /** Pozycja (x, z) i kierunek w stopniach (0 = przód wzdłuż +X). */
    public void place(float x, float z, float headingDeg) {
        pos.set(x, 0.8f, z);
        heading = headingDeg;
        if (fit != null) {
            fit.placeOnGround(inst.transform, x, 0f, z, headingDeg);
        } else {
            inst.transform.setToTranslation(x, 0f, z).rotate(Vector3.Y, headingDeg);
        }
        shadow.transform.setToTranslation(x, 0.036f, z).rotate(Vector3.Y, headingDeg).scale(4.3f, 0.004f, 1.9f);
    }

    /** Każde z czterech skrzydeł ma własny zawias i stan otwarcia. */
    public void setDoorState(CarState car) {
        if (doorInstances == null || car == null) return;
        for (int i = 0; i < doorInstances.length; i++) {
            boolean front = i < 2;
            float side = (i % 2 == 0) ? -1f : 1f;
            float angle = car.doorsOpen != null && i < car.doorsOpen.length && car.doorsOpen[i] ? 62f : 0f;
            float hingeX = front ? 0.91f : -0.91f;
            float centreOffsetX = front ? -0.46f : 0.46f;
            doorInstances[i].transform.idt()
                    .translate(pos.x, 0f, pos.z)
                    .rotate(Vector3.Y, heading)
                    .translate(hingeX, 0.74f, side * 0.80f)
                    .rotate(Vector3.Y, side * (front ? 1f : -1f) * angle)
                    .translate(centreOffsetX, 0f, 0f);
        }
    }

    public void render(ModelBatch mb, Environment env, Camera cam) {
        mb.render(inst, env);
        if (doorInstances != null) {
            for (ModelInstance door : doorInstances) mb.render(door, env);
        }
        mb.render(shadow, env);
    }

    @Override
    public void dispose() {
        if (ownModel != null) ownModel.dispose();
        if (doorModel != null) doorModel.dispose();
    }
}