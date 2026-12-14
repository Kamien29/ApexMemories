package pl.apex.memories.vehicles;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.inventory.ItemStack;
import pl.apex.memories.inventory.ItemType;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.skills.Skill;
import pl.apex.memories.ui.Panel;

/**
 * Naprawy przy samochodzie: druciarstwo (części ze złomu, prowizorka) albo samodzielna naprawa
 * z nowymi częściami i narzędziami (z kontrolą jakości). Trzecia droga to mechanik w warsztacie.
 * Źle wykonana naprawa układu krytycznego (hamulce, zawieszenie, opony) naprawdę grozi wypadkiem.
 */
public class CarRepairPanel extends Panel {
    private String message = "";

    public CarRepairPanel(GameContext ctx) {
        super(ctx);
    }

    @Override
    public String title() {
        return Lang.pick("Maska: stan i naprawy", "Bonnet: condition and repairs");
    }

    private float mech() {
        return ctx.state.skill(Skill.MECHANICS);
    }

    private boolean exact() {
        return ctx.state.car.exactUntilKm >= ctx.state.car.km;
    }

    private String describe(CarPart p) {
        CarState car = ctx.state.car;
        int i = p.ordinal();
        float v = car.cond[i];
        if (exact()) {
            return Math.round(car.eff(p) * 100) + "%";
        }
        float noise = (float) Math.sin(i * 12.9898 + ctx.state.day * 78.233) * 0.12f * (1f - mech() / 120f);
        float g = v + noise;
        if (g < 0.25f) {
            return Lang.pick("krytyczny", "critical");
        }
        if (g < 0.5f) {
            return Lang.pick("zły", "bad");
        }
        if (g < 0.75f) {
            return Lang.pick("średni", "fair");
        }
        return Lang.pick("dobry", "good");
    }

    @Override
    protected void build(Table t) {
        final CarState car = ctx.state.car;
        t.defaults().left().pad(3f);
        if (car.engineOn) {
            t.add(ctx.ui.text(Lang.pick("Zgaś silnik, zanim zaczniesz grzebać pod maską.", "Switch the engine off before working under the bonnet."))).width(width()).row();
            return;
        }
        t.add(ctx.ui.btn(Lang.pick("Diagnoza miernikiem (30 min)", "Diagnose with the multimeter (30 min)"), () -> {
            if (!ctx.hasTool(ItemType.MULTIMETER)) {
                message = Lang.pick("Potrzebujesz miernika uniwersalnego.", "You need a multimeter.");
            } else {
                ctx.advance(30);
                car.exactUntilKm = car.km + 40f;
                message = Lang.pick("Pomiary zrobione: widzisz dokładne wartości.", "Measurements taken: exact values shown.");
            }
            ctx.ui.refresh();
        })).row();
        if (!message.isEmpty()) {
            t.add(ctx.ui.colored("> " + message, Color.YELLOW)).width(width()).row();
        }
        t.add(ctx.ui.line(Lang.pick("Olej: ", "Oil: ") + Math.round(car.oil * 100) + "%  "
                + Lang.pick("od wymiany ", "since change ") + Math.round(car.oilKm) + " km"
                + (car.oil < 0.2f ? Lang.pick("  — czarny jak smoła, zajeżdża silnik", "  — black as tar, it is killing the engine") : ""))).row();
        t.add(ctx.ui.btn(Lang.pick("Wymień olej (30 min)", "Change the oil (30 min)"), () -> {
            if (!ctx.hasTool(ItemType.WRENCH_SET)) {
                message = Lang.pick("Potrzebujesz zestawu kluczy.", "You need a wrench set.");
            } else if (!ctx.state.inventory.has(ItemType.ENGINE_OIL) && !ctx.state.storage.has(ItemType.ENGINE_OIL)) {
                message = Lang.pick("Nie masz oleju. Kupisz go w Auto-Częściach.", "No oil. Motor auto parts sells it.");
            } else {
                ctx.state.takeAny(ItemType.ENGINE_OIL, 1);
                ctx.advance(30);
                car.oil = ctx.usingDadTools(ItemType.WRENCH_SET) ? 0.9f : 1f;
                car.oilKm = 0f;
                ctx.state.addSkill(Skill.MECHANICS, 0.6f);
                message = Lang.pick("Stary olej spuszczony, nowy wlany. Silnik ci podziękuje.",
                        "Old oil drained, fresh oil in. The engine will thank you.");
            }
            ctx.ui.refresh();
        })).row();
        t.add(ctx.ui.text(Lang.pick("Druciarstwo: tanio i szybko, ale prowizorycznie: zużywa się 2,5× szybciej i może nagle zawieść. "
                + "Samodzielna naprawa: nowe części i narzędzia, trwała, o ile jej nie zepsujesz.",
                "Bodging: cheap and quick but makeshift: wears 2.5x faster and may suddenly fail. "
                        + "Proper DIY: new parts and tools, lasting unless you botch it."))).width(width()).row();

        for (final CarPart p : CarPart.values()) {
            int i = p.ordinal();
            t.add(ctx.ui.line(p.label() + ": " + describe(p) + (car.jury[i] ? Lang.pick("  [prowizorka]", "  [makeshift]") : "")
                    + (p.safetyCritical ? Lang.pick("  (bezpieczeństwo!)", "  (safety critical!)") : ""))).padTop(8f).row();
            Table r = new Table();
            r.defaults().pad(3f);
            r.add(ctx.ui.btn(Lang.pick("Druciarstwo", "Bodge"), () -> bodge(p)));
            r.add(ctx.ui.btn(Lang.pick("Samodzielnie", "Do it properly"), () -> proper(p)));
            r.add(ctx.ui.btn(Lang.pick("Kontrola", "Inspect"), () -> inspect(p)));
            t.add(r).row();
        }
    }

