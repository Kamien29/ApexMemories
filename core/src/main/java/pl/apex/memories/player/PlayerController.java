package pl.apex.memories.player;

import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;

import pl.apex.memories.physics.CollisionWorld;

/** Postać gracza w widoku z pierwszej osoby: ruch, grawitacja, kolizje i kamera. */
public class PlayerController {
    public static final float RADIUS = 0.28f;
    public static final float HEIGHT = 1.75f;
    public static final float EYE_HEIGHT = 1.62f;
    public static final float WALK_SPEED = 3.0f;
    public static final float GRAVITY = 9.81f;
    public static final float LOOK_SENSITIVITY = 0.15f;
    private static final float EPS = 0.0005f;
    private static final float MAX_STEP_HEIGHT = 0.23f;

    private CollisionWorld world;
    private final PerspectiveCamera camera;
    private final Vector3 position = new Vector3();
    private final BoundingBox box = new BoundingBox();
    private final Vector3 tmpMin = new Vector3();
    private final Vector3 tmpMax = new Vector3();
    private final Vector3 forward = new Vector3();
    private final Vector3 right = new Vector3();
    private final Vector3 move = new Vector3();

    private float yaw;
    private float pitch;
    private float velocityY;
    private float bobPhase;
    private float bobAmp;
    private float lastSin;
    private boolean stepped;

    public PlayerController(CollisionWorld world, float x, float z, float startYaw) {
        this.world = world;
        this.position.set(x, 0f, z);
        this.yaw = startYaw;
        this.camera = new PerspectiveCamera(67f, 1280f, 720f);
        this.camera.near = 0.05f;
        this.camera.far = 60f;
        updateCamera();
    }

    public PerspectiveCamera getCamera() {
        return camera;
    }

    public Vector3 getPosition() {
        return position;
    }

    public void setWorld(CollisionWorld world) {
        this.world = world;
    }

    public void teleport(float x, float z, float yawDeg) {
        position.set(x, 0.01f, z);
        yaw = yawDeg;
        pitch = 0f;
        velocityY = 0f;
        updateCamera();
    }

    /** Czy od ostatniego pytania był krok (do dźwięku kroków). */
    public boolean consumeStep() {
        boolean s = stepped;
        stepped = false;
        return s;
    }

    public void setFar(float far) {
        camera.far = far;
    }

    public void resize(int width, int height) {
        camera.viewportWidth = width;
        camera.viewportHeight = height;
        camera.update();
    }

    /** Kamera z zewnętrznego położenia (np. z fotela kierowcy); direction = kierunek patrzenia. */
    public void setExternalCamera(Vector3 eye, Vector3 direction) {
        camera.position.set(eye);
        camera.direction.set(direction).nor();
        camera.up.set(0f, 1f, 0f);
        camera.update();
    }

    public void update(float dt, float stickX, float stickY, float lookDx, float lookDy, float speedFactor) {
        yaw -= lookDx * LOOK_SENSITIVITY;
        pitch = MathUtils.clamp(pitch - lookDy * LOOK_SENSITIVITY, -85f, 85f);

        forward.set(0f, 0f, -1f).rotate(Vector3.Y, yaw);
        right.set(1f, 0f, 0f).rotate(Vector3.Y, yaw);
        move.set(forward).scl(stickY).add(right.x * stickX, 0f, right.z * stickX);
        if (move.len2() > 1f) {
            move.nor();
        }
        move.scl(WALK_SPEED * speedFactor * dt);
        float spd = move.len() / Math.max(dt, 1e-4f);
        float k = Math.min(1f, dt * 8f);
        if (spd > 0.4f) {
            bobPhase += spd * dt * 2.3f;
            bobAmp += (0.035f - bobAmp) * k;
        } else {
            bobAmp += (0f - bobAmp) * k;
        }
        float sn = MathUtils.sin(bobPhase);
        if (lastSin > 0f && sn <= 0f && spd > 0.4f) {
            stepped = true;
        }
        lastSin = sn;

        BoundingBox s;
        // Nie rozwiązuj kolizji na osi, po której gracz się nie porusza:
        // depenetracja w bok przy zerowym ruchu pozwalała obchodzić narożniki ścian.
        if (Math.abs(move.x) > EPS) {
            position.x += move.x;
            s = overlapping();
            if (s != null && !tryStepUp()) {
                position.x = move.x > 0f ? s.min.x - RADIUS - EPS : s.max.x + RADIUS + EPS;
            }
        }
        if (Math.abs(move.z) > EPS) {
            position.z += move.z;
            s = overlapping();
            if (s != null && !tryStepUp()) {
                position.z = move.z > 0f ? s.min.z - RADIUS - EPS : s.max.z + RADIUS + EPS;
            }
        }

        velocityY -= GRAVITY * dt;
        position.y += velocityY * dt;
        s = overlapping();
        if (s != null) {
            position.y = velocityY < 0f ? s.max.y : s.min.y - HEIGHT - EPS;
            velocityY = 0f;
        }
        updateCamera();
    }

