package pl.apex.memories.vehicles;

import pl.apex.memories.inventory.ItemType;
import pl.apex.memories.localization.Lang;

/** Drobne, fizycznie rozbieralne podzespoły Poloneza. */
public enum EngineComponent {
    AIR_FILTER("Filtr powietrza", "Air filter", ItemType.AIR_FILTER, 2, false),
    SPARK_PLUGS("Świece zapłonowe", "Spark plugs", ItemType.SPARK_PLUGS, 4, true),
    CARBURETTOR("Gaźnik", "Carburettor", ItemType.CARBURETTOR, 4, true),
    TIMING_BELT("Pasek rozrządu", "Timing belt", ItemType.TIMING_BELT, 4, true),
    WATER_PUMP("Pompa wody", "Water pump", ItemType.WATER_PUMP, 3, true),
    RADIATOR("Chłodnica", "Radiator", ItemType.RADIATOR, 2, true),
    ALTERNATOR("Alternator", "Alternator", ItemType.ALTERNATOR, 2, false),
    STARTER("Rozrusznik", "Starter motor", ItemType.STARTER_MOTOR, 2, true),
    FUEL_PUMP("Pompa paliwa", "Fuel pump", ItemType.FUEL_PUMP, 2, true),
    OIL_FILTER("Filtr oleju", "Oil filter", ItemType.OIL_FILTER, 1, false);

    public final String pl;
    public final String en;
    public final ItemType replacement;
    public final int fasteners;
    public final boolean critical;

    EngineComponent(String pl, String en, ItemType replacement, int fasteners, boolean critical) {
        this.pl = pl;
        this.en = en;
        this.replacement = replacement;
        this.fasteners = fasteners;
        this.critical = critical;
    }

    public String label() {
        return Lang.pick(pl, en);
    }
}
