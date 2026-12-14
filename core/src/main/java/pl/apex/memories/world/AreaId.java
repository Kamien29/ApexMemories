package pl.apex.memories.world;

import pl.apex.memories.localization.Lang;

/** Miejsca w grze. Każde jest osobnym, ładowanym na żądanie obszarem. */
public enum AreaId {
    HOME("Królewska 1, parter", "Królewska 1, ground floor", false, 0, 24, false),
    STREET("Królewska, osiedle Michałów", "Królewska street, Michałów estate", true, 0, 24, false),
    SHOP_FOOD("Sklep spożywczy U Haliny", "Halina's grocery", false, 6, 22, false),
    SHOP_MUSIC("Sklep muzyczny Rock-Pol", "Rock-Pol music shop", false, 10, 18, true),
    SHOP_ELEC("Sklep elektroniczny Radiotechnika", "Radiotechnika electronics shop", false, 9, 17, true),
    SHOP_HARDWARE("Sklep żelazny", "Hardware shop", false, 8, 17, true),
    SHOP_AUTO("Auto-Części Motor", "Motor auto parts", false, 8, 17, true),
    KIOSK("Kiosk Ruchu", "Ruch kiosk", false, 6, 21, false),
    PAWN("Lombard", "Pawn shop", false, 10, 17, true),
    JUNKYARD("Złomowisko", "Scrapyard", true, 8, 16, true),
    GARAGE("Warsztat samochodowy", "Car garage", false, 8, 17, true),
    WORKSHOP("Zakład ślusarsko-stolarski", "Metal and wood workshop", false, 7, 16, true),
    LUTHIER("Pracownia lutnicza", "Luthier's workshop", false, 10, 17, true),
    CLUB("Klub Rockowisko", "Rockowisko club", false, 17, 24, false),
    BAR("Bar Pod Kogutem", "Pod Kogutem bar", false, 16, 24, false),
    REHEARSAL("Sala prób (Dom Kultury)", "Rehearsal room (community centre)", false, 10, 22, false),
    WAREHOUSE("Hurtownia", "Wholesale warehouse", false, 6, 22, false);

    private final String pl;
    private final String en;
    public final boolean outdoor;
    public final int openFrom;
    public final int openTo;
    public final boolean closedSunday;

    AreaId(String pl, String en, boolean outdoor, int openFrom, int openTo, boolean closedSunday) {
        this.pl = pl;
        this.en = en;
        this.outdoor = outdoor;
        this.openFrom = openFrom;
        this.openTo = openTo;
        this.closedSunday = closedSunday;
    }

    public String label() {
        return Lang.pick(pl, en);
    }

    /** Nazwa polska (na szyldach). */
    public String plName() {
        return pl;
    }

    /** weekday: 0 = poniedziałek … 6 = niedziela. */
    public boolean isOpen(int hour, int weekday) {
        if (closedSunday && weekday == 6) {
            return false;
        }
        return hour >= openFrom && hour < openTo;
    }

    public String hoursText() {
        return openFrom + ":00–" + (openTo % 24) + ":00" + (closedSunday ? Lang.pick(" (nie w niedzielę)", " (not Sundays)") : "");
    }
}
