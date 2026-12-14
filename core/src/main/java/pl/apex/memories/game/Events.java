package pl.apex.memories.game;

import pl.apex.memories.inventory.ItemType;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.vehicles.CarPart;

/** Drobne zdarzenia losowe raz na dobę: życie w bloku nie jest zawsze takie samo. */
public final class Events {
    private Events() {
    }

    public static void daily(GameContext ctx) {
        GameState s = ctx.state;
        if (ctx.rng.nextFloat() > 0.4f) {
            return;
        }
        switch (ctx.rng.nextInt(7)) {
            case 0:
                s.money += 2000;
                ctx.toast(Lang.pick("W kurtce znalazłeś zapomniane 20 zł.", "You found a forgotten 20 zł in a jacket pocket."));
                break;
            case 1:
                s.mood = Math.max(0f, s.mood - 3f);
                ctx.toast(Lang.pick("Sąsiad z góry znów stuka w kaloryfer: za głośno.", "The neighbour upstairs knocks on the radiator again: too loud."));
                break;
            case 2:
                if (s.car.eff(CarPart.BRAKES) < 0.4f) {
                    ctx.toast(Lang.pick("Tata: „Synu, w polonezie hamulce ledwo łapią. Nie jedź z tym szybko.”",
                            "Dad: \"Son, the Polonez brakes barely bite. Don't drive that fast.\""));
                }
                break;
            case 3:
                s.storage.add(ItemType.SOUP, 2, 1f);
                ctx.toast(Lang.pick("Mama zostawiła ci w szafce zupki chińskie.", "Mum left some instant noodles in your cupboard."));
                break;
            case 4:
                s.car.cond[CarPart.BATTERY.ordinal()] = Math.max(0f, s.car.cond[CarPart.BATTERY.ordinal()] - 0.03f);
                ctx.toast(Lang.pick("Mróz w nocy: akumulator w aucie osłabł.", "A cold night: the car battery is weaker."));
                break;
            case 5:
                if (!s.band.members.isEmpty()) {
                    s.band.chemistry = Math.min(100f, s.band.chemistry + 2f);
                    ctx.toast(Lang.pick("Ktoś z zespołu wrzucił nowy riff na kasecie. Chemia rośnie.", "Someone from the band dropped a new riff on a tape. Chemistry grows."));
                }
                break;
            default:
                s.npc("mama").relation = Math.min(100f, s.npc("mama").relation + 1f);
                ctx.toast(Lang.pick("Mama pochwaliła cię przed sąsiadką za to, że ćwiczysz.", "Mum praised you to the neighbour for practising."));
                break;
        }
    }
}
