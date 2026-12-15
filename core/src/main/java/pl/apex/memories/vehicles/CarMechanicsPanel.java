package pl.apex.memories.vehicles;

import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.inventory.Inventory;
import pl.apex.memories.inventory.ItemStack;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.skills.Skill;
import pl.apex.memories.ui.Panel;

/**
 * Samodzielna obsługa silnika: poluzuj każde mocowanie, wyjmij część, przynieś zamiennik
 * ze sklepu, załóż go i dokręć mocowania jedno po drugim. Nie jest to pojedynczy przycisk "napraw".
 */
public class CarMechanicsPanel extends Panel {
    public CarMechanicsPanel(GameContext ctx) {
        super(ctx);
    }

    @Override
    public String title() {
        return Lang.pick("Pod maską: montaż silnika", "Under the bonnet: engine assembly");
    }

    @Override
    protected void build(Table t) {
        CarState car = ctx.state.car;
        car.assembly.normalize();
        t.defaults().left().pad(3f);
        t.add(ctx.ui.text(Lang.pick(
                "Silnik musi być wyłączony. Każda część ma własne mocowania. Odkręć je pojedynczo, wyjmij część, kup zamiennik w sklepie AUTO-CZĘŚCI i zamontuj go. Niedokręcony element ogranicza moc lub blokuje rozruch.",
                "The engine must be off. Each component has its own fasteners. Loosen them one by one, remove the part, buy a replacement at the auto-parts shop, then install and tighten it. Loose components reduce power or prevent starting.")))
                .width(width()).row();
        if (car.engineOn) {
            t.add(ctx.ui.colored(Lang.pick("Najpierw zgaś silnik.", "Switch the engine off first."), com.badlogic.gdx.graphics.Color.ORANGE)).row();
            return;
        }
        if (!ctx.hasTool(pl.apex.memories.inventory.ItemType.WRENCH_SET)) {
            t.add(ctx.ui.colored(Lang.pick("Potrzebujesz zestawu kluczy. Możesz kupić go w sklepie żelaznym.", "You need a wrench set. Buy one at the hardware shop."), com.badlogic.gdx.graphics.Color.ORANGE)).row();
        }
        for (final EngineComponent part : EngineComponent.values()) {
            final int i = part.ordinal();
            final boolean installed = car.assembly.installed[i];
            final int fixed = car.assembly.fasteners[i];
            final int total = part.fasteners;
            Table line = new Table();
            line.defaults().left().pad(2f);
            String status = installed
                    ? Lang.pick("zamontowano", "installed") + " | " + Lang.pick("mocowania ", "fasteners ") + fixed + "/" + total
                    : Lang.pick("wyjęto", "removed");
            line.add(ctx.ui.text(part.label() + "  " + Math.round(car.assembly.condition[i] * 100f) + "%  [" + status + "]")).width(width() * 0.60f);
            if (installed && fixed > 0) {
                line.add(ctx.ui.btn(Lang.pick("Odkręć 1 śrubę", "Loosen 1 fastener"), ctx.hasTool(pl.apex.memories.inventory.ItemType.WRENCH_SET), () -> {
                    car.assembly.fasteners[i]--;
                    ctx.advance(1);
                    ctx.state.addSkill(Skill.MECHANICS, 0.08f);
                    ctx.ui.refresh();
                }));
            } else if (installed) {
                line.add(ctx.ui.btn(Lang.pick("Wyjmij część", "Remove part"), true, () -> {
                    car.assembly.installed[i] = false;
                    ctx.advance(2);
                    ctx.state.addSkill(Skill.MECHANICS, 0.15f);
                    ctx.toast(Lang.pick("Wyjęto: ", "Removed: ") + part.label());
                    ctx.ui.refresh();
                }));
            } else {
                line.add(ctx.ui.btn(Lang.pick("Załóż zamiennik", "Install replacement"),
                        ctx.state.inventory.has(part.replacement), () -> install(part)));
            }
            t.add(line).row();
            if (installed && fixed < total) {
                t.add(ctx.ui.btn(Lang.pick("Dokręć 1 śrubę: ", "Tighten 1 fastener: ") + part.label(),
                        ctx.hasTool(pl.apex.memories.inventory.ItemType.WRENCH_SET), () -> {
                            car.assembly.fasteners[i]++;
                            ctx.advance(1);
                            ctx.state.addSkill(Skill.MECHANICS, 0.08f);
                            ctx.ui.refresh();
                        })).padLeft(8f).row();
            }
            if (!installed && !ctx.state.inventory.has(part.replacement)) {
                t.add(ctx.ui.line(Lang.pick("Część do kupienia: ", "Replacement to buy: ") + part.replacement.label()
                        + " (" + part.replacement.price + " gr). Szukaj jej na półkach sklepu AUTO-CZĘŚCI."))
                        .width(width()).padLeft(8f).row();
            }
        }
        t.add(ctx.ui.line(Lang.pick("Stan kompletności: ", "Assembly readiness: ")
                + (car.assembly.readyToRun() ? "OK" : Lang.pick("NIE GOTOWY", "NOT READY"))
                + " | " + Lang.pick("wpływ na moc ", "power factor ") + Math.round(car.assembly.powerFactor() * 100f) + "%"))
                .padTop(8f).row();
    }

    private void install(EngineComponent part) {
        CarState car = ctx.state.car;
        int i = part.ordinal();
        ItemStack replacement = ctx.state.inventory.find(part.replacement);
        if (replacement == null) {
            ctx.toast(Lang.pick("Nie masz tej części w plecaku.", "You do not carry that replacement part."));
            return;
        }
        float quality = replacement.quality;
        ctx.state.inventory.removeOne(replacement);
        car.assembly.installed[i] = true;
        car.assembly.condition[i] = Math.max(0.1f, Math.min(1f, quality));
        car.assembly.fasteners[i] = 0;
        ctx.advance(3);
        ctx.state.addSkill(Skill.MECHANICS, 0.25f);
        ctx.toast(Lang.pick("Część osadzona. Zostało dokręcanie mocowań: ", "Part seated. Fasteners still need tightening: ")
                + part.label());
        ctx.ui.refresh();
    }
}
