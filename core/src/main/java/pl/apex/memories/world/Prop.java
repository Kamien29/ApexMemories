package pl.apex.memories.world;

import java.util.ArrayList;

import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.utils.Disposable;

import pl.apex.memories.inventory.ItemStack;
import pl.apex.memories.inventory.ItemType;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.physics.CollisionWorld;

/**
 * Przedmiot fizycznie leżący w świecie: można go podnieść, przenieść i odłożyć.
 * Torba z zakupami (ItemType.BAG) niesie w sobie listę przedmiotów.
 * Spoczywające przedmioty nie są aktualizowane (oszczędność baterii).
 */
public class Prop implements Disposable {
    private static final float GRAVITY = 9.81f;

    public final ItemStack stack;
    public final ArrayList<ItemStack> contents = new ArrayList<ItemStack>();
    public final Vector3 halfExtents = new Vector3();
    public final Vector3 position = new Vector3();
    public final ModelInstance instance;
    /** Cena w groszach, gdy przedmiot jest na sprzedaż w sklepie. */
    public long priceGr;
    public boolean forSale;

    private final ModelLibrary.Fit fit;
    private final BoundingBox bounds = new BoundingBox();
    private final Vector3 tmpMin = new Vector3();
    private final Vector3 tmpMax = new Vector3();
    private float velocityY;
    private boolean held;
    private boolean resting;

    public Prop(ItemStack stack, Vector3 center, Vector3 size) {
        this.stack = stack;
        this.halfExtents.set(size).scl(0.5f);
        this.position.set(center);
        this.fit = ModelLibrary.fit("items/" + stack.type.name().toLowerCase(), size.x, size.y, size.z);
        this.instance = fit != null ? new ModelInstance(fit.model)
                : Models.colored(center.x, center.y, center.z, size.x, size.y, size.z, stack.type.color());
        syncTransform();
    }

    public boolean isBag() {
        return stack.type == ItemType.BAG;
    }

    public boolean isCrate() {
        return stack.type == ItemType.GEAR_CRATE;
    }

    public String label() {
        if (isCrate()) {
            return Lang.pick("Karton: ", "Box: ") + stack.label();
        }
        if (isBag()) {
            return Lang.pick("Torba z zakupami", "Shopping bag") + " (" + contents.size() + ")";
        }
        return stack.label();
    }

    public float weightKg() {
        float w = stack.weight();
        for (ItemStack s : contents) {
            w += s.weight();
        }
        return w;
    }

    public boolean isHeld() {
        return held;
    }

    public void setHeld(boolean held) {
        this.held = held;
        this.velocityY = 0f;
        this.resting = false;
    }

    /** Pudło kolizyjne w świecie (współdzielony obiekt — nie przechowuj). */
    public BoundingBox getBounds() {
        bounds.set(tmpMin.set(position).sub(halfExtents), tmpMax.set(position).add(halfExtents));
        return bounds;
    }

    public void update(float dt, CollisionWorld world) {
        if (held || resting) {
            return;
        }
        velocityY -= GRAVITY * dt;
        position.y += velocityY * dt;
        BoundingBox s = world.firstOverlap(getBounds());
        if (s != null) {
            if (velocityY <= 0f) {
                position.y = s.max.y + halfExtents.y;
                resting = true;
            } else {
                position.y = s.min.y - halfExtents.y;
            }
            velocityY = 0f;
        }
        syncTransform();
    }

    public void syncTransform() {
        if (fit != null) {
            fit.placeCentered(instance.transform, position.x, position.y, position.z, 0f);
        } else {
            instance.transform.setToTranslation(position).scale(halfExtents.x * 2f, halfExtents.y * 2f, halfExtents.z * 2f);
        }
    }

    @Override
    public void dispose() {
        // model jest współdzielony (Models.unitCube)
    }
}
