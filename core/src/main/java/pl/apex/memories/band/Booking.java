package pl.apex.memories.band;

/** Zarezerwowany koncert w klubie. */
public class Booking {
    public int day;
    public long fee;
    public boolean done;
    public boolean missed;

    public Booking() {
    }

    public Booking(int day, long fee) {
        this.day = day;
        this.fee = fee;
    }
}