    /**
     * Próbuje wejść na niski stopień. Szuka najwyższej przeszkody przecinającej obrys postaci,
     * której górna krawędź jest w zasięgu kroku. Wysokie ściany nadal blokują ruch normalnie.
     */
    private boolean tryStepUp() {
        com.badlogic.gdx.utils.Array<BoundingBox> solids = world.getSolids();
        float bestTop = Float.POSITIVE_INFINITY;
        float minY = position.y + EPS;
        float maxY = position.y + MAX_STEP_HEIGHT;
        for (int i = 0; i < solids.size; i++) {
            BoundingBox obstacle = solids.get(i);
            boolean horizontalOverlap = box.min.x < obstacle.max.x && box.max.x > obstacle.min.x
                    && box.min.z < obstacle.max.z && box.max.z > obstacle.min.z;
            if (!horizontalOverlap || obstacle.max.y <= minY || obstacle.max.y > maxY
                    || obstacle.min.y >= position.y + HEIGHT) {
                continue;
            }
            if (obstacle.max.y < bestTop) {
                bestTop = obstacle.max.y;
            }
        }
        if (bestTop == Float.POSITIVE_INFINITY) {
            return false;
        }
        float oldY = position.y;
        position.y = bestTop + EPS;
        // Na schodach obrys postaci może jednocześnie zachodzić na następny stopień.
        // Taki kolejny uskok jest dozwolony, ale wysoka ściana nadal ma zatrzymać ruch.
        boolean blockedByTallObstacle = false;
        float feet = position.y;
        float head = position.y + HEIGHT;
        for (int i = 0; i < solids.size; i++) {
            BoundingBox obstacle = solids.get(i);
            boolean horizontalOverlap = box.min.x < obstacle.max.x && box.max.x > obstacle.min.x
                    && box.min.z < obstacle.max.z && box.max.z > obstacle.min.z;
            boolean verticalOverlap = feet < obstacle.max.y && head > obstacle.min.y;
            if (horizontalOverlap && verticalOverlap
                    && obstacle.max.y - feet > MAX_STEP_HEIGHT + EPS) {
                blockedByTallObstacle = true;
                break;
            }
        }
        if (!blockedByTallObstacle) {
            velocityY = 0f;
            return true;
        }
        position.y = oldY;
        overlapping();
        return false;
    }

    private BoundingBox overlapping() {
        box.set(tmpMin.set(position.x - RADIUS, position.y, position.z - RADIUS),
                tmpMax.set(position.x + RADIUS, position.y + HEIGHT, position.z + RADIUS));
        return world.firstOverlap(box);
    }

    private void updateCamera() {
        camera.position.set(position.x, position.y + EYE_HEIGHT + MathUtils.sin(bobPhase) * bobAmp, position.z);
        camera.direction.set(0f, 0f, -1f).rotate(Vector3.X, pitch).rotate(Vector3.Y, yaw);
        camera.up.set(0f, 1f, 0f);
        camera.update();
    }
}