    /** Najlepsza część danego rodzaju: plecak, potem bagażnik. */
    private ItemStack findPart(CarPart p) {
        ItemType type = ItemType.forTag(p.tag);
        ItemStack best = ctx.state.inventory.find(type);
        for (ItemStack s : ctx.state.car.trunk) {
            if (s.type == type && (best == null || s.quality > best.quality)) {
                best = s;
            }
        }
        return best;
    }

    private void consume(ItemStack s) {
        if (ctx.state.inventory.stacks.contains(s)) {
            ctx.state.inventory.removeOne(s);
        } else {
            s.count--;
            if (s.count <= 0) {
                ctx.state.car.trunk.remove(s);
            }
        }
    }

    private void bodge(CarPart p) {
        CarState car = ctx.state.car;
        int i = p.ordinal();
        ItemStack part = findPart(p);
        float skill = mech();
        if (part != null) {
            car.cond[i] = Math.min(1f, part.quality * (0.8f + skill * 0.002f));
            consume(part);
            message = Lang.pick("Wstawiono część ze złomu i przymocowano jak się dało.", "Fitted a scrap part and fixed it however it would go.");
        } else if (ctx.state.inventory.has(ItemType.WIRE_CLAMPS) || ctx.state.inventory.has(ItemType.DUCT_TAPE)) {
            ItemType mat = ctx.state.inventory.has(ItemType.WIRE_CLAMPS) ? ItemType.WIRE_CLAMPS : ItemType.DUCT_TAPE;
            ctx.state.inventory.removeOne(ctx.state.inventory.find(mat));
            car.cond[i] = Math.max(car.cond[i], 0.30f + skill / 250f);
            car.cond[i] = Math.min(car.cond[i], 0.5f);
            message = Lang.pick("Związane drutem i taśmą. Będzie jechać… na razie.", "Held together with wire and tape. It will run... for now.");
        } else {
            message = Lang.pick("Nie masz części ze złomu ani drutu i opasek.", "You have no scrap part, wire or clamps.");
            ctx.ui.refresh();
            return;
        }
        car.jury[i] = true;
        float risk = p.safetyCritical ? 0.45f - skill / 250f : 0.2f;
        if (ctx.usingDadTools(ItemType.WRENCH_SET, ItemType.CAR_JACK)) {
            risk += 0.10f;
            message += Lang.pick("  (skrzynka taty: −10% szans)", "  (dad's toolbox: -10% chance)");
        }
        if (ctx.rng.nextFloat() < risk) {
            car.hidden[i] = 0.3f + ctx.rng.nextFloat() * 0.3f;
        }
        ctx.advance(Math.round(p.hours * 30f));
        ctx.state.addSkill(Skill.MECHANICS, 0.6f);
        ctx.ui.refresh();
    }

