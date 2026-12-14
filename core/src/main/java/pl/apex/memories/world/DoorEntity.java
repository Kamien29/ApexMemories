package pl.apex.memories.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.utils.Disposable;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.interaction.Interactable;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.physics.CollisionWorld;

/**
 * Prawdziwe drzwi: naciskasz, skrzydło się otwiera na zawiasach, wchodzisz. Zamykają się same,
 * gdy odejdziesz. Sklepy są zamknięte poza godzinami otwarcia, a z niezapłaconym towarem nie wyjdziesz.
 */
public class DoorEntity implements Interactable, Disposable {
    public static final float HEIGHT = 2.05f;

    private final CollisionWorld world;
    private final AreaId place;
    private final boolean innerDoor;
    private final boolean locked;
    private final float hx;
    private final float hz;
    private final float width;
    private final boolean alongX;
    private final float swing;
    private final ModelInstance panel;
    private final BoundingBox solid = new BoundingBox();
    private final BoundingBox bounds = new BoundingBox();
    private boolean open;
    private boolean solidActive = true;
    private float angle;

    /**
     * @param hx,hz   zawias (współrzędne świata)
     * @param alongX  true: skrzydło leży wzdłuż osi X (drzwi w ścianie równoległej do X)
     * @param swing   +1 / −1: w którą stronę się otwiera (dodatnie obraca skrzydło ku −Z albo +X)
     * @param inner   drzwi wewnętrzne w domu (bez godzin otwarcia)
     */
    public DoorEntity(Area area, AreaId place, float hx, float hz, float width, boolean alongX, int swing,
                      boolean inner, boolean locked) {
        this.world = area.collision;
        this.place = place;
        this.hx = hx;
        this.hz = hz;
        this.width = width;
        this.alongX = alongX;
        this.swing = swing;
        this.innerDoor = inner;
        this.locked = locked;
        panel = Models.colored(hx, 0f, hz, 1f, 1f, 1f, Color.WHITE);
        Area.texture(panel, Textures.get(Textures.Kind.DOOR));
        if (alongX) {
            solid.set(new Vector3(hx, 0f, hz - 0.08f), new Vector3(hx + width, HEIGHT, hz + 0.08f));
            bounds.set(new Vector3(hx - 0.3f, 0f, hz - 0.9f), new Vector3(hx + width + 0.3f, 2.3f, hz + 0.9f));
        } else {
            solid.set(new Vector3(hx - 0.08f, 0f, hz), new Vector3(hx + 0.08f, HEIGHT, hz + width));
            bounds.set(new Vector3(hx - 0.9f, 0f, hz - 0.3f), new Vector3(hx + 0.9f, 2.3f, hz + width + 0.3f));
        }
        applyTransform();
    }

    BoundingBox closedSolid() {
        return solid;
    }

    ModelInstance panel() {
        return panel;
    }

    private void applyTransform() {
        panel.transform.setToTranslation(hx, 0f, hz).rotate(Vector3.Y, swing * angle);
        if (alongX) {
            panel.transform.translate(width / 2f, HEIGHT / 2f, 0f).scale(width, HEIGHT, 0.05f);
        } else {
            panel.transform.translate(0f, HEIGHT / 2f, width / 2f).scale(0.05f, HEIGHT, width);
        }
    }

    @Override
    public BoundingBox getBounds() {
        return bounds;
    }

    @Override
    public String prompt(GameContext ctx) {
        if (locked) {
            return Lang.pick("Drzwi zamknięte na klucz", "The door is locked");
        }
        if (open) {
            return Lang.pick("Zamknij drzwi", "Close the door");
        }
        if (!innerDoor && ctx.place() != place && !place.isOpen(ctx.state.hour(), ctx.state.weekday())) {
            return Lang.pick("Zamknięte: ", "Closed: ") + place.label() + " (" + place.hoursText() + ")";
        }
        return innerDoor ? Lang.pick("Otwórz drzwi", "Open the door") : Lang.pick("Otwórz drzwi: ", "Open the door: ") + place.label();
    }

    @Override
    public void interact(GameContext ctx) {
        if (locked) {
            ctx.toast(Lang.pick("Nikt nie otwiera.", "Nobody answers."));
            return;
        }
        if (open) {
            open = false;
            if (ctx.ambience != null) {
                ctx.ambience.door();
            }
            return;
        }
        boolean inside = ctx.place() == place;
        if (!innerDoor && !inside && !place.isOpen(ctx.state.hour(), ctx.state.weekday())) {
            ctx.toast(Lang.pick("Zamknięte. Godziny: ", "Closed. Opening hours: ") + place.hoursText());
            return;
        }
        Prop held = ctx.interaction.getHeld();
        if (!innerDoor && inside && (!ctx.shopping.isEmpty() || (held != null && held.forSale))) {
            ctx.toast(Lang.pick("Najpierw zapłać za towar!", "Pay for the goods first!"));
            return;
        }
        open = true;
        if (ctx.ambience != null) {
            ctx.ambience.door();
        }
        if (solidActive) {
            world.removeSolid(solid);
            solidActive = false;
        }
    }

    public void update(GameContext ctx, float dt) {
        if (open) {
            float dx = ctx.focusX() - (alongX ? hx + width / 2f : hx);
            float dz = ctx.focusZ() - (alongX ? hz : hz + width / 2f);
            if (dx * dx + dz * dz > 64f) {
                open = false;
            }
        }
        float target = open ? 95f : 0f;
        if (angle != target) {
            float step = 240f * dt;
            angle = angle < target ? Math.min(target, angle + step) : Math.max(target, angle - step);
            applyTransform();
        }
        if (!open && angle == 0f && !solidActive) {
            float px = ctx.focusX();
            float pz = ctx.focusZ();
            boolean blocked = px > solid.min.x - 0.5f && px < solid.max.x + 0.5f && pz > solid.min.z - 0.5f && pz < solid.max.z + 0.5f;
            if (!blocked) {
                world.addSolid(solid);
                solidActive = true;
            } else {
                open = true;
            }
        }
    }

    @Override
    public void dispose() {
        // model współdzielony
    }
}
