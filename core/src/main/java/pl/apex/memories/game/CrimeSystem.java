package pl.apex.memories.game;

import com.badlogic.gdx.math.MathUtils;

import pl.apex.memories.localization.Lang;
import pl.apex.memories.inventory.ItemStack;
import pl.apex.memories.world.Prop;
import pl.apex.memories.world.WorldArea;

/**
 * Kradzież sklepowego towaru i jej konsekwencje.
 * Zatrzymanie jest rozliczane jako tydzień odsiadki, po którym gracz wraca w okolice domu.
 */
public final class CrimeSystem {
    private CrimeSystem() {
    }

    /** Szansa wykrycia rośnie po kolejnych kradzieżach i spada z każdym dniem. */
    public static float detectionChance(float suspicion) {
        return MathUtils.clamp(0.14f + MathUtils.clamp(suspicion, 0f, 1f) * 0.48f, 0.14f, 0.62f);
    }

    /**
     * Próba wyniesienia produktu bez płacenia. Towar zostaje zabrany z półki zarówno przy
     * udanej kradzieży, jak i po wykryciu; przy zatrzymaniu policja konfiskuje przedmiot.
     */
    public static boolean steal(GameContext ctx, Prop prop) {
        if (ctx == null || prop == null || !prop.forSale || prop.stack == null) {
            return false;
        }
        if (!ctx.state.inventory.canAdd(prop.stack)) {
            ctx.toast(Lang.pick("Plecak jest pełny albo za ciężki. Nie uniesiesz tego.", 
                    "Your backpack is full or too heavy."));
            return false;
        }

        ItemStack stolen = prop.stack.copy();
        float chance = detectionChance(ctx.state.crimeSuspicion);
        boolean caught = ctx.rng.nextFloat() < chance;
        ctx.state.crimesCommitted++;
        ctx.state.crimeSuspicion = Math.min(1f, ctx.state.crimeSuspicion + 0.22f);

        ctx.interaction.drop();
        ctx.area.destroy(prop);

        if (caught) {
            arrest(ctx);
            return false;
        }

        ctx.state.inventory.add(stolen);
        ctx.toast(Lang.pick("Udało się wynieść towar bez płacenia. Uważaj, obsługa może cię zapamiętać.",
                "You got away with the goods. The staff may remember you."));
        return true;
    }

    private static void arrest(GameContext ctx) {
        ctx.state.arrests++;
        ctx.state.crimeSuspicion = 0f;
        ctx.state.car.engineOn = false;
        ctx.driving = false;
        if (ctx.carCtl != null) {
            ctx.carCtl.reset();
        }

        // Policja zatrzymuje gracza. Tydzień więzienia jest rozliczony w czasie gry,
        // a nie przez teleportowanie pomiędzy kolejnymi godzinami symulacji.
        ctx.toast(Lang.pick("Policja! Zatrzymano cię na kradzieży. Towar skonfiskowano.",
                "Police! You were caught stealing. The goods were confiscated."));
        ctx.advance(7 * 24 * 60);

        ctx.state.hunger = Math.max(ctx.state.hunger, 65f);
        ctx.state.energy = Math.max(ctx.state.energy, 70f);
        ctx.state.health = Math.max(ctx.state.health, 55f);
        ctx.state.mood = Math.max(5f, ctx.state.mood - 24f);
        ctx.state.money = Math.max(0L, ctx.state.money - Math.min(ctx.state.money, 2500L));

        if (ctx.area instanceof WorldArea && ctx.player != null) {
            WorldArea world = (WorldArea) ctx.area;
            ctx.player.teleport(world.startX(), world.startZ(), 0f);
        }
        ctx.toast(Lang.pick("Odsiedziałeś tydzień. Grzywna i wpis w kartotece: " + ctx.state.arrests + ".",
                "You served a week. Fine paid; arrest record: " + ctx.state.arrests + "."));
    }
}