    private void proper(CarPart p) {
        CarState car = ctx.state.car;
        int i = p.ordinal();
        if (!ctx.hasTool(ItemType.WRENCH_SET)) {
            message = Lang.pick("Potrzebujesz zestawu kluczy.", "You need a wrench set.");
        } else if (needsJack(p) && !ctx.hasTool(ItemType.CAR_JACK)) {
            message = Lang.pick("Potrzebujesz podnośnika.", "You need a car jack.");
        } else {
            ItemStack part = findPart(p);
            if (part == null) {
                message = Lang.pick("Nie masz części (plecak lub bagażnik): ", "You have no part (backpack or boot): ") + ItemType.forTag(p.tag).label();
            } else {
                car.cond[i] = Math.min(1f, part.quality * (0.9f + ctx.rng.nextFloat() * 0.1f));
                consume(part);
                car.jury[i] = false;
                car.hidden[i] = 0f;
                float err = Math.max(0.03f, Math.min(0.5f, 0.45f - mech() / 200f));
                boolean dadTools = ctx.usingDadTools(ItemType.WRENCH_SET, ItemType.CAR_JACK);
                if (dadTools) {
                    err += 0.10f;
                }
                boolean botched = ctx.rng.nextFloat() < err;
                if (botched) {
                    car.hidden[i] = 0.25f + ctx.rng.nextFloat() * 0.4f;
                }
                ctx.advance(Math.round(p.hours * 60f));
                ctx.state.addSkill(Skill.MECHANICS, botched ? 1.0f : 1.8f);
                message = Lang.pick("Część wymieniona. Zrób kontrolę jakości, żeby upewnić się, że wszystko dobrze dokręcone.",
                        "Part replaced. Run a quality check to make sure everything is properly tightened.")
                        + (dadTools ? Lang.pick("  Kluczami taty: o dziesięć procent większa szansa na błąd.",
                        "  With dad's spanners: ten percent more chance of a mistake.") : "");
            }
        }
        ctx.ui.refresh();
    }

    private boolean needsJack(CarPart p) {
        return p == CarPart.BRAKES || p == CarPart.TYRES || p == CarPart.SUSPENSION || p == CarPart.CLUTCH
                || p == CarPart.GEARBOX || p == CarPart.ENGINE || p == CarPart.EXHAUST;
    }

    private void inspect(CarPart p) {
        CarState car = ctx.state.car;
        int i = p.ordinal();
        ctx.advance(20);
        if (car.hidden[i] > 0f) {
            float chance = 0.5f + mech() / 200f;
            if (ctx.rng.nextFloat() < chance) {
                message = p.label() + Lang.pick(": znalazłeś błąd montażu (luz, niedokręcone śruby) i poprawiłeś go.",
                        ": you found an assembly fault (play, loose bolts) and fixed it.");
                car.hidden[i] = 0f;
                ctx.advance(Math.round(p.hours * 20f));
                ctx.state.addSkill(Skill.MECHANICS, 0.8f);
            } else {
                message = p.label() + Lang.pick(": na oko wszystko wygląda dobrze.", ": everything looks fine to the eye.");
            }
        } else {
            message = p.label() + Lang.pick(": kontrola nie wykazała błędów montażu.", ": the check found no assembly faults.");
        }
        ctx.ui.refresh();
    }
}
