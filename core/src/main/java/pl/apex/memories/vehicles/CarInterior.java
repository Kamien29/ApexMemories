package pl.apex.memories.vehicles;

import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;

import pl.apex.memories.world.ModelLibrary;
import pl.apex.memories.world.Models;

/**
 * Wnętrze samochodu widziane z fotela kierowcy: tablica, słupki, fotele, drążek i kierownica,
 * która kręci się razem ze sterowaniem. Rysowane tylko wtedy, gdy siedzisz w środku.
 * Własny model można podłożyć jako assets/models/car_interior.glb.
 */
public class CarInterior implements Disposable {
    private final Model ownBody;
    private final Model ownWheel;
    private final ModelInstance body;
    private final ModelInstance wheel;
    private final ModelLibrary.Fit fit;

    public CarInterior() {
        fit = ModelLibrary.fit("car_interior", 4.0f, 0f, 1.7f);
        if (fit != null) {
            ownBody = null;
            body = new ModelInstance(fit.model);
        } else {
            ownBody = Models.carInterior();
            body = new ModelInstance(ownBody);
        }
        ownWheel = Models.steeringWheel();
        wheel = new ModelInstance(ownWheel);
    }

    /** steer: −1..1 (kąt kierownicy ×450°). */
    public void update(CarState car, float steer) {
        float deg = car.heading * MathUtils.radiansToDegrees;
        if (fit != null) {
            fit.placeOnGround(body.transform, car.x, 0f, car.z, deg);
        } else {
            body.transform.setToTranslation(car.x, 0f, car.z).rotate(Vector3.Y, deg);
        }
        float c = MathUtils.cos(car.heading);
        float s = MathUtils.sin(car.heading);
        float wx = car.x + c * 0.46f + (-s) * 0.36f;
        float wz = car.z + (-s) * 0.46f + (-c) * 0.36f;
        wheel.transform.setToTranslation(wx, 0.86f, wz)
                .rotate(Vector3.Y, deg)
                .rotate(Vector3.Z, -22f)
                .rotate(Vector3.X, -steer * 450f);
    }

    public void render(ModelBatch mb, Environment env) {
        mb.render(body, env);
        mb.render(wheel, env);
    }

    @Override
    public void dispose() {
        if (ownBody != null) {
            ownBody.dispose();
        }
        ownWheel.dispose();
    }
}
