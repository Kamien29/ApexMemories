package pl.apex.memories.vehicles;

import java.util.ArrayList;
import java.util.Random;

import pl.apex.memories.inventory.ItemStack;

/** Stan samochodu gracza (Polonez Caro 1993): części, paliwo, położenie i bagażnik. */
public class CarState {
    public String name = "Polonez Caro 1.6 (1993)";
    /** Stan każdej części 0–1, w kolejności CarPart. Na start hamulce są w kiepskim stanie. */
    public float[] cond = {0.55f, 0.60f, 0.40f, 0.45f, 0.35f, 0.60f, 0.50f, 0.50f, 0.60f, 0.50f, 0.50f, 0.40f};
    /** Naprawa prowizoryczna (druciarstwo): zużywa się szybciej. */
    public boolean[] jury = new boolean[CarPart.values().length];
    /** Ukryty błąd montażu 0–1: pogarsza część i może nagle zawieść. */
    public float[] hidden = new float[CarPart.values().length];
    public float fuel = 4f;
    /** Stan oleju 0–1 (1 = świeży). Stary olej zajeżdża silnik. */
    public float oil = 0.35f;
    /** Przebieg od ostatniej wymiany oleju. */
    public float oilKm = 9200f;
    public float tank = 50f;
    public float km = 187432f;
    public boolean engineOn;
    /** Każde skrzydło i pokrywa mają niezależny stan. */
    public boolean[] doorsOpen = new boolean[4];
    public float[] doorCondition = {0.82f, 0.86f, 0.78f, 0.84f};
    public boolean hoodOpen;
    public boolean trunkOpen;
    /** Drobne podzespoły silnika, mocowania i zużycie, osobno od ogólnego stanu ENGINE. */
    public EngineAssemblyState assembly = new EngineAssemblyState();
    public float temp;
    /** Zatoczka przed klatką przy Królewskiej 1 — luka zostawiona w rzędzie zaparkowanych aut. */
    public float x = 46f;
    public float z = 9.6f;
    /** Kąt kierunku jazdy (radiany); przód auta = (cos, -sin). */
    public float heading;
    /** Dzień, od którego auto jest do odbioru u mechanika; -1 = auto jest na ulicy. */
    public int mechanicReadyDay = -1;
    /** Do tego przebiegu widać dokładne wartości (po diagnozie miernikiem). */
    public float exactUntilKm = -1f;
    public ArrayList<ItemStack> trunk = new ArrayList<ItemStack>();
    /** Części zlecone mechanikowi (naprawia je, gdy auto stoi w warsztacie). */
    public boolean[] repairQueue = new boolean[CarPart.values().length];

    /** Migracja pól nowych mechanik dla starszych zapisów JSON. */
    public void normalize() {
        if (doorsOpen == null || doorsOpen.length != 4) {
            boolean[] old = doorsOpen;
            doorsOpen = new boolean[4];
            if (old != null) System.arraycopy(old, 0, doorsOpen, 0, Math.min(old.length, doorsOpen.length));
        }
        if (doorCondition == null || doorCondition.length != 4) {
            float[] old = doorCondition;
            float[] defaults = {0.82f, 0.86f, 0.78f, 0.84f};
            doorCondition = new float[4];
            for (int i = 0; i < doorCondition.length; i++) {
                doorCondition[i] = old != null && i < old.length ? old[i] : defaults[i];
            }
        }
        for (int i = 0; i < doorCondition.length; i++) {
            doorCondition[i] = Math.max(0f, Math.min(1f, doorCondition[i]));
        }
        if (assembly == null) assembly = new EngineAssemblyState();
        assembly.normalize();
    }

    /** Stan faktyczny części z uwzględnieniem ukrytych błędów. */
    public float eff(CarPart p) {
        int i = p.ordinal();
        return Math.max(0f, cond[i] * (1f - hidden[i]));
    }

    /** Zużycie na przejechanej drodze; zwraca opis nagłej awarii albo null. */
    public String wear(float distanceKm, Random r) {
        // Nie pozwalaj, aby błędny ujemny/NaN dystans cofał przebieg lub "naprawiał" części.
        if (!(distanceKm > 0f) || Float.isInfinite(distanceKm)) {
            return null;
        }
        km += distanceKm;
        oilKm += distanceKm;
        oil = Math.max(0f, Math.min(1f, oil - distanceKm * 0.00011f));
        String failure = null;
        for (CarPart p : CarPart.values()) {
            int i = p.ordinal();
            float rate = p.wearPerKm * 8f * (jury[i] ? 2.5f : 1f) * (1.4f - cond[i] * 0.5f);
            if (p == CarPart.ENGINE) {
                rate *= 1f + (1f - oil) * 1.6f;
            }
            cond[i] = Math.max(0f, cond[i] - rate * distanceKm);
            float risk = (jury[i] ? 0.01f : 0f) + hidden[i] * 0.04f;
            if (risk > 0f && r.nextFloat() < risk * distanceKm) {
                cond[i] *= 0.25f;
                failure = p.label();
            }
        }
        return failure;
    }
}
