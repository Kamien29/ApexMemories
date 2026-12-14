package pl.apex.memories.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;

/**
 * Sterowanie dotykiem: pływający joystick po lewej, rozglądanie po prawej,
 * okrągły przycisk akcji w prawym dolnym rogu. Obsługuje kilka palców naraz.
 * Współrzędne „ekranowe" mają początek w lewym górnym rogu (jak w zdarzeniach dotyku).
 */
public class TouchControls extends InputAdapter {
    private int movePointer = -1;
    private int lookPointer = -1;
    private int buttonPointer = -1;

    private float originX, originY;     // gdzie palec dotknął joysticka
    private float moveX, moveY;         // -1..1
    private float lastLookX, lastLookY;
    private float lookDx, lookDy;
    private boolean interactQueued;
    /** W samochodzie okrągły przycisk akcji jest zbędny i leżał pod pedałami — wtedy go gasimy. */
    private boolean actionEnabled = true;

    /** Jednostka układu = 1/8 wysokości ekranu, więc interfejs skaluje się na każdym telefonie. */
    public float unit() {
        return Gdx.graphics.getHeight() / 8f;
    }

    public float buttonX() {
        return Gdx.graphics.getWidth() - 2f * unit();
    }

    /** Środek przycisku, oś Y w górę (do rysowania). */
    public float buttonY() {
        return 2f * unit();
    }

    public float getMoveX() {
        return moveX;
    }

    public float getMoveY() {
        return moveY;
    }

    public void consumeLook(Vector2 out) {
        out.set(lookDx, lookDy);
        lookDx = 0f;
        lookDy = 0f;
    }

    public void setActionEnabled(boolean v) {
        actionEnabled = v;
        if (!v) {
            buttonPointer = -1;
            interactQueued = false;
        }
    }

    public boolean consumeInteract() {
        boolean q = interactQueued;
        interactQueued = false;
        return q;
    }

    /** Wyłączone (np. gdy otwarte jest okno), nic nie reaguje na dotyk. */
    public void setEnabled(boolean enabled) {
        if (!enabled) {
            movePointer = -1;
            lookPointer = -1;
            buttonPointer = -1;
            moveX = 0f;
            moveY = 0f;
            lookDx = 0f;
            lookDy = 0f;
        }
        this.enabled = enabled;
    }

    private boolean enabled = true;

    @Override
    public boolean touchDown(int x, int y, int pointer, int button) {
        if (!enabled) {
            return false;
        }
        float u = unit();
        float dx = x - buttonX();
        float dy = (Gdx.graphics.getHeight() - y) - buttonY();
        if (actionEnabled && buttonPointer == -1 && dx * dx + dy * dy <= (1.15f * u) * (1.15f * u)) {
            buttonPointer = pointer;
            interactQueued = true;
        } else if (movePointer == -1 && x < Gdx.graphics.getWidth() * 0.4f) {
            movePointer = pointer;
            originX = x;
            originY = y;
        } else if (lookPointer == -1 && x >= Gdx.graphics.getWidth() * 0.4f) {
            lookPointer = pointer;
            lastLookX = x;
            lastLookY = y;
        }
        return true;
    }

    @Override
    public boolean touchDragged(int x, int y, int pointer) {
        if (pointer == movePointer) {
            float radius = 1.3f * unit();
            float vx = (x - originX) / radius;
            float vy = -(y - originY) / radius;
            float len = (float) Math.sqrt(vx * vx + vy * vy);
            if (len > 1f) {
                vx /= len;
                vy /= len;
            }
            moveX = vx;
            moveY = vy;
        } else if (pointer == lookPointer) {
            lookDx += x - lastLookX;
            lookDy += y - lastLookY;
            lastLookX = x;
            lastLookY = y;
        }
        return true;
    }

    @Override
    public boolean touchUp(int x, int y, int pointer, int button) {
        if (pointer == movePointer) {
            movePointer = -1;
            moveX = 0f;
            moveY = 0f;
        } else if (pointer == lookPointer) {
            lookPointer = -1;
        } else if (pointer == buttonPointer) {
            buttonPointer = -1;
        }
        return true;
    }

    /** Rysuje joystick i przycisk. ShapeRenderer musi być w trybie Filled i mieć rzut ortograficzny ekranu. */
    public void render(ShapeRenderer sr, boolean buttonActive) {
        float u = unit();
        float h = Gdx.graphics.getHeight();
        boolean active = movePointer != -1;
        float bx = active ? originX : 2.2f * u;
        float by = active ? h - originY : 2.2f * u;
        float radius = 1.3f * u;

        sr.setColor(1f, 1f, 1f, active ? 0.22f : 0.10f);
        sr.circle(bx, by, radius, 32);
        sr.setColor(1f, 1f, 1f, active ? 0.45f : 0.18f);
        sr.circle(bx + moveX * radius, by + moveY * radius, 0.55f * u, 24);

        if (actionEnabled) {
            sr.setColor(1f, 1f, 1f, buttonActive ? 0.40f : 0.12f);
            sr.circle(buttonX(), buttonY(), u, 32);
        }
    }
}
