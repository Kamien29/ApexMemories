package pl.apex.memories.interaction;

import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.Ray;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.game.CrimeSystem;
import pl.apex.memories.inventory.ItemStack;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.world.Area;
import pl.apex.memories.world.Prop;
import pl.apex.memories.world.PropFactory;

/**
 * Patrzysz na coś → podpowiedź; przycisk akcji używa obiektu albo podnosi przedmiot;
 * przycisk „Odłóż” upuszcza trzymany przedmiot (spada na stół, półkę lub podłogę).
 */
public class InteractionSystem {
    public static final float REACH = 2.6f;
    private static final float HOLD_DISTANCE = 1.0f;
    private static final float HOLD_DROP = 0.2f;

    private final Ray ray = new Ray();
    private final Vector3 hit = new Vector3();
    private Prop targetProp;
    private Interactable targetAction;
    private String actionPrompt;
    private Prop held;

    public Prop getHeld() {
        return held;
    }

    public Prop getTargetProp() {
        return targetProp;
    }

    public boolean hasActionTarget() {
        return targetAction != null;
    }

    /** Tekst do wyświetlenia na środku ekranu albo null. */
    public String prompt() {
        if (targetAction != null) {
            return actionPrompt;
        }
        if (targetProp != null && held == null) {
            String s = Lang.pick("Weź: ", "Take: ") + targetProp.label() + String.format(" (%.1f kg)", targetProp.weightKg());
            if (targetProp.forSale) {
                s += "  " + pl.apex.memories.economy.Money.fmt(targetProp.priceGr);
            }
            return s;
        }
        return null;
    }

    public void update(GameContext ctx, Camera camera) {
        Area area = ctx.area;
        ray.set(camera.position, camera.direction);
        if (held != null) {
            positionHeld(camera, area);
        }
        targetProp = null;
        targetAction = null;
        actionPrompt = null;

        float bestDist = area.collision.raycast(ray, REACH);
        if (held == null) {
            for (int i = 0; i < area.props.size; i++) {
                Prop p = area.props.get(i);
                if (Intersector.intersectRayBounds(ray, p.getBounds(), hit)) {
                    float d = hit.dst(camera.position);
                    if (d < bestDist) {
                        bestDist = d;
                        targetProp = p;
                    }
                }
            }
        }
        for (int i = 0; i < area.actions.size; i++) {
            Interactable a = area.actions.get(i);
            if (Intersector.intersectRayBounds(ray, a.getBounds(), hit)) {
                float d = hit.dst(camera.position);
                if (d < bestDist + 0.3f && d <= REACH) {
                    String text = a.prompt(ctx);
                    if (text != null) {
                        bestDist = d;
                        targetAction = a;
                        actionPrompt = text;
                        targetProp = null;
                    }
                }
            }
        }
    }

    /** Przycisk akcji. */
    public void primary(GameContext ctx) {
        if (targetAction != null) {
            targetAction.interact(ctx);
        } else if (held == null && targetProp != null) {
            hold(targetProp);
        } else if (held != null) {
            drop();
        }
    }

    public void hold(Prop p) {
        held = p;
        p.setHeld(true);
        targetProp = null;
    }

    public void drop() {
        if (held != null) {
            held.setHeld(false);
            held = null;
        }
    }

    /**
     * Wkłada przedmiot do plecaka. Towar sklepowy wymaga koszyka albo jest kradzieżą;
     * torba z kasy rozpakowuje się atomowo, żeby nie zgubić części zakupów.
     */
    public void stow(GameContext ctx) {
        if (held == null) {
            return;
        }
        if (held.isCrate()) {
            ctx.toast(Lang.pick("Kartonu ze sprzętem nie wciśniesz do plecaka — zanieś go w rękach albo w bagażniku.",
                    "A gear box will not fit in the backpack — carry it by hand or in the boot."));
            return;
        }
        if (held.forSale) {
            if (ctx.shopping.hasBasket) {
                ctx.toast(Lang.pick("Masz koszyk. Użyj przycisku „DO KOSZYKA”, zamiast chować towar.",
                        "You have a basket. Use “TO BASKET” instead of putting the product away."));
                return;
            }
            CrimeSystem.steal(ctx, held);
            return;
        }
        if (held.isBag()) {
            Prop bag = held;
            if (bag.contents.isEmpty()) {
                ctx.toast(Lang.pick("Torba jest pusta.", "The bag is empty."));
                return;
            }
            if (ctx.state.inventory.addAll(bag.contents)) {
                held = null;
                ctx.area.destroy(bag);
                ctx.toast(Lang.pick("Rozpakowano zakupy do plecaka.", "Shopping unpacked into your backpack."));
            } else {
                ctx.toast(Lang.pick("Nie ma miejsca na wszystkie zakupy. Niczego nie wyjęto z torby.",
                        "There is not enough room for all the shopping. Nothing was unpacked."));
            }
            return;
        }
        if (ctx.state.inventory.add(held.stack)) {
            Prop p = held;
            held = null;
            ctx.area.destroy(p);
            ctx.toast(Lang.pick("Schowano do plecaka.", "Put in the backpack."));
        } else {
            ctx.toast(Lang.pick("Plecak jest pełny albo za ciężki.", "The backpack is full or too heavy."));
        }
    }

    /** Wyjmuje jedną sztukę z ekwipunku do ręki (na wolne ręce). */
    public boolean takeOut(GameContext ctx, ItemStack s) {
        if (held != null) {
            ctx.toast(Lang.pick("Masz zajęte ręce.", "Your hands are full."));
            return false;
        }
        ItemStack one = new ItemStack(s.type, 1, s.quality);
        Vector3 p = ctx.player.getCamera().position;
        Vector3 d = ctx.player.getCamera().direction;
        Prop prop = PropFactory.create(one, p.x + d.x, p.y - 0.4f, p.z + d.z);
        ctx.area.props.add(prop);
        hold(prop);
        return true;
    }

    private void positionHeld(Camera camera, Area area) {
        float dist = HOLD_DISTANCE;
        while (true) {
            held.position.set(camera.direction).scl(dist).add(camera.position);
            held.position.y -= HOLD_DROP;
            held.syncTransform();
            if (dist <= 0f || area.collision.firstOverlap(held.getBounds()) == null) {
                break;
            }
            dist = Math.max(0f, dist - 0.1f);
        }
    }
}
