package pl.apex.memories.game;

import java.util.ArrayList;
import java.util.Random;

import pl.apex.memories.audio.Ambience;
import pl.apex.memories.audio.AudioOut;
import pl.apex.memories.economy.Money;
import pl.apex.memories.economy.Shopping;
import pl.apex.memories.interaction.InteractionSystem;
import pl.apex.memories.inventory.ItemType;
import pl.apex.memories.localization.Lang;
import pl.apex.memories.player.PlayerController;
import pl.apex.memories.ui.Panel;
import pl.apex.memories.ui.Ui;
import pl.apex.memories.vehicles.CarController;
import pl.apex.memories.world.Area;
import pl.apex.memories.world.AreaId;

/** Wspólny kontekst gry przekazywany systemom i oknom: stan, interfejs, aktualny obszar. */
public class GameContext {
    public GameState state;
    public final Ui ui;
    public final AudioOut audio;
    public final Random rng = new Random();
    public final ArrayList<Toast> toasts = new ArrayList<Toast>();
    public final Shopping shopping = new Shopping();
    public final CarController carCtl = new CarController();
    public Quality quality = Quality.MEDIUM;
    public Ambience ambience;

    public Area area;
    public PlayerController player;
    public InteractionSystem interaction;
    /** Czy gracz siedzi za kierownicą. */
    public boolean driving;
    /** Czarna zasłona przy przeskoku w czasie (0–1). */
    public float fade;
    /** Deszcz 0–1 (ustawiane przez ekran gry; fizyka jazdy i dźwięk to czytają). */
    public float rain;

    public boolean isRaining() {
        return rain > 0.35f;
    }

    public GameContext(GameState state, Ui ui, AudioOut audio) {
        this.state = state;
        this.ui = ui;
        this.audio = audio;
    }

    public void toast(String s) {
        toasts.add(new Toast(s));
        while (toasts.size() > 4) {
            toasts.remove(0);
        }
    }

    public void open(Panel p) {
        ui.open(p);
    }

    /** Punkt, wokół którego ładuje się świat: gracz albo samochód, gdy jedziesz. */
    public float focusX() {
        return driving ? state.car.x : player.getPosition().x;
    }

    public float focusZ() {
        return driving ? state.car.z : player.getPosition().z;
    }

    /** W którym budynku (albo na ulicy) jest teraz gracz. */
    public AreaId place() {
        return driving ? AreaId.STREET : area.placeAt(focusX(), focusZ());
    }

    /** Płaci; gdy brakuje pieniędzy, mówi o tym i zwraca false. */
    public boolean pay(long grosze) {
        if (state.pay(grosze)) {
            return true;
        }
        toast(Lang.pick("Za mało pieniędzy (potrzeba ", "Not enough money (need ") + Money.fmt(grosze) + ")");
        return false;
    }

    /** Co leży w skrzynce taty: podstawa do roboty przy aucie i przy gitarze, nic specjalistycznego. */
    private static final ItemType[] DAD_TOOLS = {ItemType.SCREWDRIVERS, ItemType.ALLEN_KEYS, ItemType.WRENCH_SET,
            ItemType.WIRE_CLAMPS, ItemType.DUCT_TAPE, ItemType.SOLDER_IRON, ItemType.CAR_JACK};

    public static boolean inDadBox(ItemType t) {
        for (ItemType x : DAD_TOOLS) {
            if (x == t) {
                return true;
            }
        }
        return false;
    }

    /** Czy skrzynka taty jest pod ręką (niesiesz ją albo jesteś w domu). */
    public boolean dadBoxAvailable() {
        if (state.inventory.has(ItemType.DAD_TOOLBOX)) {
            return true;
        }
        if (area != null) {
            Area.Group g = area.groupAt(focusX(), focusZ());
            return g != null && g.id == AreaId.HOME && state.storage.has(ItemType.DAD_TOOLBOX);
        }
        return false;
    }

    /** Czy masz WŁASNE narzędzie: w plecaku, w domowym schowku (w domu) albo w warsztacie znajomego. */
    public boolean ownTool(ItemType t) {
        if (state.inventory.has(t)) {
            return true;
        }
        if (area != null) {
            Area.Group g = area.groupAt(focusX(), focusZ());
            if (g != null && g.id == AreaId.HOME && state.storage.has(t)) {
                return true;
            }
            if (g != null && g.workshopOwner != null && state.flag("access:" + g.workshopOwner) && g.tools.contains(t)) {
                return true;
            }
        }
        return false;
    }

    /** Czy narzędzie jest pod ręką — własne albo ze skrzynki taty. */
    public boolean hasTool(ItemType t) {
        return ownTool(t) || (inDadBox(t) && dadBoxAvailable());
    }

    /** Czy do tej roboty musisz sięgnąć po skrzynkę taty (jego narzędzia są nie twoje i nie pod rękę). */
    public boolean usingDadTools(ItemType... ts) {
        for (ItemType t : ts) {
            if (!ownTool(t) && inDadBox(t) && dadBoxAvailable()) {
                return true;
            }
        }
        return false;
    }

    /** Mnożnik jakości roboty: narzędziami taty wychodzi o dziesięć procent gorzej. */
    public float toolFactor(ItemType... ts) {
        return usingDadTools(ts) ? 0.9f : 1f;
    }

    /** Czas płynie: potrzeby maleją, a o północy działają systemy dobowe. */
    public void advance(int minutes) {
        if (minutes >= 60) {
            fade = 0.8f;
        }
        int lastHour = state.hour();
        int left = minutes;
        while (left > 0) {
            int step = Math.min(left, 20);
            left -= step;
            state.tickNeeds(step);
            state.minute += step;
            if (state.minute >= 1440) {
                state.minute -= 1440;
                state.day++;
                state.crimeSuspicion = Math.max(0f, Math.min(1f, state.crimeSuspicion * 0.62f));
                DailySystems.run(this);
            }
        }
        if (area != null && state.hour() != lastHour) {
            area.refreshAllNpcs(this);
        }
    }

    public float noise() {
        return rng.nextFloat();
    }
}
