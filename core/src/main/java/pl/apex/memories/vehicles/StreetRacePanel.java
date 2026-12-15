package pl.apex.memories.vehicles;

import com.badlogic.gdx.scenes.scene2d.ui.Table;

import pl.apex.memories.game.GameContext;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.ui.Panel;

/** Odprawa przed nielegalnym wyścigiem na Żółkiewskiego. */
public class StreetRacePanel extends Panel {
    public StreetRacePanel(GameContext ctx) {
        super(ctx);
    }

    @Override
    public String title() {
        return Lang.pick("Nocne wyścigi", "Night street races");
    }

    @Override
    protected void build(Table t) {
        t.defaults().left().pad(4f);
        t.add(ctx.ui.text(Lang.pick(
                "Piątek, 21:00–24:00. Start na Żółkiewskiego, trzy punkty kontrolne i meta na wschodnim końcu odcinka. Jedziesz swoim samochodem, na własnej fizyce i z aktualnym stanem technicznym. Wpisowe 25 zł, nagroda 155 zł. Zderzenia, zły tor jazdy i zużyte podzespoły zostają z tobą.",
                "Friday, 21:00–24:00. Start on Żółkiewskiego, three checkpoints and a finish at the eastern end. You drive your own car with its actual physics and condition. Entry 25 zł, prize 155 zł. Collisions, bad lines and worn components stay with you.")))
                .width(width()).row();
        t.add(ctx.ui.line(Lang.pick("Wygrane: ", "Wins: ") + ctx.state.streetRaceWins
                + " | " + Lang.pick("przegrane: ", "losses: ") + ctx.state.streetRaceLosses)).row();
        t.add(ctx.ui.btn(Lang.pick("Wpłać 25 zł i rozpocznij", "Pay 25 zł and enter"),
                !ctx.state.streetRaceActive && StreetRaceSystem.fridayNight(ctx)
                        && StreetRaceSystem.carAtGrid(ctx) && !ctx.driving,
                () -> StreetRaceSystem.start(ctx))).row();
        t.add(ctx.ui.line(StreetRaceSystem.prompt(ctx))).width(width()).row();
    }
}
